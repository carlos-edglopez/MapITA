package com.roblex.mapita.data.repository

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.roblex.mapita.data.model.AuthUser
import com.roblex.mapita.util.InstitutionalEmail
import com.roblex.mapita.util.suspendRunCatching
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

/**
 * Firebase Auth access (institutional email/password and anonymous sign-in for QR visitors)
 * plus the `users/{uid}` profile document.
 *
 * ViewModels validate the institutional email with [InstitutionalEmail] before calling this class.
 */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val passRepository: PassRepository = PassRepository(db),
) {
    val currentUser: AuthUser?
        get() = auth.currentUser?.toAuthUser()

    /**
     * Emits the signed-in user (or null) on sign-in, sign-out and ID token refresh.
     * The token refresh in [reloadAndCheckVerified] is what makes a newly verified email show up here.
     */
    fun observeAuthUser(): Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.IdTokenListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toAuthUser())
        }
        auth.addIdTokenListener(listener)
        // Emit the current value right away; distinctUntilChanged drops the duplicate.
        trySend(auth.currentUser?.toAuthUser())
        awaitClose { auth.removeIdTokenListener(listener) }
    }.distinctUntilChanged()

    /** Email/password sign-in. If the email is already verified, creates `users/{uid}` when missing. */
    suspend fun signIn(email: String, password: String): Result<AuthUser> = suspendRunCatching {
        val user = auth.signInWithEmailAndPassword(InstitutionalEmail.normalize(email), password)
            .await().user ?: error("Sign-in returned no user")
        if (user.isEmailVerified) createProfileIfMissing(user)
        user.toAuthUser()
    }

    /** Creates the account, saves the display name and sends the verification email. */
    suspend fun register(name: String, email: String, password: String): Result<Unit> = suspendRunCatching {
        val user = auth.createUserWithEmailAndPassword(InstitutionalEmail.normalize(email), password)
            .await().user ?: error("Registration returned no user")
        // The account already exists here. If these steps fail, Verify email can resend the link.
        suspendRunCatching {
            val request = UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()
            user.updateProfile(request).await()
        }
        suspendRunCatching { user.sendEmailVerification().await() }
        Unit
    }

    suspend fun sendEmailVerification(): Result<Unit> = suspendRunCatching {
        val user = auth.currentUser ?: error("No signed-in user")
        user.sendEmailVerification().await()
        Unit
    }

    /**
     * Reloads the user from the server and returns whether the email is verified.
     * When it just became verified, forces a new ID token (so Firestore rules see
     * `email_verified == true`) and creates `users/{uid}` if missing.
     * Fails with FirebaseAuthInvalidUserException if the account was deleted or disabled.
     */
    suspend fun reloadAndCheckVerified(): Result<Boolean> = suspendRunCatching {
        val user = auth.currentUser ?: error("No signed-in user")
        val wasVerified = user.isEmailVerified
        user.reload().await()
        val refreshed = auth.currentUser ?: error("No signed-in user")
        if (refreshed.isEmailVerified && !wasVerified) {
            refreshed.getIdToken(true).await()
            createProfileIfMissing(refreshed)
        }
        refreshed.isEmailVerified
    }

    /** With email enumeration protection it succeeds even if the account does not exist. */
    suspend fun sendPasswordReset(email: String): Result<Unit> = suspendRunCatching {
        auth.sendPasswordResetEmail(InstitutionalEmail.normalize(email)).await()
        Unit
    }

    /**
     * Changes the password of the signed-in member. Firebase only allows it after a recent sign-in,
     * so it re-authenticates with [currentPassword] first (no need to sign out and back in).
     * Errors: wrong current password -> FirebaseAuthInvalidCredentialsException,
     * weak new password -> FirebaseAuthWeakPasswordException (both mapped by toAuthMessage()).
     * ViewModels validate [newPassword] with PasswordRules before calling this.
     */
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> = suspendRunCatching {
        val user = auth.currentUser ?: error("No signed-in user")
        val email = user.email ?: error("Only email/password accounts have a password")
        user.reauthenticate(EmailAuthProvider.getCredential(email, currentPassword)).await()
        user.updatePassword(newPassword).await()
        Unit
    }

    /** Anonymous sign-in for QR visitors. Returns the new uid. */
    suspend fun signInAnonymously(): Result<String> = suspendRunCatching {
        auth.signInAnonymously().await().user?.uid ?: error("Anonymous sign-in returned no user")
    }

    /**
     * Signs out. For visitors it also deletes `visitors/{uid}` and the anonymous account.
     * Both are best effort: sign-out always happens.
     */
    suspend fun signOut() {
        val user = auth.currentUser
        if (user != null && user.isAnonymous) {
            passRepository.leavePass(user.uid)
            suspendRunCatching { user.delete().await() }
        }
        auth.signOut()
    }

    /** Not critical for signing in: failures are ignored and retried on the next sign-in. */
    private suspend fun createProfileIfMissing(user: FirebaseUser) {
        suspendRunCatching {
            val document = db.collection(USERS).document(user.uid)
            if (!document.get().await().exists()) {
                document.set(
                    mapOf(
                        FIELD_NAME to user.displayName.orEmpty(),
                        FIELD_EMAIL to user.email.orEmpty(),
                    ),
                ).await()
            }
        }
    }

    private fun FirebaseUser.toAuthUser() = AuthUser(
        uid = uid,
        email = email,
        displayName = displayName,
        isAnonymous = isAnonymous,
        isEmailVerified = isEmailVerified,
    )

    private companion object {
        const val USERS = "users"
        const val FIELD_NAME = "name"
        const val FIELD_EMAIL = "email"
    }
}
