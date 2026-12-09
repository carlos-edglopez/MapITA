package com.roblex.mapita.data.model

/** Review of an area (`areas/{areaId}/reviews/{reviewId}`). Only members can write reviews. */
data class Review(
    val id: String,
    val authorUid: String,
    val authorName: String,
    val rating: Int,
    val text: String,
    /** Null while the server timestamp is not available yet. */
    val createdAtMillis: Long?,
    val edited: Boolean,
) {
    companion object {
        /** Same limits as the Firestore rules (`validReview`). */
        const val MAX_RATING = 5
        const val MAX_TEXT_LENGTH = 500
    }
}
