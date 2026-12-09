package com.roblex.mapita.data.model

/** Snapshot of the Firebase user with only the fields the app needs. */
data class AuthUser(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val isAnonymous: Boolean,
    val isEmailVerified: Boolean,
)
