package com.roblex.mapita.data.repository

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.core.os.LocaleListCompat
import com.roblex.mapita.data.model.AppLanguage
import com.roblex.mapita.data.model.ThemeMode

/**
 * Device-only app preferences: light/dark mode and language.
 *
 * - Theme: saved in SharedPreferences (AppCompat does not persist the night mode) and applied with
 *   [AppCompatDelegate.setDefaultNightMode]. Compose picks it up through isSystemInDarkTheme(),
 *   so MapITATheme needs no changes.
 * - Language: applied with [AppCompatDelegate.setApplicationLocales]. Android 13+ stores it in the
 *   system and AppCompat stores it on Android 12 and lower (autoStoreLocales in the Manifest),
 *   so it is not saved here.
 *
 * Both AppCompat calls recreate the activity when the value changes. Call them on the main thread.
 * SharedPreferences is used instead of DataStore on purpose: the theme has to be read synchronously
 * in MainActivity before the first frame, and the file only holds one small value.
 */
class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Saved theme. Defaults to [ThemeMode.SYSTEM] when nothing (or an unknown value) is stored. */
    val themeMode: ThemeMode
        get() {
            val saved = prefs.getString(KEY_THEME_MODE, null)
            return ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.SYSTEM
        }

    /** Saves and applies [mode]. */
    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
        applyThemeMode(mode)
    }

    /** Applies the saved theme. Call it in MainActivity.onCreate before super.onCreate. */
    fun applySavedThemeMode() = applyThemeMode(themeMode)

    /** Current app language, or [AppLanguage.SYSTEM] when the app follows the phone language. */
    val language: AppLanguage
        get() = AppLanguage.fromTag(AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag())

    /** Applies [language]. [AppLanguage.SYSTEM] clears the app language so it follows the phone. */
    fun setLanguage(language: AppLanguage) {
        val locales = language.tag
            ?.let { LocaleListCompat.forLanguageTags(it) }
            ?: LocaleListCompat.getEmptyLocaleList()
        AppCompatDelegate.setApplicationLocales(locales)
    }

    private fun applyThemeMode(mode: ThemeMode) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            },
        )
    }

    private companion object {
        const val PREFS_NAME = "settings"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
