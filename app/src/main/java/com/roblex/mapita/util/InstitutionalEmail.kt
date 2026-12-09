package com.roblex.mapita.util

/**
 * Email rule for registering and signing in with email and password.
 *
 * Only [ALLOWED_DOMAINS] are accepted. Gmail was added because the institutional mail server
 * does not deliver Firebase verification emails. Keep this list in sync with isMember() in
 * firestore.rules, which enforces the same domains on the server.
 */
object InstitutionalEmail {
    const val DOMAIN = "aguascalientes.tecnm.mx"

    val ALLOWED_DOMAINS = setOf(DOMAIN, "gmail.com")

    // Group 1 captures the domain so it can be checked against ALLOWED_DOMAINS.
    private val pattern = Regex("^[a-z0-9._%+-]+@([a-z0-9.-]+)$")

    /** Removes spaces and lowercases the address so the same account is not typed in two ways. */
    fun normalize(email: String): String = email.trim().lowercase()

    /** True if [email] is a well-formed address in one of the allowed domains. */
    fun isValid(email: String): Boolean {
        val match = pattern.matchEntire(normalize(email)) ?: return false
        return match.groupValues[1] in ALLOWED_DOMAINS
    }
}
