package uz.kabir.checkeyesight.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {
    private const val PREFERENCES = "theme"
    private const val LEGACY_DARK_MODE = "isDarkModeOn"
    private const val LEGACY_THEME_MIGRATED = "legacy_theme_migrated"

    fun initialize(context: Context) {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!preferences.getBoolean(LEGACY_THEME_MIGRATED, false)) {
                if (preferences.contains(LEGACY_DARK_MODE)) {
                    setPlatformNightMode(context, preferences.getBoolean(LEGACY_DARK_MODE, false))
                }
                preferences.edit().putBoolean(LEGACY_THEME_MIGRATED, true).apply()
            }
        } else {
            val mode = if (preferences.contains(LEGACY_DARK_MODE)) {
                if (preferences.getBoolean(LEGACY_DARK_MODE, false)) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            } else AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            AppCompatDelegate.setDefaultNightMode(mode)
        }
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setPlatformNightMode(context, enabled)
        } else {
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
                .putBoolean(LEGACY_DARK_MODE, enabled).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }

    private fun setPlatformNightMode(context: Context, enabled: Boolean) {
        context.getSystemService(UiModeManager::class.java).setApplicationNightMode(
            if (enabled) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
        )
    }
}
