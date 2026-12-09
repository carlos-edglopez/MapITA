package com.roblex.mapita.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roblex.mapita.data.model.Subject
import com.roblex.mapita.data.repository.ScheduleRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One-time messages shown in a snackbar. The screen turns them into text. */
enum class ScheduleMessage { SUBJECT_SAVED, SUBJECT_DELETED, SAVE_FAILED, DELETE_FAILED }

/** Subject dialog state. [subject] is null when creating a new subject. */
data class SubjectDialogState(
    val subject: Subject? = null,
    val isSaving: Boolean = false,
)

data class ScheduleUiState(
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val subjects: List<Subject> = emptyList(),
    /** Classes joined with their subjects, for the weekly view. */
    val items: List<ScheduleItem> = emptyList(),
    /** Null while the subject dialog is closed. */
    val subjectDialog: SubjectDialogState? = null,
    /** Subject waiting for the delete confirmation. Null while the dialog is closed. */
    val subjectToDelete: Subject? = null,
    val isDeleting: Boolean = false,
    val message: ScheduleMessage? = null,
)

/**
 * Schedule screen: weekly view (classes) and subject CRUD.
 * Subjects and classes are observed in real time, so changes made in the class
 * create/edit and detail screens show up here without reloading.
 */
class ScheduleViewModel(
    private val repository: ScheduleRepository = ScheduleRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        observeSchedule()
    }

    /** Starts the real-time listeners. Also used by the "Retry" button after an error. */
    fun observeSchedule() {
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true, loadError = false) }
        observeJob = viewModelScope.launch {
            combine(repository.observeSubjects(), repository.observeClasses()) { subjects, classes ->
                subjects to buildScheduleItems(subjects, classes)
            }
                .catch { _uiState.update { state -> state.copy(isLoading = false, loadError = true) } }
                .collect { (subjects, items) ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            loadError = false,
                            subjects = subjects,
                            items = items,
                        )
                    }
                }
        }
    }

    // ---------- Subject dialog (create / edit) ----------

    fun openNewSubject() {
        _uiState.update { it.copy(subjectDialog = SubjectDialogState()) }
    }

    fun openEditSubject(subject: Subject) {
        _uiState.update { it.copy(subjectDialog = SubjectDialogState(subject = subject)) }
    }

    fun closeSubjectDialog() {
        _uiState.update { state ->
            if (state.subjectDialog?.isSaving == true) state else state.copy(subjectDialog = null)
        }
    }

    fun saveSubject(name: String, teacher: String, colorIndex: Int) {
        val dialog = _uiState.value.subjectDialog ?: return
        if (dialog.isSaving || name.isBlank()) return

        _uiState.update { it.copy(subjectDialog = dialog.copy(isSaving = true)) }
        viewModelScope.launch {
            val subject = Subject(
                id = dialog.subject?.id.orEmpty(),
                name = name,
                teacher = teacher,
                colorIndex = colorIndex,
            )
            val result = repository.saveSubject(subject)
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(subjectDialog = null, message = ScheduleMessage.SUBJECT_SAVED)
                } else {
                    state.copy(
                        subjectDialog = state.subjectDialog?.copy(isSaving = false),
                        message = ScheduleMessage.SAVE_FAILED,
                    )
                }
            }
        }
    }

    // ---------- Delete subject ----------

    fun askDeleteSubject(subject: Subject) {
        _uiState.update { it.copy(subjectToDelete = subject) }
    }

    fun cancelDeleteSubject() {
        _uiState.update { state ->
            if (state.isDeleting) state else state.copy(subjectToDelete = null)
        }
    }

    /** Deletes the subject and all its classes. */
    fun confirmDeleteSubject() {
        val state = _uiState.value
        val subject = state.subjectToDelete ?: return
        if (state.isDeleting) return

        _uiState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            val result = repository.deleteSubject(subject.id)
            _uiState.update {
                it.copy(
                    isDeleting = false,
                    subjectToDelete = null,
                    message = if (result.isSuccess) {
                        ScheduleMessage.SUBJECT_DELETED
                    } else {
                        ScheduleMessage.DELETE_FAILED
                    },
                )
            }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }
}
