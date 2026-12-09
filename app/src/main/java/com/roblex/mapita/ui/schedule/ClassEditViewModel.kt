package com.roblex.mapita.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roblex.mapita.data.model.AreaOption
import com.roblex.mapita.data.model.ScheduleClass
import com.roblex.mapita.data.model.Subject
import com.roblex.mapita.data.repository.ScheduleRepository
import java.time.DayOfWeek
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Max length of the room text. firestore.rules checks the same value. */
const val ROOM_MAX_LENGTH = 50

private const val DEFAULT_START_MINUTES = 7 * 60
private const val DEFAULT_END_MINUTES = 8 * 60
private const val DEFAULT_DURATION_MINUTES = 60

/** One-time messages shown in a snackbar. The screen turns them into text. */
enum class ClassEditMessage { SAVE_FAILED, SUBJECT_SAVE_FAILED }

data class ClassEditUiState(
    val isLoading: Boolean = true,
    /** The class to edit could not be loaded (deleted or no connection). */
    val loadError: Boolean = false,
    val isEditing: Boolean = false,
    val subjects: List<Subject> = emptyList(),
    val areas: List<AreaOption> = emptyList(),

    // ---------- Form ----------
    val subjectId: String? = null,
    val days: Set<DayOfWeek> = emptySet(),
    val startMinutes: Int = DEFAULT_START_MINUTES,
    val endMinutes: Int = DEFAULT_END_MINUTES,
    val room: String = "",
    val areaId: String? = null,

    /** Validation errors are shown only after the first save attempt. */
    val showErrors: Boolean = false,
    val isSaving: Boolean = false,
    /** True once the class was saved. The screen then goes back. */
    val saved: Boolean = false,

    // ---------- Inline "new subject" dialog ----------
    val subjectDialogOpen: Boolean = false,
    val isSavingSubject: Boolean = false,

    val message: ClassEditMessage? = null,
) {
    val selectedSubject: Subject?
        get() = subjects.firstOrNull { it.id == subjectId }

    val selectedArea: AreaOption?
        get() = areas.firstOrNull { it.id == areaId }

    val subjectError: Boolean get() = selectedSubject == null
    val daysError: Boolean get() = days.isEmpty()
    val timeError: Boolean get() = endMinutes <= startMinutes
    val isValid: Boolean get() = !subjectError && !daysError && !timeError
}

/**
 * Create ([classId] = null) or edit a weekly class.
 * Required: subject, at least one day of the week, and an end time after the start time.
 * A new subject can be created from here without leaving the form.
 */
class ClassEditViewModel(
    private val classId: String?,
    private val repository: ScheduleRepository = ScheduleRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClassEditUiState(isEditing = classId != null))
    val uiState: StateFlow<ClassEditUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    /** True once the class being edited filled the form, so a retry does not overwrite the user's changes. */
    private var formLoaded = false

    init {
        load()
    }

    /** Loads areas, the class (when editing) and the subjects. Also used by the "Retry" button. */
    fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true, loadError = false) }
        loadJob = viewModelScope.launch {
            // Areas are optional: without them the class just cannot use "Go to room".
            val areas = repository.getAreaOptions().getOrDefault(emptyList())
            _uiState.update { it.copy(areas = areas) }

            if (classId != null && !formLoaded) {
                val scheduleClass = repository.getClass(classId).getOrNull()
                if (scheduleClass == null) {
                    _uiState.update { it.copy(isLoading = false, loadError = true) }
                    return@launch
                }
                formLoaded = true
                _uiState.update {
                    it.copy(
                        subjectId = scheduleClass.subjectId,
                        days = scheduleClass.days,
                        startMinutes = scheduleClass.startMinutes,
                        endMinutes = scheduleClass.endMinutes,
                        room = scheduleClass.room,
                        areaId = scheduleClass.areaId,
                    )
                }
            }

            // Real time, so a subject created from this screen shows up in the list right away.
            repository.observeSubjects()
                .catch { _uiState.update { state -> state.copy(isLoading = false, loadError = true) } }
                .collect { subjects ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            subjects = subjects,
                            // With a single subject, select it for the user.
                            subjectId = state.subjectId ?: subjects.singleOrNull()?.id,
                        )
                    }
                }
        }
    }

    // ---------- Form ----------

    fun selectSubject(subjectId: String) {
        _uiState.update { it.copy(subjectId = subjectId) }
    }

    fun toggleDay(day: DayOfWeek) {
        _uiState.update { state ->
            state.copy(days = if (day in state.days) state.days - day else state.days + day)
        }
    }

    /** When the new start time reaches the end time, the end moves too and keeps the duration. */
    fun setStartTime(minutes: Int) {
        _uiState.update { state ->
            val duration = (state.endMinutes - state.startMinutes)
                .takeIf { it > 0 } ?: DEFAULT_DURATION_MINUTES
            val end = if (minutes < state.endMinutes) {
                state.endMinutes
            } else {
                (minutes + duration).coerceAtMost(LAST_MINUTE_OF_DAY)
            }
            state.copy(startMinutes = minutes, endMinutes = end)
        }
    }

    fun setEndTime(minutes: Int) {
        _uiState.update { it.copy(endMinutes = minutes) }
    }

    fun setRoom(room: String) {
        if (room.length <= ROOM_MAX_LENGTH) {
            _uiState.update { it.copy(room = room) }
        }
    }

    /** [area] null = no area. If the room is still empty, it takes the area name. */
    fun selectArea(area: AreaOption?) {
        _uiState.update { state ->
            state.copy(
                areaId = area?.id,
                room = if (state.room.isBlank() && area != null) {
                    area.name.take(ROOM_MAX_LENGTH)
                } else {
                    state.room
                },
            )
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return

        val subjectId = state.selectedSubject?.id
        if (!state.isValid || subjectId == null) {
            _uiState.update { it.copy(showErrors = true) }
            return
        }

        _uiState.update { it.copy(isSaving = true, showErrors = true) }
        viewModelScope.launch {
            val result = repository.saveClass(
                ScheduleClass(
                    id = classId.orEmpty(),
                    subjectId = subjectId,
                    days = state.days,
                    startMinutes = state.startMinutes,
                    endMinutes = state.endMinutes,
                    room = state.room,
                    areaId = state.areaId,
                ),
            )
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(isSaving = false, saved = true)
                } else {
                    it.copy(isSaving = false, message = ClassEditMessage.SAVE_FAILED)
                }
            }
        }
    }

    // ---------- Inline "new subject" dialog ----------

    fun openSubjectDialog() {
        _uiState.update { it.copy(subjectDialogOpen = true) }
    }

    fun closeSubjectDialog() {
        _uiState.update { state ->
            if (state.isSavingSubject) state else state.copy(subjectDialogOpen = false)
        }
    }

    /** Creates the subject and selects it in the form. */
    fun createSubject(name: String, teacher: String, colorIndex: Int) {
        if (_uiState.value.isSavingSubject || name.isBlank()) return

        _uiState.update { it.copy(isSavingSubject = true) }
        viewModelScope.launch {
            val result = repository.saveSubject(
                Subject(name = name, teacher = teacher, colorIndex = colorIndex),
            )
            _uiState.update { state ->
                result.fold(
                    onSuccess = { newId ->
                        state.copy(
                            isSavingSubject = false,
                            subjectDialogOpen = false,
                            subjectId = newId,
                        )
                    },
                    onFailure = {
                        state.copy(
                            isSavingSubject = false,
                            message = ClassEditMessage.SUBJECT_SAVE_FAILED,
                        )
                    },
                )
            }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }
}
