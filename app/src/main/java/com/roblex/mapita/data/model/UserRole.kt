package com.roblex.mapita.data.model

/** Derived from the sign-in method. It is never stored in Firestore. */
enum class UserRole {
    /** Student or teacher signed in with a verified institutional email. */
    MEMBER,

    /** Guest signed in anonymously with a QR pass. */
    VISITOR,
}
