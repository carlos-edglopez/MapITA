package com.roblex.mapita.util

/**
 * Institutional email rule: only `@aguascalientes.tecnm.mx` accounts can register or sign in
 * with email and password. Firestore rules enforce the same domain on the server.
 */
object InstitutionalEmail {
    const val DOMAIN = "aguascalientes.tecnm.mx"

    private val pattern = Regex("^[a-z0-9._%+-]+@aguascalientes\\.tecnm\\.mx$")

    /** Removes spaces and lowercases the address so the same account is not typed in two ways. */
    fun normalize(email: String): String = email.trim().lowercase()

    /** True if [email] is a well-formed address in the institutional domain. */
    fun isValid(email: String): Boolean = pattern.matches(normalize(email))
}
