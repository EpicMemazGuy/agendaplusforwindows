package com.example.desktop

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

/**
 * Lightweight desktop replacement for android.content.Context.
 * Data lives locally in %APPDATA%\AgendaPlus (never leaves the PC).
 */
class Context private constructor() {
    val applicationContext: Context get() = this
    val filesDir: File by lazy { appDataDir() }
    val cacheDir: File by lazy { File(filesDir, "cache").apply { mkdirs() } }
    val packageName: String = "nl.agendaplus.axola"
    val contentResolver: ContentResolver get() = ContentResolver

    private val prefs = mutableMapOf<String, SharedPreferences>()

    fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
        synchronized(prefs) {
            prefs.getOrPut(name) { FileSharedPreferences(File(filesDir, "$name.json")) }
        }

    companion object {
        const val MODE_PRIVATE = 0
        val instance: Context = Context()

        fun appDataDir(): File {
            val base = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
                ?: System.getProperty("user.home", ".")
            return File(base, "AgendaPlus").apply { mkdirs() }
        }
    }
}

object DesktopApp {
    val context: Context get() = Context.instance
    val dataDir: File get() = Context.instance.filesDir
}

interface SharedPreferences {
    fun getBoolean(key: String, defValue: Boolean): Boolean
    fun getString(key: String, defValue: String?): String?
    fun getInt(key: String, defValue: Int): Int
    fun getLong(key: String, defValue: Long): Long
    fun getFloat(key: String, defValue: Float): Float
    fun getStringSet(key: String, defValues: Set<String>?): Set<String>?
    fun contains(key: String): Boolean
    fun edit(): Editor

    interface Editor {
        fun putBoolean(key: String, value: Boolean): Editor
        fun putString(key: String, value: String?): Editor
        fun putInt(key: String, value: Int): Editor
        fun putLong(key: String, value: Long): Editor
        fun putFloat(key: String, value: Float): Editor
        fun putStringSet(key: String, values: Set<String>?): Editor
        fun remove(key: String): Editor
        fun clear(): Editor
        fun commit(): Boolean
        fun apply()
    }
}

/**
 * JSON-file backed SharedPreferences. Writes atomically on apply()/commit().
 */
class FileSharedPreferences(private val file: File) : SharedPreferences {
    private val data = JSONObject()
    private val lock = Any()

    init {
        runCatching {
            if (file.exists() && file.length() > 0L) {
                val loaded = JSONObject(file.readText(Charsets.UTF_8))
                loaded.keys().forEach { k -> data.put(k, loaded.get(k)) }
            }
        }
    }

