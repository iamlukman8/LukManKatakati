package com.lukman.katakati.net

import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

/** Helpers to find this phone's addresses on the local (hotspot / Wi-Fi) network. */
object NetworkInfo {

    /** IPv4 addresses of this phone that other phones on the same network can reach. */
    fun localAddresses(): List<String> = try {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { ni -> ni.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .filter { !it.isLoopbackAddress && it.isSiteLocalAddress }
            .mapNotNull { it.hostAddress }
            .distinct()
            .sortedByDescending { it.startsWith("192.168.") }
    } catch (e: Exception) {
        emptyList()
    }

    /** Broadcast addresses of all local IPv4 networks, plus the global broadcast address. */
    fun broadcastAddresses(): List<InetAddress> {
        val result = mutableListOf<InetAddress>()
        try {
            for (ni in NetworkInterface.getNetworkInterfaces().toList()) {
                if (!ni.isUp || ni.isLoopback) continue
                for (address in ni.interfaceAddresses) {
                    val broadcast = address.broadcast ?: continue
                    if (broadcast is Inet4Address) result += broadcast
                }
            }
        } catch (e: Exception) {
            // Fall back to the global broadcast address only.
        }
        try {
            result += InetAddress.getByName("255.255.255.255")
        } catch (e: Exception) {
            // Ignore.
        }
        return result.distinct()
    }
}
