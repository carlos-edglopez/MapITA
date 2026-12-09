package com.roblex.mapita.data.model

/** Subject of the member's schedule (`schedules/{uid}/subjects/{subjectId}`). */
data class Subject(
    /** Blank when the subject has not been saved yet. */
    val id: String = "",
    val name: String,
    /** Optional. Empty when the member did not set it. */
    val teacher: String = "",
    /** Index of the subject color (see ui/schedule/SubjectColors.kt). */
    val colorIndex: Int = 0,
)
