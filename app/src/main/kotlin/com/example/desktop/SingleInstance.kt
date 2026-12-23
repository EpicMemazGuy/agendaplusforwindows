package com.example.desktop

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * Lightweight single-instance guard using a loopback TCP socket.
 * A second launch forwards its deep link (or a focus request) to the running app and exits.
 */
object SingleInstance {
    private const val PORT = 47615
    const val FOCUS = "__FOCUS__"

    private val _incoming = MutableSharedFlow<String>(replay = 8, extraBufferCapacity = 16)
    val incoming: SharedFlow<String> = _incoming

    private var server: ServerSocket? = null

    /** Returns true if this process became the primary instance; false if forwarded to a running one. */
    fun startOrForward(initialPayload: String?): Boolean {
        val socket = try {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(InetAddress.getLoopbackAddress(), PORT), 32)
            }
        } catch (_: Throwable) {
            null
        }

        if (socket != null) {
            server = socket
            if (!initialPayload.isNullOrBlank()) _incoming.tryEmit(initialPayload)
            Thread({ acceptLoop(socket) }, "agendaplus-single-instance").apply { isDaemon = true }.start()
            return true
        }

        // Another instance is running: forward and exit.
        val payload = initialPayload?.takeIf { it.isNotBlank() } ?: FOCUS
        var sent = false
        repeat(10) {
            if (!sent) {
                sent = runCatching {
                    Socket().use { client ->
                        client.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), PORT), 400)
                        PrintWriter(client.getOutputStream(), true, Charsets.UTF_8).use { it.println(payload) }
                    }
                    true
                }.getOrDefault(false)
            }
            if (!sent) Thread.sleep(120)
        }
        return false
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (!socket.isClosed) {
            val client = runCatching { socket.accept() }.getOrNull() ?: break
            runCatching {
                client.use { c ->
                    BufferedReader(InputStreamReader(c.getInputStream(), Charsets.UTF_8)).use { reader ->
                        val line = reader.readLine()
                        if (!line.isNullOrBlank()) _incoming.tryEmit(line.trim())
                    }
                }
            }
        }
    }
}

/** Registers agendaplus:// and m6loapp:// under HKCU\Software\Classes (no admin rights needed). */
object DeepLinkRegistration {
    private val protocols = listOf(
        "agendaplus" to "URL:Agenda+ Protocol",
        "m6loapp" to "URL:Magister OAuth Redirect"
    )

    fun registerIfPackaged(): Boolean {
        if (!isWindows()) return false
        val command = ProcessHandle.current().info().command().orElse("")
        val exe = File(command)
        val lower = exe.name.lowercase()
        // Skip silently in dev runs (java.exe/javaw.exe) or IDEs.
        if (!lower.endsWith(".exe") || lower == "java.exe" || lower == "javaw.exe") return false
        return register(exe)
    }

    fun register(exe: File): Boolean {
        if (!isWindows()) return false
        val path = exe.absoluteFile.path
        var ok = true
        for ((scheme, description) in protocols) {
            val key = "HKCU\\Software\\Classes\\$scheme"
            val commands = listOf(
                arrayOf("reg", "add", key, "/ve", "/d", description, "/f"),
                arrayOf("reg", "add", key, "/v", "URL Protocol", "/d", "", "/f"),
                arrayOf("reg", "add", "$key\\shell\\open\\command", "/ve", "/d", "\"$path\" \"%1\"", "/f")
            )
            for (cmd in commands) {
                val code = runCatching {
                    val process = ProcessBuilder(*cmd).redirectErrorStream(true).start()
                    process.inputStream.use { it.readBytes() }
                    process.waitFor()
                }.getOrDefault(-1)
                if (code != 0) ok = false
            }
        }
        return ok
    }

    private fun isWindows(): Boolean = System.getProperty("os.name").lowercase().contains("win")
}
