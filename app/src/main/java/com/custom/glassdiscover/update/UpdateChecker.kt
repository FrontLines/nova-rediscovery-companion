package com.custom.glassdiscover.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object UpdateChecker {

    private const val RELEASES_LATEST_API =
        "https://api.github.com/repos/FrontLines/nova-rediscovery-companion/releases/latest"
    private const val RELEASES_PAGE_FALLBACK =
        "https://github.com/FrontLines/nova-rediscovery-companion/releases/latest"

    private val executor = Executors.newSingleThreadExecutor()

    sealed class Result {
        data class UpdateAvailable(
            val latestVersion: String,
            val downloadUrl: String
        ) : Result()

        data class UpToDate(val currentVersion: String) : Result()
        data class Error(val message: String) : Result()
    }

    fun getCurrentVersionName(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            info.versionName?.trimStart('v', 'V').orEmpty().ifEmpty { "0.0.0" }
        }.getOrDefault("0.0.0")
    }

    fun checkLatest(context: Context, onComplete: (Result) -> Unit) {
        val currentVersion = getCurrentVersionName(context)
        val appContext = context.applicationContext
        executor.execute {
            val result = try {
                val url = URL(RELEASES_LATEST_API)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "NovaRediscoveryCompanion/$currentVersion")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    conn.disconnect()
                    Result.Error("HTTP $code")
                } else {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    conn.disconnect()
                    val json = JSONObject(body)
                    val tag = json.optString("tag_name", "").trim()
                    val latestVersion = tag.trimStart('v', 'V')
                    if (latestVersion.isEmpty()) {
                        Result.Error("Invalid release tag")
                    } else if (isNewerVersion(latestVersion, currentVersion)) {
                        val downloadUrl = extractApkUrl(json)
                            ?: json.optString("html_url", "").ifBlank { RELEASES_PAGE_FALLBACK }
                        Result.UpdateAvailable(latestVersion, downloadUrl)
                    } else {
                        Result.UpToDate(currentVersion)
                    }
                }
            } catch (e: Exception) {
                Result.Error(e.message ?: "Network error")
            }
            android.os.Handler(appContext.mainLooper).post {
                onComplete(result)
            }
        }
    }

    private fun extractApkUrl(json: JSONObject): String? {
        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val url = asset.optString("browser_download_url", "")
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                return url
            }
        }
        return null
    }

    private fun isNewerVersion(candidate: String, current: String): Boolean {
        val cParts = candidate.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        val curParts = current.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(cParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val c = cParts.getOrElse(i) { 0 }
            val cur = curParts.getOrElse(i) { 0 }
            if (c != cur) return c > cur
        }
        return false
    }
}
