package com.ired.app.webos

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL

/** Finds LG webOS TVs with an SSDP search on the local network. */
object WebOsDiscovery {

    private const val SSDP_HOST = "239.255.255.250"
    private const val SSDP_PORT = 1900
    private const val SEARCH_TARGET = "urn:lge-com:service:webos-second-screen:1"

    private val searchRequest = (
        "M-SEARCH * HTTP/1.1\r\n" +
            "HOST: $SSDP_HOST:$SSDP_PORT\r\n" +
            "MAN: \"ssdp:discover\"\r\n" +
            "MX: 2\r\n" +
            "ST: $SEARCH_TARGET\r\n" +
            "USER-AGENT: iRed/1.0\r\n\r\n"
        ).toByteArray(Charsets.US_ASCII)

    suspend fun search(timeoutMs: Long = 2_500): List<DiscoveredLgTv> = withContext(Dispatchers.IO) {
        val locations = LinkedHashMap<String, String>()
        try {
            DatagramSocket().use { socket ->
                socket.soTimeout = 400
                val target = InetAddress.getByName(SSDP_HOST)
                repeat(2) {
                    socket.send(DatagramPacket(searchRequest, searchRequest.size, target, SSDP_PORT))
                }
                val buffer = ByteArray(2048)
                val deadline = System.currentTimeMillis() + timeoutMs
                while (System.currentTimeMillis() < deadline) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                    } catch (_: SocketTimeoutException) {
                        continue
                    }
                    val headers = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        .lines()
                        .associate { line ->
                            val idx = line.indexOf(':')
                            if (idx <= 0) "" to "" else line.substring(0, idx).trim().uppercase() to line.substring(idx + 1).trim()
                        }
                    val location = headers["LOCATION"] ?: continue
                    val server = headers["SERVER"].orEmpty()
                    val isLg = server.contains("webOS", ignoreCase = true) ||
                        server.contains("LG", ignoreCase = true) ||
                        headers["ST"].orEmpty().contains("lge", ignoreCase = true)
                    if (isLg) locations[packet.address.hostAddress ?: continue] = location
                }
            }
        } catch (_: Exception) {
            return@withContext emptyList()
        }
        locations.map { (ip, location) -> DiscoveredLgTv(ip = ip, name = friendlyName(location) ?: "LG TV") }
    }

    private fun friendlyName(location: String): String? = try {
        val connection = URL(location).openConnection() as java.net.HttpURLConnection
        connection.connectTimeout = 1_000
        connection.readTimeout = 1_000
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        Regex("<friendlyName>(.*?)</friendlyName>").find(body)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
    } catch (_: Exception) {
        null
    }
}
