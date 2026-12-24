package com.custom.glassdiscover.diagnostics

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.custom.glassdiscover.BuildConfig
import com.custom.glassdiscover.theme.ThemePreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DiagnosticsSnapshot(
    val lastBindTs: Long,
    val lastBindComponent: String,
    val lastBindApiVer: Int,
    val lastAttachTs: Long,
    val lastAttachMethod: String,
    val lastAttachOk: Boolean,
    val lastWindowType: String,
    val lastScrollTs: Long,
    val lastDiscoverCards: Int,
    val lastError: String
)

object OverlayDiagnostics {
    private const val PREFS_NAME = "nova_rediscovery_diagnostics"
    private const val KEY_BIND_TS = "last_bind_ts"
    private const val KEY_BIND_CMP = "last_bind_cmp"
    private const val KEY_BIND_API = "last_bind_api"
    private const val KEY_ATTACH_TS = "last_attach_ts"
    private const val KEY_ATTACH_METHOD = "last_attach_method"
    private const val KEY_ATTACH_OK = "last_attach_ok"
    private const val KEY_WINDOW_TYPE = "last_window_type"
    private const val KEY_SCROLL_TS = "last_scroll_ts"
    private const val KEY_DISCOVER_CARDS = "last_discover_cards"
    private const val KEY_LAST_ERROR = "last_error"

    private const val SCROLL_WRITE_THROTTLE_MS = 10_000L
    const val NOVA_PACKAGE = "com.teslacoilsw.launcher"

    @Volatile
    private var lastScrollWriteMs = 0L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recordBind(context: Context, component: String?, apiVer: Int) {
        prefs(context).edit()
            .putLong(KEY_BIND_TS, System.currentTimeMillis())
            .putString(KEY_BIND_CMP, component.orEmpty())
            .putInt(KEY_BIND_API, apiVer)
            .apply()
    }

    fun recordAttachResult(
        context: Context,
        method: String,
        ok: Boolean,
        windowType: String,
        error: String? = null
    ) {
        val editor = prefs(context).edit()
            .putLong(KEY_ATTACH_TS, System.currentTimeMillis())
            .putString(KEY_ATTACH_METHOD, method)
            .putBoolean(KEY_ATTACH_OK, ok)
            .putString(KEY_WINDOW_TYPE, windowType)
        if (ok) {
            editor.remove(KEY_LAST_ERROR)
        } else if (!error.isNullOrBlank()) {
            editor.putString(KEY_LAST_ERROR, error.take(180))
        }
        editor.apply()
    }

    fun recordError(context: Context, error: String) {
        prefs(context).edit()
            .putString(KEY_LAST_ERROR, error.take(180))
            .apply()
    }

    fun recordSwipe(context: Context) {
        val now = System.currentTimeMillis()
        if (now - lastScrollWriteMs < SCROLL_WRITE_THROTTLE_MS) return
        lastScrollWriteMs = now
        prefs(context).edit()
            .putLong(KEY_SCROLL_TS, now)
            .apply()
    }

    fun recordDiscoverCardCount(context: Context, count: Int) {
        prefs(context).edit()
            .putInt(KEY_DISCOVER_CARDS, count)
            .apply()
    }

    fun snapshot(context: Context): DiagnosticsSnapshot {
        val p = prefs(context)
        return DiagnosticsSnapshot(
            lastBindTs = p.getLong(KEY_BIND_TS, 0L),
            lastBindComponent = p.getString(KEY_BIND_CMP, "").orEmpty(),
            lastBindApiVer = p.getInt(KEY_BIND_API, -1),
            lastAttachTs = p.getLong(KEY_ATTACH_TS, 0L),
            lastAttachMethod = p.getString(KEY_ATTACH_METHOD, "").orEmpty(),
            lastAttachOk = p.getBoolean(KEY_ATTACH_OK, false),
            lastWindowType = p.getString(KEY_WINDOW_TYPE, "").orEmpty(),
            lastScrollTs = p.getLong(KEY_SCROLL_TS, 0L),
            lastDiscoverCards = p.getInt(KEY_DISCOVER_CARDS, -1),
            lastError = p.getString(KEY_LAST_ERROR, "").orEmpty()
        )
    }

    fun isBatteryUnrestricted(context: Context): Boolean {
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun getNovaVersion(context: Context): String? {
        return try {
            val info = context.packageManager.getPackageInfo(NOVA_PACKAGE, 0)
            "${info.versionName} (${if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode})"
        } catch (_: Exception) {
            null
        }
    }

    fun formatTimestamp(ts: Long): String {
        if (ts <= 0L) return "never"
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(ts))
    }

    fun buildSummary(context: Context): String {
        val snap = snapshot(context)
        val canDraw = Settings.canDrawOverlays(context)
        val batteryOk = isBatteryUnrestricted(context)
        val novaVer = getNovaVersion(context) ?: "not detected"
        val themeMode = ThemePreferences.getThemeMode(context).key
        val resolvedTheme = if (ThemePreferences.isDarkResolved(context)) "dark" else "light"
        val feedSource = ThemePreferences.getFeedSource(context).key
        val cardsText = if (snap.lastDiscoverCards >= 0) snap.lastDiscoverCards.toString() else "unknown"

        return buildString {
            appendLine("Nova Rediscovery Companion Diagnostics")
            appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Nova Launcher: $novaVer")
            appendLine("Feed source: $feedSource")
            appendLine("Last Discover cards: $cardsText")
            appendLine("Theme: $themeMode (resolved: $resolvedTheme)")
            appendLine("Overlay permission: ${if (canDraw) "granted" else "DENIED"}")
            appendLine("Battery unrestricted: ${if (batteryOk) "yes" else "NO (optimized)"}")
            appendLine("Last bind: ${formatTimestamp(snap.lastBindTs)} cmp=${snap.lastBindComponent.ifBlank { "none" }} apiVer=${snap.lastBindApiVer}")
            appendLine("Last attach: ${formatTimestamp(snap.lastAttachTs)} method=${snap.lastAttachMethod.ifBlank { "none" }} ok=${snap.lastAttachOk} type=${snap.lastWindowType.ifBlank { "none" }}")
            appendLine("Last swipe: ${formatTimestamp(snap.lastScrollTs)}")
            append("Last error: ${snap.lastError.ifBlank { "none" }}")
        }
    }
}
