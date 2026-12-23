package com.example.util

import com.example.desktop.Context
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GithubReleaseInfo(
    val tagName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val assetSizeBytes: Long = -1L,
    val isInstallerAsset: Boolean = false
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: GithubReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val latestTag: String?) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object UpdateChecker {
    private const val REPO_OWNER = "EpicMemazGuy"
    private const val REPO_NAME = "agendaplusforwindows"
    private const val RELEASES_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=10"
    private const val RELEASES_PAGE_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases"

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    internal data class SemanticVersion(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val preReleaseRank: Int,
        val preReleaseNumber: Int
    ) : Comparable<SemanticVersion> {
        override fun compareTo(other: SemanticVersion): Int {
            if (major != other.major) return major.compareTo(other.major)
            if (minor != other.minor) return minor.compareTo(other.minor)
            if (patch != other.patch) return patch.compareTo(other.patch)
            if (preReleaseRank != other.preReleaseRank) return preReleaseRank.compareTo(other.preReleaseRank)
            return preReleaseNumber.compareTo(other.preReleaseNumber)
        }
    }

    suspend fun checkForUpdate(context: Context): GithubReleaseInfo? {
        return when (val result = checkForUpdateDetailed(context)) {
            is UpdateCheckResult.UpdateAvailable -> result.release
            else -> null
        }
    }

    suspend fun checkForUpdateDetailed(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        val installedVersionName = BuildConfig.VERSION_NAME

        runCatching {
            val latestJson = fetchLatestReleaseJson()
                ?: return@runCatching UpdateCheckResult.Error("Kon GitHub Releases niet bereiken.")

            val tagName = latestJson.optString("tag_name").ifBlank { latestJson.optString("tagName", "") }
            if (tagName.isBlank()) {
                return@runCatching UpdateCheckResult.UpToDate(installedVersionName, null)
            }

            val rawBody = latestJson.optString("body", "")
            val formattedNotes = formatReleaseNotesForDialog(rawBody)

            // Windows installers: prefer the EXE installer, fall back to the MSI package.
            var exeUrl: String? = null
            var exeSize = -1L
            var msiUrl: String? = null
            var msiSize = -1L
            val assets = latestJson.optJSONArray("assets") ?: latestJson.optJSONArray("Assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "").lowercase()
                    val url = asset.optString("browser_download_url").ifBlank { asset.optString("url") }
                    val size = asset.optLong("size", -1L)
                    if (name.endsWith(".exe") && exeUrl.isNullOrBlank()) {
                        exeUrl = url
                        exeSize = size
                    } else if (name.endsWith(".msi") && msiUrl.isNullOrBlank()) {
                        msiUrl = url
                        msiSize = size
                    }
                }
            }
            val installerUrl = exeUrl?.takeIf { it.isNotBlank() } ?: msiUrl?.takeIf { it.isNotBlank() }
            val installerSize = if (exeUrl?.isNotBlank() == true) exeSize else if (msiUrl?.isNotBlank() == true) msiSize else -1L

            val fallbackUrl = latestJson.optString("html_url").ifBlank { RELEASES_PAGE_URL }
            val downloadUrl = installerUrl ?: fallbackUrl

            if (isVersionNewer(installedVersionName, tagName)) {
                UpdateCheckResult.UpdateAvailable(
                    GithubReleaseInfo(
                        tagName = tagName,
                        releaseNotes = formattedNotes,
                        downloadUrl = downloadUrl,
                        assetSizeBytes = installerSize,
                        isInstallerAsset = !installerUrl.isNullOrBlank()
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(installedVersionName, tagName)
            }
        }.getOrElse { err ->
            UpdateCheckResult.Error(err.localizedMessage ?: "Update-controle mislukt.")
        }
    }

    internal fun formatReleaseNotesForDialog(rawBody: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return "Geen opmerkingen beschikbaar."

        val lines = trimmed.lines()
        val featuresIdx = lines.indexOfFirst {
            it.trim().lowercase().contains("wat is er nieuw")
        }
        if (featuresIdx >= 0) {
            val featureLines = mutableListOf<String>()
            for (i in (featuresIdx + 1) until lines.size) {
                val line = lines[i].trim()
                if (line == "---" || line.lowercase().startsWith("#### installatie")) break
                if (line.isNotBlank()) {
                    featureLines.add(line.replace("**", "").replace("`", ""))
                }
            }
            if (featureLines.isNotEmpty()) {
                return featureLines.joinToString("\n")
            }
        }

        return trimmed
            .lines()
            .filterNot { it.trim() == "---" }
            .joinToString("\n") { it.trimStart('#').trim().replace("**", "").replace("`", "") }
            .ifBlank { "Geen opmerkingen beschikbaar." }
    }

    private fun fetchLatestReleaseJson(): JSONObject? {
        // Use the /releases list so pre-releases (like v0.1.1-beta-windows) are found too.
        // The list is not sorted by publish date, so pick the release that was published last.
        val listReq = Request.Builder()
            .url(RELEASES_API_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "AgendaPlus-Windows/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(listReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val arr = JSONArray(body)
            var newestRelease: JSONObject? = null
            var newestTimestamp = ""
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false)) continue
                val tag = obj.optString("tag_name").ifBlank { obj.optString("tagName", "") }
                if (tag.isBlank()) continue
                val timestamp = obj.optString("published_at").ifBlank { obj.optString("created_at") }
                if (newestRelease == null || timestamp > newestTimestamp) {
                    newestTimestamp = timestamp
                    newestRelease = obj
                }
            }
            return newestRelease
        }
    }

    internal fun parseSemanticVersion(raw: String): SemanticVersion {
        val cleaned = raw.trim().lowercase().removePrefix("v").substringBefore("+")
        val corePart = cleaned.substringBefore("-")
        val prePart = if ("-" in cleaned) cleaned.substringAfter("-") else ""

        val nums = corePart.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val major = nums.getOrElse(0) { 0 }
        val minor = nums.getOrElse(1) { 0 }
        val patch = nums.getOrElse(2) { 0 }

        val (rank, preNum) = if (prePart.isBlank()) {
            Int.MAX_VALUE to 0
        } else {
            val baseRank = when {
                "pre-alpha" in prePart || "prealpha" in prePart -> 1
                "alpha" in prePart -> 2
                "beta" in prePart -> 3
                "rc" in prePart -> 4
                else -> 0
            }
            val trailingDigits = Regex("(\\d+)\\s*$").find(prePart)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            baseRank to trailingDigits
        }

        return SemanticVersion(major, minor, patch, rank, preNum)
    }

    internal fun isVersionNewer(installed: String, remote: String): Boolean {
        return parseSemanticVersion(remote) > parseSemanticVersion(installed)
    }
}
