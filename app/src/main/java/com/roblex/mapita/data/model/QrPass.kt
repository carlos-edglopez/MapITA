package com.roblex.mapita.data.model

/** Shared temporary pass (`qrPasses/{passId}`), created by hand in the Firebase console. */
data class QrPass(
    val id: String,
    val name: String,
    val expiresAtMillis: Long,
    val active: Boolean,
) {
    fun isValid(nowMillis: Long = System.currentTimeMillis()): Boolean =
        active && expiresAtMillis > nowMillis

    fun remainingMillis(nowMillis: Long = System.currentTimeMillis()): Long =
        (expiresAtMillis - nowMillis).coerceAtLeast(0L)
}
