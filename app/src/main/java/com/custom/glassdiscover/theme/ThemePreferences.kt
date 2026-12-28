package com.custom.glassdiscover.theme

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class FeedSource(val key: String) {
    DISCOVER("discover"),
    NEWS("news"),
    NPR("npr");

    companion object {
        fun fromKey(key: String?): FeedSource =
            entries.firstOrNull { it.key == key } ?: DISCOVER
    }
}

object ThemePreferences {
    private const val PREFS_NAME = "nova_rediscovery_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_FEED_SOURCE = "feed_source"

    fun getFeedSource(context: Context): FeedSource {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return FeedSource.fromKey(prefs.getString(KEY_FEED_SOURCE, FeedSource.DISCOVER.key))
    }

    fun setFeedSource(context: Context, source: FeedSource) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_FEED_SOURCE, source.key).apply()
    }

    fun getThemeMode(context: Context): ThemeMode {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.key))
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
    }

    fun isDarkResolved(context: Context): Boolean {
        return when (getThemeMode(context)) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> {
                val nightMask = context.applicationContext.resources.configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK
                nightMask == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    fun applyAppCompatNightMode(context: Context) {
        val nightMode = when (getThemeMode(context)) {
            ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }
}
