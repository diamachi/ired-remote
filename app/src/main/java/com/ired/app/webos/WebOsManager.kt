package com.ired.app.webos

import com.ired.app.data.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONObject
import java.io.IOException
import java.security.cert.CertificateException

/**
 * Owns the network connection to one LG webOS TV: pairing, reconnecting, and sending commands.
 * Every command returns false when the TV can't be reached so the caller can fall back to IR.
 */
class WebOsManager(
    private val remoteId: String,
    private val preferences: AppPreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectLock = Mutex()
    private val _state = MutableStateFlow(WebOsState())
    val state: StateFlow<WebOsState> = _state.asStateFlow()

    @Volatile private var control: WebOsSocket? = null
    @Volatile private var pointer: WebOsSocket? = null
    @Volatile private var client: OkHttpClient? = null
    @Volatile private var generation = 0

    private val isConnected: Boolean get() = control?.isOpen == true

    fun connect() {
        scope.launch { connectLock.withLock { connectLocked() } }
    }

    fun disconnect() {
        scope.launch {
            connectLock.withLock {
                dropSockets()
                _state.update { it.copy(status = WebOsStatus.IDLE, message = null) }
            }
        }
    }

    fun forget() {
        scope.launch {
            connectLock.withLock {
                dropSockets()
                preferences.clearWebOsPairing(remoteId)
                _state.value = WebOsState()
            }
        }
    }

    fun close() {
        dropSockets()
        scope.cancel()
    }

    private suspend fun connectLocked() {
        if (isConnected) return
        val host = preferences.getWebOsHost(remoteId)
        if (host.isNullOrBlank()) {
            _state.update { WebOsState(status = WebOsStatus.OFFLINE, message = "Enter the TV's IP address in settings.") }
            return
        }

        dropSockets()
        _state.update { it.copy(status = WebOsStatus.CONNECTING, message = null) }

        var seenFingerprint: String? = null
        val httpClient = webOsHttpClient(preferences.getWebOsFingerprint(remoteId)) { seenFingerprint = it }
        client = httpClient
        val gen = ++generation

        val socket = try {
            openControl(httpClient, host) { if (gen == generation) onDropped() }
        } catch (e: Exception) {
            val message = if (e is CertificateException || isTlsFailure(e)) {
                e.message ?: "TV certificate changed. Pair the TV again."
            } else {
                "TV is off or not reachable. Use Wake to turn it on."
            }
            _state.update { WebOsState(status = WebOsStatus.OFFLINE, message = message) }
            return
        }

        try {
            val savedKey = preferences.getWebOsClientKey(remoteId)
            val key = if (savedKey == null) {
                _state.update { it.copy(status = WebOsStatus.WAITING_APPROVAL, message = "Approve the pairing prompt on your TV.") }
                registerKey(socket, null)
            } else {
                try {
                    registerKey(socket, savedKey)
                } catch (_: IOException) {
                    _state.update { it.copy(status = WebOsStatus.WAITING_APPROVAL, message = "Approve the pairing prompt on your TV.") }
                    registerKey(socket, null)
                }
            }
            preferences.setWebOsClientKey(remoteId, key)
            seenFingerprint?.let { preferences.setWebOsFingerprint(remoteId, it) }
        } catch (e: Exception) {
            socket.close()
            val message = if (e is IOException && e.message?.contains("denied", ignoreCase = true) == true) {
                "Pairing was declined on the TV."
            } else {
                "Pairing did not finish. Try again and approve the prompt on the TV."
            }
            _state.update { WebOsState(status = WebOsStatus.OFFLINE, message = message) }
            return
        }

        control = socket
        _state.update { it.copy(status = WebOsStatus.CONNECTED, message = null) }
        loadTvInfo(socket)
    }

    private suspend fun openControl(httpClient: OkHttpClient, host: String, onDropped: () -> Unit): WebOsSocket {
        var lastError: Exception? = null
        for (url in listOf("wss://$host:3001", "ws://$host:3000")) {
            val socket = WebOsSocket(httpClient, url, onDropped)
            try {
                socket.connect()
                return socket
            } catch (e: Exception) {
                socket.close()
                lastError = e
                // A certificate problem must stop here so we never fall back to an unencrypted socket.
                if (isTlsFailure(e)) throw e
            }
        }
        throw lastError ?: IOException("TV did not answer")
    }

    private suspend fun registerKey(socket: WebOsSocket, key: String?): String {
        val payload = socket.register(key, WebOsSocket.MANIFEST)
        return payload.optString("client-key").ifEmpty { key ?: throw IOException("TV did not return a key") }
    }

    private suspend fun loadTvInfo(socket: WebOsSocket) {
        val inputs = runCatching {
            val devices = socket.request("ssap://tv/getExternalInputList").optJSONArray("devices")
            devices?.let { array ->
                (0 until array.length()).mapNotNull { i ->
                    val item = array.optJSONObject(i) ?: return@mapNotNull null
                    val id = item.optString("id")
                    if (id.isEmpty()) null else WebOsInput(id, item.optString("label", id))
                }
            }.orEmpty()
        }.getOrDefault(emptyList())

        val apps = runCatching {
            val points = socket.request("ssap://com.webos.applicationManager/listLaunchPoints")
                .optJSONArray("launchPoints")
            points?.let { array ->
                (0 until array.length()).mapNotNull { i ->
                    val item = array.optJSONObject(i) ?: return@mapNotNull null
                    val id = item.optString("id")
                    if (id.isEmpty()) null else WebOsApp(id, item.optString("title", id))
                }
            }.orEmpty().take(MAX_APPS)
        }.getOrDefault(emptyList())

        _state.update { it.copy(inputs = inputs, apps = apps) }

        if (preferences.getWebOsMac(remoteId) == null) {
            val mac = fetchMac(socket)
            if (mac != null) preferences.setWebOsMac(remoteId, mac)
        }
    }

    private suspend fun fetchMac(socket: WebOsSocket): String? = runCatching {
        val info = socket.request("ssap://com.webos.service.connectionmanager/getinfo")
        val wifi = info.optJSONObject("wifiInfo")?.optString("macAddress").orEmpty()
        val wired = info.optJSONObject("wiredInfo")?.optString("macAddress").orEmpty()
        wifi.ifEmpty { wired }.takeIf { WakeOnLan.parseMac(it) != null }
    }.getOrNull()

    private fun onDropped() {
        dropPointer()
        control = null
        _state.update { it.copy(status = WebOsStatus.OFFLINE, message = "TV went to standby or left the network.") }
    }

    private fun dropPointer() {
        pointer?.close()
        pointer = null
    }

    private fun dropSockets() {
        generation++
        dropPointer()
        control?.close()
        control = null
    }

    /** Sends an SSAP request. Returns false when the TV is not connected or rejects the call. */
    suspend fun request(uri: String, payload: Map<String, Any> = emptyMap()): Boolean {
        val socket = control?.takeIf { it.isOpen } ?: return false
        return try {
            socket.request(uri, JSONObject(payload))
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Sends a remote-style button (UP, DOWN, LEFT, RIGHT, ENTER, BACK, HOME, EXIT) over the pointer socket. */
    suspend fun button(name: String): Boolean {
        val socket = control?.takeIf { it.isOpen } ?: return false
        return try {
            val target = pointer?.takeIf { it.isOpen } ?: openPointer(socket)
            target.sendText("type:button\nname:$name\n\n")
        } catch (_: Exception) {
            dropPointer()
            false
        }
    }

    private suspend fun openPointer(control: WebOsSocket): WebOsSocket {
        val httpClient = client ?: throw IOException("TV is not connected")
        val path = control.request("ssap://com.webos.service.networkinput/getPointerInputSocket")
            .optString("socketPath")
        if (path.isEmpty()) throw IOException("TV did not provide a pointer socket")
        val socket = WebOsSocket(httpClient, path) {}
        socket.connect()
        pointer = socket
        return socket
    }

    /** Toggles mute using the TV's current audio state. */
    suspend fun toggleMute(): Boolean {
        val socket = control?.takeIf { it.isOpen } ?: return false
        return try {
            val status = socket.request("ssap://audio/getStatus")
            val muted = status.optBoolean("mute", status.optBoolean("muted", false))
            socket.request("ssap://audio/setMute", JSONObject().put("mute", !muted))
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Switches to an input from the list the TV reported. */
    suspend fun switchInput(inputId: String): Boolean =
        request("ssap://tv/switchInput", mapOf("inputId" to inputId))

    suspend fun launchApp(appId: String): Boolean =
        request("ssap://system.launcher/launch", mapOf("id" to appId))

    /** Sends a Wake-on-LAN packet to the saved MAC address. */
    suspend fun wake(): Boolean = withContext(Dispatchers.IO) {
        val mac = preferences.getWebOsMac(remoteId) ?: return@withContext false
        WakeOnLan.send(mac)
    }

    val hasControl: Boolean get() = isConnected

    companion object {
        private const val MAX_APPS = 12
    }
}
