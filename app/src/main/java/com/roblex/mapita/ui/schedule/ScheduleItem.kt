package com.roblex.mapita.ui.schedule

import com.roblex.mapita.data.model.ScheduleClass
import com.roblex.mapita.data.model.Subject

/** A weekly class together with its subject, ready to show on screen. */
data class ScheduleItem(
    val scheduleClass: ScheduleClass,
    val subject: Subject,
)

/** Joins classes with their subjects. Classes whose subject no longer exists are left out. */
fun buildScheduleItems(
    subjects: List<Subject>,
    classes: List<ScheduleClass>,
): List<ScheduleItem> {
    val subjectsById = subjects.associateBy { it.id }
    return classes.mapNotNull { scheduleClass ->
        subjectsById[scheduleClass.subjectId]?.let { subject -> ScheduleItem(scheduleClass, subject) }
    }
}