    private fun persist() {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(data.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(data.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    override fun getBoolean(key: String, defValue: Boolean): Boolean =
        synchronized(lock) { if (data.has(key)) data.optBoolean(key, defValue) else defValue }

    override fun getString(key: String, defValue: String?): String? =
        synchronized(lock) { if (data.has(key) && !data.isNull(key)) data.optString(key, defValue) else defValue }

    override fun getInt(key: String, defValue: Int): Int =
        synchronized(lock) { if (data.has(key)) data.optInt(key, defValue) else defValue }

    override fun getLong(key: String, defValue: Long): Long =
        synchronized(lock) { if (data.has(key)) data.optLong(key, defValue) else defValue }

    override fun getFloat(key: String, defValue: Float): Float =
        synchronized(lock) { if (data.has(key)) data.optDouble(key, defValue.toDouble()).toFloat() else defValue }

    override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? = synchronized(lock) {
        if (!data.has(key)) return defValues
        val arr = data.optJSONArray(key) ?: return defValues
        val out = linkedSetOf<String>()
        for (i in 0 until arr.length()) out.add(arr.optString(i))
        out
    }

    override fun contains(key: String): Boolean = synchronized(lock) { data.has(key) }

    override fun edit(): SharedPreferences.Editor = EditorImpl()

    private inner class EditorImpl : SharedPreferences.Editor {
        private val pending = LinkedHashMap<String, Any?>()
        private val removals = linkedSetOf<String>()
        private var clearAll = false

        override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
        override fun putString(key: String, value: String?) = apply { pending[key] = value }
        override fun putInt(key: String, value: Int) = apply { pending[key] = value }
        override fun putLong(key: String, value: Long) = apply { pending[key] = value }
        override fun putFloat(key: String, value: Float) = apply { pending[key] = value }
        override fun putStringSet(key: String, values: Set<String>?) = apply { pending[key] = values }
        override fun remove(key: String) = apply { removals.add(key) }
        override fun clear() = apply { clearAll = true }

        private fun commitInternal(): Boolean {
            synchronized(lock) {
                if (clearAll) {
                    val keys = data.keys().asSequence().toList()
                    keys.forEach { data.remove(it) }
                }
                removals.forEach { data.remove(it) }
                pending.forEach { (k, v) ->
                    when (v) {
                        null -> data.remove(k)
                        is Set<*> -> {
                            val arr = JSONArray()
                            v.forEach { arr.put(it.toString()) }
                            data.put(k, arr)
                        }
                        is Float -> data.put(k, v.toDouble())
                        else -> data.put(k, v)
                    }
                }
            }
            persist()
            return true
        }

        override fun commit(): Boolean = commitInternal()
        override fun apply() { commitInternal() }
    }
}

/** Desktop replacement for android.net.Uri (file://, plain paths, http(s) and custom schemes). */
class Uri private constructor(val raw: String) {
    val scheme: String? by lazy {
        val idx = raw.indexOf(':')
        if (idx > 0 && raw.substring(0, idx).all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }) {
            raw.substring(0, idx).lowercase(Locale.ROOT)
        } else null
    }

    val host: String? by lazy {
        runCatchingState {
            when {
                scheme == "file" -> null
                scheme == null -> null
                raw.startsWith("$scheme://") -> URI(raw).host
                else -> null
            }
        }
    }

    val path: String? by lazy {
        runCatchingState {
            when {
                raw.startsWith("file://") -> {
                    val rest = raw.removePrefix("file://")
                    if (rest.startsWith("/") && rest.length > 3 && rest[2] == ':') rest.substring(1) else rest
                }
                raw.startsWith("file:") -> raw.removePrefix("file:")
                scheme == null -> raw
                else -> runCatching { URI(raw).path }.getOrNull()
            }
        }
    }

    val lastPathSegment: String? by lazy { path?.trimEnd('/')?.substringAfterLast('/')?.takeIf { it.isNotEmpty() } }

    fun getQueryParameter(key: String): String? {
        val q = raw.substringAfter('?', "").substringBefore('#')
        if (q.isEmpty()) return null
        for (part in q.split('&')) {
            val k = part.substringBefore('=')
            if (k == key) {
                return runCatching { URLDecoder.decode(part.substringAfter('=', ""), "UTF-8") }.getOrDefault(part.substringAfter('=', ""))
            }
        }
        return null
    }

    fun toFile(): File? = runCatchingState {
        val p = path ?: return null
        val decoded = runCatching { URLDecoder.decode(p.replace("+", "%2B"), "UTF-8") }.getOrDefault(p)
        File(decoded)
    }

    override fun toString(): String = raw

    override fun equals(other: Any?): Boolean = other is Uri && other.raw == raw
    override fun hashCode(): Int = raw.hashCode()

    companion object {
        fun parse(uriString: String): Uri = Uri(uriString.trim())
        fun fromFile(file: File): Uri = Uri(file.toURI().toString())
        fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
        private inline fun <T> runCatchingState(block: () -> T?): T? = try { block() } catch (_: Throwable) { null }
    }
}

object ContentResolver {
    fun openInputStream(uri: Uri): InputStream? = uri.toFile()?.takeIf { it.exists() }?.inputStream()
    fun openOutputStream(uri: Uri): OutputStream? {
        val file = uri.toFile() ?: return null
        file.parentFile?.mkdirs()
        return file.outputStream()
    }
}

/** Desktop replacement for android.util.Base64. */
object Base64 {
    const val DEFAULT = 0
    const val NO_PADDING = 1
    const val NO_WRAP = 2
    const val CRLF = 4
    const val URL_SAFE = 8

    fun encodeToString(input: ByteArray, flags: Int): String {
        val urlSafe = flags and URL_SAFE != 0
        val noPadding = flags and NO_PADDING != 0
        val encoder = if (urlSafe) java.util.Base64.getUrlEncoder() else java.util.Base64.getEncoder()
        if (!noPadding) return encoder.encodeToString(input)
        return encoder.withoutPadding().encodeToString(input)
    }

    fun decode(input: String, flags: Int): ByteArray {
        val urlSafe = flags and URL_SAFE != 0
        val cleaned = input.trim().replace(Regex("\\s"), "")
        return try {
            if (urlSafe) java.util.Base64.getUrlDecoder().decode(cleaned)
            else java.util.Base64.getDecoder().decode(cleaned)
        } catch (_: IllegalArgumentException) {
            val padded = cleaned.trimEnd('=').let { it + "=".repeat((4 - it.length % 4) % 4) }
            val normalized = if (urlSafe) padded.replace('-', '+').replace('_', '/') else padded
            java.util.Base64.getMimeDecoder().decode(normalized)
        }
    }
}

/** Desktop replacement for android.util.Log. */
object Log {
    fun d(tag: String, msg: String): Int { println("D/$tag: $msg"); return 0 }
    fun i(tag: String, msg: String): Int { println("I/$tag: $msg"); return 0 }
    fun w(tag: String, msg: String): Int { println("W/$tag: $msg"); return 0 }
    fun e(tag: String, msg: String): Int { println("E/$tag: $msg"); return 0 }
    fun e(tag: String, msg: String, tr: Throwable?): Int { println("E/$tag: $msg ${tr?.stackTraceToString().orEmpty()}"); return 0 }
    fun v(tag: String, msg: String): Int { println("V/$tag: $msg"); return 0 }
}

/** Minimal desktop replacement for android.text.Html. */
object Html {
    fun fromHtml(source: String?): String {
        if (source.isNullOrEmpty()) return ""
        val noTags = source
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</p>"), "\n")
            .replace(Regex("<[^>]+>"), "")
        return noTags
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .trim()
    }
}

/** Desktop replacement for android.text.format.DateFormat. */
object DateFormat {
    fun format(pattern: String, timeMs: Long): String =
        java.text.SimpleDateFormat(pattern, Locale.getDefault()).format(java.util.Date(timeMs))
}

/** SDK-level constants so legacy guarded code paths compile on desktop. */
object Build {
    const val SDK_INT = 34
    object VERSION {
        const val SDK_INT = 34
        const val RELEASE = "14"
        const val CODENAME = "REL"
    }
    object VERSION_CODES {
        const val M = 23
        const val N = 24
        const val O = 26
        const val O_MR1 = 27
        const val P = 28
        const val Q = 29
        const val R = 30
        const val S = 31
        const val TIRAMISU = 33
    }
}

/** Snackbar bus used in place of Android Toast. */
object DesktopSnackbar {
    private val _messages = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: kotlinx.coroutines.flow.SharedFlow<String> = _messages
    fun show(message: String) { _messages.tryEmit(message) }
}
