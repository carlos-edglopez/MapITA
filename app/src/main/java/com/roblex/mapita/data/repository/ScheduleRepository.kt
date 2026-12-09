package com.roblex.mapita.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.roblex.mapita.data.model.AreaOption
import com.roblex.mapita.data.model.ScheduleClass
import com.roblex.mapita.data.model.Subject
import com.roblex.mapita.util.suspendRunCatching
import java.time.DayOfWeek
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Schedule of the signed-in member:
 * - Subjects: `schedules/{uid}/subjects/{subjectId}` (name, teacher, colorIndex)
 * - Weekly classes: `schedules/{uid}/classes/{classId}` (subjectId, days, start, end, room, areaId)
 *
 * It also reads `areas` (read-only) so a class can be linked to a place on the map.
 * Every call uses the current user's uid; only members can open the Schedule screens.
 */
class ScheduleRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private val subjects: CollectionReference
        get() = userSchedule().collection(SUBJECTS)

    private val classes: CollectionReference
        get() = userSchedule().collection(CLASSES)

    private val areas: CollectionReference
        get() = db.collection(AREAS)

    private fun userSchedule(): DocumentReference {
        val uid = auth.currentUser?.uid ?: error("No signed-in user")
        return db.collection(SCHEDULES).document(uid)
    }

    // ---------- Subjects ----------

    /** Real-time subjects sorted by name. The flow fails if the listener fails (e.g. permission denied). */
    fun observeSubjects(): Flow<List<Subject>> = callbackFlow {
        val registration = subjects.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val list = snapshot?.documents.orEmpty()
                .mapNotNull { it.toSubject() }
                .sortedBy { it.name.lowercase() }
            trySend(list)
        }
        awaitClose { registration.remove() }
    }

    /** Creates the subject when its id is blank, otherwise replaces it. Returns the subject id. */
    suspend fun saveSubject(subject: Subject): Result<String> = suspendRunCatching {
        val document = if (subject.id.isBlank()) subjects.document() else subjects.document(subject.id)
        document.set(subject.toFirestore()).await()
        document.id
    }

    /** Deletes the subject together with all its classes, in a single batch. */
    suspend fun deleteSubject(subjectId: String): Result<Unit> = suspendRunCatching {
        val subjectClasses = classes.whereEqualTo(FIELD_SUBJECT_ID, subjectId).get().await()
        db.runBatch { batch ->
            subjectClasses.documents.forEach { batch.delete(it.reference) }
            batch.delete(subjects.document(subjectId))
        }.await()
        Unit
    }

    // ---------- Classes ----------

    /** Real-time classes sorted by start time. The flow fails if the listener fails. */
    fun observeClasses(): Flow<List<ScheduleClass>> = callbackFlow {
        val registration = classes.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val list = snapshot?.documents.orEmpty()
                .mapNotNull { it.toScheduleClass() }
                .sortedBy { it.startMinutes }
            trySend(list)
        }
        awaitClose { registration.remove() }
    }

    /** One-shot read. Returns null if the class does not exist. */
    suspend fun getClass(classId: String): Result<ScheduleClass?> = suspendRunCatching {
        classes.document(classId).get().await().toScheduleClass()
    }

    /** Creates the class when its id is blank, otherwise replaces it. Returns the class id. */
    suspend fun saveClass(scheduleClass: ScheduleClass): Result<String> = suspendRunCatching {
        val document = if (scheduleClass.id.isBlank()) {
            classes.document()
        } else {
            classes.document(scheduleClass.id)
        }
        document.set(scheduleClass.toFirestore()).await()
        document.id
    }

    suspend fun deleteClass(classId: String): Result<Unit> = suspendRunCatching {
        classes.document(classId).delete().await()
        Unit
    }

    // ---------- Areas (read-only) ----------

    /** Every area of the campus map, sorted by name. */
    suspend fun getAreaOptions(): Result<List<AreaOption>> = suspendRunCatching {
        areas.get().await().documents
            .mapNotNull { it.toAreaOption() }
            .sortedBy { it.name.lowercase() }
    }

    /** One-shot read. Returns null if the area does not exist. */
    suspend fun getArea(areaId: String): Result<AreaOption?> = suspendRunCatching {
        areas.document(areaId).get().await().toAreaOption()
    }

    // ---------- Mapping ----------

    private fun Subject.toFirestore(): Map<String, Any> = mapOf(
        FIELD_NAME to name.trim(),
        FIELD_TEACHER to teacher.trim(),
        FIELD_COLOR_INDEX to colorIndex,
    )

    private fun ScheduleClass.toFirestore(): Map<String, Any?> = mapOf(
        FIELD_SUBJECT_ID to subjectId,
        // ISO numbers: 1 = Monday ... 7 = Sunday
        FIELD_DAYS to days.map { it.value }.sorted(),
        FIELD_START to startMinutes,
        FIELD_END to endMinutes,
        FIELD_ROOM to room.trim(),
        FIELD_AREA_ID to areaId,
    )

    private fun DocumentSnapshot.toSubject(): Subject? {
        if (!exists()) return null
        return Subject(
            id = id,
            name = getString(FIELD_NAME).orEmpty(),
            teacher = getString(FIELD_TEACHER).orEmpty(),
            colorIndex = getLong(FIELD_COLOR_INDEX)?.toInt() ?: 0,
        )
    }

    private fun DocumentSnapshot.toScheduleClass(): ScheduleClass? {
        if (!exists()) return null
        // Invalid or missing values are skipped instead of crashing.
        val days = (get(FIELD_DAYS) as? List<*>).orEmpty()
            .mapNotNull { (it as? Number)?.toInt() }
            .filter { it in 1..7 }
            .map { DayOfWeek.of(it) }
            .toSet()
        return ScheduleClass(
            id = id,
            subjectId = getString(FIELD_SUBJECT_ID).orEmpty(),
            days = days,
            startMinutes = getLong(FIELD_START)?.toInt() ?: 0,
            endMinutes = getLong(FIELD_END)?.toInt() ?: 0,
            room = getString(FIELD_ROOM).orEmpty(),
            areaId = getString(FIELD_AREA_ID)?.takeIf { it.isNotBlank() },
        )
    }

    private fun DocumentSnapshot.toAreaOption(): AreaOption? {
        if (!exists()) return null
        return AreaOption(
            id = id,
            name = getString(FIELD_NAME)?.takeIf { it.isNotBlank() } ?: id,
            building = getString(FIELD_BUILDING).orEmpty(),
        )
    }

    private companion object {
        const val SCHEDULES = "schedules"
        const val SUBJECTS = "subjects"
        const val CLASSES = "classes"
        const val AREAS = "areas"

        const val FIELD_NAME = "name"
        const val FIELD_TEACHER = "teacher"
        const val FIELD_COLOR_INDEX = "colorIndex"
        const val FIELD_BUILDING = "building"

        const val FIELD_SUBJECT_ID = "subjectId"
        const val FIELD_DAYS = "days"
        const val FIELD_START = "start"
        const val FIELD_END = "end"
        const val FIELD_ROOM = "room"
        const val FIELD_AREA_ID = "areaId"
    }
}
