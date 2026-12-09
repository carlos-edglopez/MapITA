package com.roblex.mapita.ui.area

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roblex.mapita.data.model.Area
import com.roblex.mapita.data.model.Review
import com.roblex.mapita.data.repository.AreaRepository
import com.roblex.mapita.data.repository.AuthRepository
import com.roblex.mapita.data.repository.ReviewRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AreaDetailUiState(
    val area: Area? = null,
    val isLoading: Boolean = false,
    val reviews: List<Review> = emptyList(),
    val errorMessage: String? = null,
    val currentUid: String? = null,
    /** Only members (verified institutional email) can write. Visitors only read. */
    val canWrite: Boolean = false,
    val draftRating: Int = 0,
    val draftText: String = "",
    /** Id of the review being edited, or null when the form creates a new one. */
    val editingReviewId: String? = null,
    val isSaving: Boolean = false,
    val actionError: String? = null,
    /** Review waiting for the delete confirmation. */
    val pendingDeleteId: String? = null,
) {
    val isEditing: Boolean
        get() = editingReviewId != null

    val canSubmit: Boolean
        get() = canWrite && !isSaving && draftRating in 1..Review.MAX_RATING && draftText.isNotBlank()

    val averageRating: Double?
        get() = reviews.map { it.rating }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()
}

/**
 * Area information and its reviews (CRUD). Used by the map panel and by AreaScreen.
 * It listens to one area at a time: [load] switches the area and stops the previous listener.
 */
class AreaDetailViewModel(
    private val areaRepository: AreaRepository = AreaRepository(),
    private val reviewRepository: ReviewRepository = ReviewRepository(),
    private val authRepository: AuthRepository = AuthRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AreaDetailUiState())
    val uiState: StateFlow<AreaDetailUiState> = _uiState.asStateFlow()

    private var reviewsJob: Job? = null

    /** Shows [areaId]. Does nothing if that area is already loaded and listening. */
    fun load(areaId: String) {
        if (_uiState.value.area?.id == areaId && reviewsJob?.isActive == true) return
        start(areaId)
    }

    fun retry() {
        _uiState.value.area?.let { start(it.id) }
    }

    private fun start(areaId: String) {
        reviewsJob?.cancel()
        val user = authRepository.currentUser
        val area = areaRepository.getArea(areaId)
        _uiState.value = AreaDetailUiState(
            area = area,
            isLoading = area != null,
            errorMessage = if (area == null) "TR_No se encontró esta área." else null,
            currentUid = user?.uid,
            canWrite = user != null && !user.isAnonymous && user.isEmailVerified,
        )
        if (area == null) return

        reviewsJob = viewModelScope.launch {
            reviewRepository.observeReviews(area.id).collect { result ->
                _uiState.update { state ->
                    result.fold(
                        onSuccess = { reviews ->
                            state.copy(isLoading = false, reviews = reviews, errorMessage = null)
                        },
                        onFailure = {
                            state.copy(
                                isLoading = false,
                                errorMessage = "TR_No se pudieron cargar las reseñas. Revisa tu conexión o inicia sesión de nuevo.",
                            )
                        },
                    )
                }
            }
        }
    }

    fun onRatingChange(rating: Int) {
        _uiState.update { it.copy(draftRating = rating.coerceIn(0, Review.MAX_RATING), actionError = null) }
    }

    fun onTextChange(text: String) {
        _uiState.update { it.copy(draftText = text.take(Review.MAX_TEXT_LENGTH), actionError = null) }
    }

    fun startEdit(review: Review) {
        if (review.authorUid != _uiState.value.currentUid) return
        _uiState.update {
            it.copy(
                editingReviewId = review.id,
                draftRating = review.rating,
                draftText = review.text,
                actionError = null,
            )
        }
    }

    fun cancelEdit() {
        _uiState.update { it.copy(editingReviewId = null, draftRating = 0, draftText = "", actionError = null) }
    }

    /** Creates a review, or saves the changes of the one being edited. */
    fun submit() {
        val state = _uiState.value
        val area = state.area ?: return
        if (!state.canSubmit) return
        val user = authRepository.currentUser
        if (user == null || user.isAnonymous) {
            _uiState.update {
                it.copy(actionError = "TR_Inicia sesión con tu correo institucional para escribir reseñas.")
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, actionError = null) }
        viewModelScope.launch {
            val editingId = state.editingReviewId
            val result = if (editingId != null) {
                reviewRepository.updateReview(area.id, editingId, state.draftRating, state.draftText)
            } else {
                reviewRepository.addReview(area.id, user, state.draftRating, state.draftText)
            }
            _uiState.update { current ->
                // The user may have opened another area while saving.
                if (current.area?.id != area.id) return@update current
                result.fold(
                    onSuccess = {
                        current.copy(isSaving = false, editingReviewId = null, draftRating = 0, draftText = "")
                    },
                    onFailure = {
                        current.copy(
                            isSaving = false,
                            actionError = "TR_No se pudo guardar la reseña. Inténtalo de nuevo.",
                        )
                    },
                )
            }
        }
    }

    fun requestDelete(review: Review) {
        if (review.authorUid != _uiState.value.currentUid) return
        _uiState.update { it.copy(pendingDeleteId = review.id) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(pendingDeleteId = null) }
    }

    fun confirmDelete() {
        val state = _uiState.value
        val area = state.area ?: return
        val reviewId = state.pendingDeleteId ?: return

        _uiState.update { it.copy(pendingDeleteId = null, isSaving = true, actionError = null) }
        viewModelScope.launch {
            val result = reviewRepository.deleteReview(area.id, reviewId)
            _uiState.update { current ->
                if (current.area?.id != area.id) return@update current
                result.fold(
                    onSuccess = {
                        if (current.editingReviewId == reviewId) {
                            current.copy(isSaving = false, editingReviewId = null, draftRating = 0, draftText = "")
                        } else {
                            current.copy(isSaving = false)
                        }
                    },
                    onFailure = {
                        current.copy(
                            isSaving = false,
                            actionError = "TR_No se pudo eliminar la reseña. Inténtalo de nuevo.",
                        )
                    },
                )
            }
        }
    }
}
