package com.roblex.mapita.data.repository

import android.content.Context
import androidx.core.content.edit

/**
 * Remembers on this device whether the onboarding was already shown.
 * SharedPreferences, same as SettingsRepository: Splash reads it once and it holds one boolean.
 */
class OnboardingRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val isCompleted: Boolean
        get() = prefs.getBoolean(KEY_COMPLETED, false)

    fun markCompleted() {
        prefs.edit { putBoolean(KEY_COMPLETED, true) }
    }

    private companion object {
        const val PREFS_NAME = "onboarding"
        const val KEY_COMPLETED = "completed"
    }
}
