package com.roblex.mapita.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.roblex.mapita.data.model.QrPass
import com.roblex.mapita.data.model.Visitor
import com.roblex.mapita.util.suspendRunCatching
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

/**
 * QR passes (`qrPasses`, read-only for the app) and the visitors linked to them (`visitors`).
 */
class PassRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private val passes get() = db.collection(PASSES)
    private val visitors get() = db.collection(VISITORS)

    /** One-shot read. Returns null if the pass does not exist. */
    suspend fun getPass(passId: String): Result<QrPass?> = suspendRunCatching {
        passes.document(passId).get().await().toQrPass()
    }

    /**
     * Real-time pass updates. Emits null if the pass does not exist or can no longer be read
     * (for example, right after signing out), so collectors never crash on listener errors.
     */
    fun observePass(passId: String): Flow<QrPass?> = callbackFlow {
        val registration = passes.document(passId).addSnapshotListener { snapshot, error ->
            trySend(if (error != null) null else snapshot?.toQrPass())
        }
        awaitClose { registration.remove() }
    }.distinctUntilChanged()

    /** Creates `visitors/{uid}`. Firestore rules reject it if the pass is inactive or expired. */
    suspend fun joinPass(uid: String, passId: String): Result<Unit> = suspendRunCatching {
        visitors.document(uid).set(
            mapOf(
                FIELD_PASS_ID to passId,
                FIELD_JOINED_AT to FieldValue.serverTimestamp(),
            ),
        ).await()
        Unit
    }

    /** One-shot read. Returns null if this user never joined a pass. */
    suspend fun getVisitor(uid: String): Result<Visitor?> = suspendRunCatching {
        visitors.document(uid).get().await().toVisitor()
    }

    /** Real-time updates of `visitors/{uid}`. Emits null if it does not exist or cannot be read. */
    fun observeVisitor(uid: String): Flow<Visitor?> = callbackFlow {
        val registration = visitors.document(uid).addSnapshotListener { snapshot, error ->
            trySend(if (error != null) null else snapshot?.toVisitor())
        }
        awaitClose { registration.remove() }
    }.distinctUntilChanged()

    /** Deletes `visitors/{uid}` (when the pass expires or the visitor leaves). */
    suspend fun leavePass(uid: String): Result<Unit> = suspendRunCatching {
        visitors.document(uid).delete().await()
        Unit
    }

    private fun DocumentSnapshot.toQrPass(): QrPass? {
        if (!exists()) return null
        // Missing fields make the pass invalid instead of crashing.
        return QrPass(
            id = id,
            name = getString(FIELD_NAME).orEmpty(),
            expiresAtMillis = getTimestamp(FIELD_EXPIRES_AT)?.toDate()?.time ?: 0L,
            active = getBoolean(FIELD_ACTIVE) ?: false,
        )
    }

    private fun DocumentSnapshot.toVisitor(): Visitor? {
        if (!exists()) return null
        val passId = getString(FIELD_PASS_ID) ?: return null
        return Visitor(uid = id, passId = passId)
    }

    private companion object {
        const val PASSES = "qrPasses"
        const val VISITORS = "visitors"
        const val FIELD_NAME = "name"
        const val FIELD_EXPIRES_AT = "expiresAt"
        const val FIELD_ACTIVE = "active"
        const val FIELD_PASS_ID = "passId"
        const val FIELD_JOINED_AT = "joinedAt"
    }
}
