package com.roblex.mapita.data.model

/** Light/dark mode chosen in Settings. [SYSTEM] follows the phone setting. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * App language chosen in Settings.
 * [tag] is the BCP 47 language tag (the same ones listed in res/xml/locale_config.xml).
 * [SYSTEM] has no tag: the app follows the phone language.
 */
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    SPANISH("es"),
    ENGLISH("en"),
    PORTUGUESE("pt"),
    ;

    companion object {
        /** Matches only the language part, so "es-MX" is [SPANISH]. Unknown or null tags are [SYSTEM]. */
        fun fromTag(tag: String?): AppLanguage {
            val language = tag?.substringBefore('-') ?: return SYSTEM
            return entries.firstOrNull { it.tag == language } ?: SYSTEM
        }
    }
}
