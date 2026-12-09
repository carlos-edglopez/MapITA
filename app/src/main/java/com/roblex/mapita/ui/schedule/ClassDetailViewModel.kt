package com.roblex.mapita.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roblex.mapita.data.model.AreaOption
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
enum class ClassDetailMessage { DELETE_FAILED }

data class ClassDetailUiState(
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    /** The class with its subject. Null when it no longer exists (e.g. deleted on another device). */
    val item: ScheduleItem? = null,
    /** Area linked to the class. Null when it has none or it could not be read. */
    val area: AreaOption? = null,
    val showDeleteConfirm: Boolean = false,
    val isDeleting: Boolean = false,
    /** True once the class was deleted. The screen then goes back. */
    val deleted: Boolean = false,
    val message: ClassDetailMessage? = null,
)

/**
 * Class detail. Observes the class in real time, so changes saved in the edit screen
 * show up here when the user comes back.
 */
class ClassDetailViewModel(
    private val classId: String,
    private val repository: ScheduleRepository = ScheduleRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClassDetailUiState())
    val uiState: StateFlow<ClassDetailUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    /** Area id already read, so the area is not read again on every update of the class. */
    private var loadedAreaId: String? = null

    init {
        observeClass()
    }

    /** Starts the real-time listeners. Also used by the "Retry" button after an error. */
    fun observeClass() {
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true, loadError = false) }
        observeJob = viewModelScope.launch {
            combine(repository.observeSubjects(), repository.observeClasses()) { subjects, classes ->
                buildScheduleItems(subjects, classes).firstOrNull { it.scheduleClass.id == classId }
            }
                .catch { _uiState.update { state -> state.copy(isLoading = false, loadError = true) } }
                .collect { item ->
                    // While deleting, the listener already reports the class as missing.
                    // Keep showing it until the screen goes back.
                    val current = _uiState.value
                    if (current.isDeleting || current.deleted) return@collect

                    _uiState.update { it.copy(isLoading = false, loadError = false, item = item) }
                    loadArea(item?.scheduleClass?.areaId)
                }
        }
    }

    private suspend fun loadArea(areaId: String?) {
        if (areaId == loadedAreaId) return
        loadedAreaId = areaId
        val area = areaId?.let { repository.getArea(it).getOrNull() }
        _uiState.update { it.copy(area = area) }
    }

    // ---------- Delete ----------

    fun askDelete() {
        _uiState.update { it.copy(showDeleteConfirm = true) }
    }

    fun cancelDelete() {
        _uiState.update { state ->
            if (state.isDeleting) state else state.copy(showDeleteConfirm = false)
        }
    }

    fun confirmDelete() {
        if (_uiState.value.isDeleting) return

        _uiState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            val result = repository.deleteClass(classId)
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(isDeleting = false, showDeleteConfirm = false, deleted = true)
                } else {
                    it.copy(
                        isDeleting = false,
                        showDeleteConfirm = false,
                        message = ClassDetailMessage.DELETE_FAILED,
                    )
                }
            }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }
}
