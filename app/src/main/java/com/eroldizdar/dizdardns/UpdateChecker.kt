package com.eroldizdar.dizdardns

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val latestVersion: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?
)

object UpdateChecker {
    const val CURRENT_VERSION = "1.0.0"
    private const val RELEASES_API = "https://api.github.com/repos/edizdar/Dizdar-DNS/releases/latest"
    const val RELEASES_PAGE = "https://github.com/edizdar/Dizdar-DNS/releases/latest"

    /**
     * Checks GitHub Releases API non-blockingly.
     * Returns UpdateInfo if a newer version exists, or null if up-to-date / offline / unreachable.
     */
    suspend fun checkForUpdate(): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DizdarDns/$CURRENT_VERSION")
            }
            val code = conn.responseCode
            if (code == 404) {
                return@withContext Result.success(null)
            }
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("HTTP $code"))
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val latest = tagName.removePrefix("v").removePrefix("V")
            if (latest.isBlank() || !isNewerVersion(latest, CURRENT_VERSION)) {
                return@withContext Result.success(null)
            }
            val htmlUrl = json.optString("html_url", RELEASES_PAGE).ifBlank { RELEASES_PAGE }
            val notes = json.optString("body", "").trim()
            var apkUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "").ifBlank { null }
                        break
                    }
                }
            }
            Result.success(
                UpdateInfo(
                    latestVersion = latest,
                    releaseNotes = notes,
                    releaseUrl = htmlUrl,
                    apkDownloadUrl = apkUrl
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    internal fun isNewerVersion(candidate: String, current: String): Boolean {
        val cParts = candidate.split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val curParts = current.split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val maxLen = maxOf(cParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val c = cParts.getOrElse(i) { 0 }
            val cur = curParts.getOrElse(i) { 0 }
            if (c != cur) return c > cur
        }
        return false
    }
}
