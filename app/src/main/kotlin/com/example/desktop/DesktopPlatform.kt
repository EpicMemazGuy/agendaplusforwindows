package com.example.desktop

import androidx.compose.ui.awt.ComposeWindow
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI

/** Desktop equivalents for Android Intent/clipboard/file-picker helpers. */
object DesktopPlatform {

    fun openUrl(rawUrl: String): Boolean {
        val url = normalizeUrl(rawUrl.trim())
        if (url.isBlank()) return false
        val opened = runCatching {
            val uri = URI(url)
            when {
                uri.scheme.equals("mailto", ignoreCase = true) -> {
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
                        Desktop.getDesktop().mail(uri)
                    } else {
                        Desktop.getDesktop().browse(uri)
                    }
                }
                else -> Desktop.getDesktop().browse(uri)
            }
        }.isSuccess
        if (opened) return true
        return runCatching {
            if (System.getProperty("os.name").lowercase().contains("win")) {
                ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start()
                true
            } else false
        }.getOrDefault(false)
    }

    private fun normalizeUrl(url: String): String {
        if (url.isBlank()) return ""
        if (url.startsWith("http://", true) || url.startsWith("https://", true) || url.startsWith("mailto:", true)) return url
        if (url.startsWith("google.navigation:", true)) {
            val q = url.substringAfter("q=", "").substringBefore("&")
            if (q.isNotBlank()) return "https://www.google.com/maps/dir/?api=1&destination=$q&travelmode=walking"
        }
        return "https://$url"
    }

    fun copyToClipboard(text: String) {
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        }
    }

    fun readClipboard(): String = runCatching {
        val data = Toolkit.getDefaultToolkit().systemClipboard.getData(DataFlavor.stringFlavor)
        data as? String ?: ""
    }.getOrDefault("")

    fun pickImageFile(title: String = "Afbeelding kiezen"): File? =
        pickOpenFile(title, listOf("png", "jpg", "jpeg", "webp", "bmp", "gif"))

    fun pickOpenFile(title: String, extensions: List<String> = emptyList()): File? = runCatching {
        val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
        dialog.isMultipleMode = false
        dialog.isVisible = true
        val name = dialog.file ?: return null
        val file = File(dialog.directory, name)
        if (file.exists() && (extensions.isEmpty() || file.extension.lowercase() in extensions)) file else file.takeIf { it.exists() }
    }.getOrNull()

    fun pickSaveFile(title: String, defaultName: String, extension: String? = null): File? = runCatching {
        val dialog = FileDialog(null as Frame?, title, FileDialog.SAVE)
        dialog.file = defaultName
        dialog.isVisible = true
        val name = dialog.file ?: return null
        var file = File(dialog.directory, name)
        if (extension != null && !file.name.lowercase().endsWith(".${extension.lowercase()}")) {
            file = File(file.parentFile, "${file.name}.$extension")
        }
        file
    }.getOrNull()

    fun openInExplorer(file: File) {
        runCatching {
            val target = if (file.isDirectory) file else file.parentFile ?: file
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(target)
            } else if (System.getProperty("os.name").lowercase().contains("win")) {
                ProcessBuilder("explorer.exe", "/select,${file.absolutePath}").start()
            }
        }
    }

    fun openFileWithDefaultApp(file: File) {
        runCatching {
            if (file.exists() && Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(file)
            }
        }
    }

    fun focusWindow(window: ComposeWindow) {
        runCatching {
            if (window.isMinimized) window.extendedState = Frame.NORMAL
            window.isVisible = true
            window.toFront()
            window.requestFocus()
        }
    }
}
