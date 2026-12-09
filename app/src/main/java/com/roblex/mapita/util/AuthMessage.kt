package com.roblex.mapita.util

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

/**
 * Messages shown by the authentication screens.
 * ViewModels keep this enum in their UiState (never text). The UI turns it into text with
 * `AuthMessage.text()` in `ui/components/AuthMessageText.kt`, the only file to translate.
 */
enum class AuthMessage(val isError: Boolean = true) {
    // Form validation
    EMPTY_FIELDS,
    NOT_INSTITUTIONAL_EMAIL,
    WEAK_PASSWORD,
    PASSWORDS_DO_NOT_MATCH,

    // Firebase errors
    WRONG_CREDENTIALS,
    USER_DISABLED,
    EMAIL_IN_USE,
    RECENT_LOGIN_REQUIRED,
    TOO_MANY_REQUESTS,
    NETWORK,
    PERMISSION_DENIED,
    UNKNOWN,

    // QR visitor access
    INVALID_QR,
    PASS_NOT_VALID,
    SCANNER_UNAVAILABLE,

    // Email verification and password reset
    VERIFICATION_EMAIL_SENT(isError = false),
    EMAIL_NOT_VERIFIED_YET,
    RESET_EMAIL_SENT(isError = false),
}

/** Maps a Firebase exception (from a repository Result) to the message to show. */
fun Throwable.toAuthMessage(): AuthMessage = when (this) {
    is FirebaseNetworkException -> AuthMessage.NETWORK
    is FirebaseTooManyRequestsException -> AuthMessage.TOO_MANY_REQUESTS
    // Must go before FirebaseAuthInvalidCredentialsException, because it extends it.
    is FirebaseAuthWeakPasswordException -> AuthMessage.WEAK_PASSWORD
    // With email enumeration protection, a wrong email or password both land here.
    is FirebaseAuthInvalidCredentialsException -> AuthMessage.WRONG_CREDENTIALS
    is FirebaseAuthInvalidUserException ->
        if (errorCode == "ERROR_USER_DISABLED") AuthMessage.USER_DISABLED else AuthMessage.WRONG_CREDENTIALS
    is FirebaseAuthUserCollisionException -> AuthMessage.EMAIL_IN_USE
    is FirebaseAuthRecentLoginRequiredException -> AuthMessage.RECENT_LOGIN_REQUIRED
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> AuthMessage.PERMISSION_DENIED
        FirebaseFirestoreException.Code.UNAVAILABLE -> AuthMessage.NETWORK
        else -> AuthMessage.UNKNOWN
    }
    else -> AuthMessage.UNKNOWN
}
