package com.roblex.mapita.data.model

/** Link between an anonymous user and the pass they joined (`visitors/{uid}`). */
data class Visitor(
    val uid: String,
    val passId: String,
)
