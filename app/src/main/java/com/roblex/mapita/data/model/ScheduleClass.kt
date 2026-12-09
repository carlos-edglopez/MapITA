package com.roblex.mapita.data.model

import java.time.DayOfWeek

/**
 * Weekly class of a subject (`schedules/{uid}/classes/{classId}`).
 * It repeats every week on each day in [days].
 */
data class ScheduleClass(
    /** Blank when the class has not been saved yet. */
    val id: String = "",
    val subjectId: String,
    /** Weekly frequency. Never empty for a saved class. */
    val days: Set<DayOfWeek>,
    /** Minutes since midnight (e.g. 7:30 = 450). */
    val startMinutes: Int,
    /** Minutes since midnight. Always greater than [startMinutes]. */
    val endMinutes: Int,
    /** Free text shown to the user (e.g. "Aula 12"). Optional. */
    val room: String = "",
    /** Area of the campus map used by "Go to room". Null when the class is not linked to an area. */
    val areaId: String? = null,
)
