package com.ired.app.webos

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

private const val CONNECT_TIMEOUT_MS = 5_000L

/**
 * Builds an HTTP client for webOS sockets. LG TVs use a self-signed certificate, so the
 * client accepts it but reports its SHA-256 fingerprint. If a fingerprint was saved at
 * pairing time, a different certificate is rejected before any data is sent.
 */
internal fun webOsHttpClient(pinnedFingerprint: String?, onFingerprint: (String) -> Unit): OkHttpClient {
    val trust = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}

        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
            val leaf = chain?.firstOrNull() ?: throw CertificateException("TV sent no certificate")
            val fingerprint = MessageDigest.getInstance("SHA-256").digest(leaf.encoded)
                .joinToString("") { "%02X".format(it) }
            if (pinnedFingerprint != null && pinnedFingerprint != fingerprint) {
                throw CertificateException("TV certificate changed. Pair the TV again.")
            }
            onFingerprint(fingerprint)
        }

        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }
    val sslContext = SSLContext.getInstance("TLS").apply {
        init(null, arrayOf(trust), SecureRandom())
    }
    return OkHttpClient.Builder()
        .sslSocketFactory(sslContext.socketFactory, trust)
        .hostnameVerifier { _, _ -> true }
        .connectTimeout(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()
}

/** True when a failure came from certificate or TLS checks, which must never fall back to plain sockets. */
internal fun isTlsFailure(error: Throwable): Boolean {
    var current: Throwable? = error
    while (current != null) {
        if (current is CertificateException || current.javaClass.name.contains("SSL")) return true
        current = current.cause
    }
    return false
}

/**
 * One webOS SSAP WebSocket. Requests are matched to responses by id.
 * The same class is used for the control socket and for the pointer (button) socket.
 */
class WebOsSocket(
    private val client: OkHttpClient,
    private val url: String,
    private val onDropped: () -> Unit
) : WebSocketListener() {

    private val counter = AtomicInteger()
    private val pending = ConcurrentHashMap<String, CompletableDeferred<JSONObject>>()
    private val opened = CompletableDeferred<Unit>()

    @Volatile private var ws: WebSocket? = null
    @Volatile var isOpen: Boolean = false
        private set

    suspend fun connect() {
        ws = client.newWebSocket(Request.Builder().url(url).build(), this)
        withTimeout(CONNECT_TIMEOUT_MS) { opened.await() }
    }

    suspend fun request(uri: String, payload: JSONObject = JSONObject()): JSONObject {
        val id = "req${counter.incrementAndGet()}"
        val deferred = CompletableDeferred<JSONObject>()
        pending[id] = deferred
        val message = JSONObject()
            .put("id", id)
            .put("type", "request")
            .put("uri", uri)
            .put("payload", payload)
        return try {
            if (ws?.send(message.toString()) != true) throw IOException("TV connection is closed")
            withTimeout(REQUEST_TIMEOUT_MS) { deferred.await() }
        } finally {
            pending.remove(id)
        }
    }

    /** Sends a pairing request. The TV shows a prompt; the returned payload holds "client-key" once approved. */
    suspend fun register(clientKey: String?, manifest: JSONObject): JSONObject {
        val payload = JSONObject()
            .put("forcePairing", false)
            .put("pairingType", "PROMPT")
            .put("manifest", manifest)
        if (clientKey != null) payload.put("client-key", clientKey)
        val message = JSONObject()
            .put("id", REGISTER_ID)
            .put("type", "register")
            .put("payload", payload)
        val deferred = CompletableDeferred<JSONObject>()
        pending[REGISTER_ID] = deferred
        return try {
            if (ws?.send(message.toString()) != true) throw IOException("TV connection is closed")
            withTimeout(PAIRING_TIMEOUT_MS) { deferred.await() }
        } finally {
            pending.remove(REGISTER_ID)
        }
    }

    fun sendText(text: String): Boolean = ws?.send(text) == true

    fun close() {
        isOpen = false
        ws?.close(NORMAL_CLOSURE, null)
        ws = null
        failPending(IOException("Connection closed"))
    }

    override fun onOpen(webSocket: WebSocket, response: Response) {
        isOpen = true
        opened.complete(Unit)
    }

    override fun onMessage(webSocket: WebSocket, text: String) {
        val json = try { JSONObject(text) } catch (_: Exception) { return }
        val id = json.optString("id")
        val payload = json.optJSONObject("payload") ?: JSONObject()
        when (json.optString("type")) {
            "registered" -> pending.remove(id)?.complete(payload)
            "response" -> if (id != REGISTER_ID) pending.remove(id)?.complete(payload)
            "error" -> pending.remove(id)?.completeExceptionally(
                IOException(json.optString("error", "TV returned an error"))
            )
        }
    }

    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        dropped(t)
    }

    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
        dropped(IOException("Closed: $reason"))
    }

    private fun dropped(error: Throwable) {
        val wasOpen = isOpen
        isOpen = false
        opened.completeExceptionally(error)
        failPending(error)
        if (wasOpen) onDropped()
    }

    private fun failPending(error: Throwable) {
        pending.keys.toList().forEach { key -> pending.remove(key)?.completeExceptionally(error) }
    }

    companion object {
        private const val REGISTER_ID = "register_0"
        private const val REQUEST_TIMEOUT_MS = 8_000L
        private const val PAIRING_TIMEOUT_MS = 60_000L
        private const val NORMAL_CLOSURE = 1000

        /** Permissions the app asks for. The TV shows them on the pairing prompt. */
        val MANIFEST: JSONObject = JSONObject()
            .put("manifestVersion", 1)
            .put("appVersion", "1.0.0")
            .put("vendorName", "iRed")
            .put(
                "permissions",
                JSONArray(
                    listOf(
                        "LAUNCH", "APP_TO_APP", "CONTROL_AUDIO", "CONTROL_POWER",
                        "CONTROL_INPUT_TV", "CONTROL_INPUT_JOYSTICK", "CONTROL_INPUT_MEDIA_PLAYBACK",
                        "CONTROL_MOUSE_AND_KEYBOARD", "CONTROL_DISPLAY", "READ_INPUT_DEVICE_LIST",
                        "READ_APP_STATUS", "READ_RUNNING_APPS", "READ_POWER_STATE", "READ_NETWORK_STATE"
                    )
                )
            )
    }
}
