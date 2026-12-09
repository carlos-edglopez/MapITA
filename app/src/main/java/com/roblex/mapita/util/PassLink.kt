package com.roblex.mapita.util

/**
 * Content of a visitor QR: `mapita://pass/{passId}`.
 * The pass id is the document id in the `qrPasses` collection.
 */
object PassLink {
    const val PREFIX = "mapita://pass/"

    // Firestore auto-ids are 20 alphanumeric characters; ids typed by hand may also use - and _.
    private val passIdPattern = Regex("^[A-Za-z0-9_-]{1,64}$")

    /** Returns the pass id inside a scanned QR, or null if the QR is not a MapITA pass. */
    fun parsePassId(raw: String?): String? {
        val value = raw?.trim() ?: return null
        if (!value.startsWith(PREFIX, ignoreCase = true)) return null
        val passId = value.substring(PREFIX.length).trimEnd('/')
        return passId.takeIf { passIdPattern.matches(it) }
    }

    /** Builds the QR content for [passId] (handy for generating test QR codes). */
    fun build(passId: String): String = PREFIX + passId
}
