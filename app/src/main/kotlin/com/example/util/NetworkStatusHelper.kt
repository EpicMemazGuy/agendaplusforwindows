package com.example.util

import com.example.desktop.Context
import java.net.Inet4Address
import java.net.NetworkInterface

/** Desktop connectivity check: true when at least one non-loopback network interface is up. */
object NetworkStatusHelper {
    fun isOnline(context: Context?): Boolean {
        return runCatching {
            NetworkInterface.getNetworkInterfaces().toList().any { nic ->
                nic.isUp && !nic.isLoopback && nic.inetAddresses.toList().any { addr ->
                    !addr.isLoopbackAddress && addr is Inet4Address
                }
            }
        }.getOrDefault(true)
    }
}
