package com.roblex.mapita.util

/** Password rules shared by Register and Change password. Firebase requires at least 6 characters. */
object PasswordRules {
    const val MIN_LENGTH = 6

    fun isLongEnough(password: String): Boolean = password.length >= MIN_LENGTH
}
