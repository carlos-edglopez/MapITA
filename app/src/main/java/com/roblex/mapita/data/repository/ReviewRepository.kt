package com.roblex.mapita.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.roblex.mapita.data.model.AuthUser
import com.roblex.mapita.data.model.Review
import com.roblex.mapita.util.suspendRunCatching
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * CRUD of `areas/{areaId}/reviews`. The Firestore rules only let members (verified institutional
 * email) write, and each member can only edit or delete their own reviews.
 * The parent `areas/{areaId}` document does not need to exist.
 */
class ReviewRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private fun reviews(areaId: String) =
        db.collection(AREAS).document(areaId).collection(REVIEWS)

    /**
     * Real-time reviews of an area, newest first.
     * On a listener error (for example, no permission) it emits a failure and completes.
     */
    fun observeReviews(areaId: String): Flow<Result<List<Review>>> = callbackFlow {
        val registration = reviews(areaId)
            .orderBy(FIELD_CREATED_AT, Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    close()
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toReview() }.orEmpty()
                trySend(Result.success(list))
            }
        awaitClose { registration.remove() }
    }

    suspend fun addReview(areaId: String, author: AuthUser, rating: Int, text: String): Result<Unit> =
        suspendRunCatching {
            val authorName = author.displayName?.takeIf { it.isNotBlank() }
                ?: author.email?.substringBefore('@')
                ?: ""
            reviews(areaId).add(
                mapOf(
                    FIELD_AUTHOR_UID to author.uid,
                    FIELD_AUTHOR_NAME to authorName,
                    FIELD_RATING to rating,
                    FIELD_TEXT to text.trim(),
                    // The rules require createdAt == request.time.
                    FIELD_CREATED_AT to FieldValue.serverTimestamp(),
                ),
            ).await()
            Unit
        }

    /** The rules only allow changing rating, text and updatedAt. */
    suspend fun updateReview(areaId: String, reviewId: String, rating: Int, text: String): Result<Unit> =
        suspendRunCatching {
            reviews(areaId).document(reviewId).update(
                mapOf<String, Any>(
                    FIELD_RATING to rating,
                    FIELD_TEXT to text.trim(),
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                ),
            ).await()
            Unit
        }

    suspend fun deleteReview(areaId: String, reviewId: String): Result<Unit> = suspendRunCatching {
        reviews(areaId).document(reviewId).delete().await()
        Unit
    }

    private fun DocumentSnapshot.toReview(): Review? {
        val authorUid = getString(FIELD_AUTHOR_UID) ?: return null
        return Review(
            id = id,
            authorUid = authorUid,
            authorName = getString(FIELD_AUTHOR_NAME).orEmpty(),
            rating = (getLong(FIELD_RATING) ?: 0L).toInt().coerceIn(0, Review.MAX_RATING),
            text = getString(FIELD_TEXT).orEmpty(),
            // ESTIMATE: a review that was just sent shows the local time until the server confirms it.
            createdAtMillis = getTimestamp(FIELD_CREATED_AT, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()
                ?.time,
            edited = contains(FIELD_UPDATED_AT),
        )
    }

    private companion object {
        const val AREAS = "areas"
        const val REVIEWS = "reviews"
        const val FIELD_AUTHOR_UID = "authorUid"
        const val FIELD_AUTHOR_NAME = "authorName"
        const val FIELD_RATING = "rating"
        const val FIELD_TEXT = "text"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_UPDATED_AT = "updatedAt"
    }
}
