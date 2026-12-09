package com.ired.app.webos

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/** Sends Wake-on-LAN magic packets. The TV must have "Turn on via Wi-Fi" (or the equivalent) enabled. */
object WakeOnLan {

    private const val PORT = 9
    private const val REPEATS = 3

    /** Accepts AA:BB:CC:DD:EE:FF, AA-BB-CC-DD-EE-FF or AABBCCDDEEFF. */
    fun parseMac(text: String): ByteArray? {
        val hex = text.filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
        if (hex.length != 12) return null
        return ByteArray(6) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
    }

    fun send(mac: String): Boolean {
        val address = parseMac(mac) ?: return false
        val packet = ByteArray(6 + 16 * address.size)
        for (i in 0 until 6) packet[i] = 0xFF.toByte()
        for (i in 0 until 16) address.copyInto(packet, 6 + i * address.size)
        return try {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                val target = InetAddress.getByName("255.255.255.255")
                repeat(REPEATS) {
                    socket.send(DatagramPacket(packet, packet.size, target, PORT))
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
