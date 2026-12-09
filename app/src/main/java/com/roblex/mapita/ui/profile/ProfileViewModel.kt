package com.roblex.mapita.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roblex.mapita.data.model.QrPass
import com.roblex.mapita.data.model.UserRole
import com.roblex.mapita.data.repository.AuthRepository
import com.roblex.mapita.data.repository.PassRepository
import com.roblex.mapita.util.AuthMessage
import com.roblex.mapita.util.toAuthMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    /** Only visitors load data (their pass); members are read from Auth right away. */
    val isLoading: Boolean = true,
    val role: UserRole? = null,
    // Member (empty name: the UI shows only the email)
    val name: String = "",
    val email: String = "",
    // Visitor
    val passName: String = "",
    val remainingMillis: Long = 0L,
    /** The visitor's pass could not be loaded. The screen offers a retry. */
    val error: AuthMessage? = null,
    val isSigningOut: Boolean = false,
    /** True once the session ended. The screen then calls onSignedOut. */
    val isSignedOut: Boolean = false,
)

/**
 * Profile data for both roles:
 * - MEMBER: name and email from Firebase Auth (the display name saved at registration).
 * - VISITOR: pass name and a countdown to its end. The session (MapItaViewModel) is still the one
 *   that sends the visitor back to Login when the pass ends; this countdown is only informative.
 */
class ProfileViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val passRepository: PassRepository = PassRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var countdownJob: Job? = null

    init {
        load()
    }

    /** Loads the profile. Also used by the retry button when the visitor's pass fails to load. */
    fun load() {
        val user = authRepository.currentUser
        when {
            // The session already ended: MapItaApp is navigating to Login.
            user == null -> _uiState.value = ProfileUiState(isLoading = false, isSignedOut = true)

            user.isAnonymous -> loadVisitor(user.uid)

            else -> _uiState.value = ProfileUiState(
                isLoading = false,
                role = UserRole.MEMBER,
                name = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
            )
        }
    }

    fun signOut() {
        if (_uiState.value.isSigningOut) return
        _uiState.update { it.copy(isSigningOut = true) }
        viewModelScope.launch {
            // Best effort inside the repository: it always signs out, even without connection.
            authRepository.signOut()
            countdownJob?.cancel()
            _uiState.update { it.copy(isSigningOut = false, isSignedOut = true) }
        }
    }

    private fun loadVisitor(uid: String) {
        loadJob?.cancel()
        _uiState.value = ProfileUiState(isLoading = true, role = UserRole.VISITOR)
        loadJob = viewModelScope.launch {
            val visitor = passRepository.getVisitor(uid).getOrElse { error ->
                showError(error.toAuthMessage())
                return@launch
            }
            val pass = visitor?.let { link ->
                passRepository.getPass(link.passId).getOrElse { error ->
                    showError(error.toAuthMessage())
                    return@launch
                }
            }
            if (pass == null || !pass.isValid()) {
                // The session will end on its own in a moment; meanwhile, explain why.
                showError(AuthMessage.PASS_NOT_VALID)
                return@launch
            }
            _uiState.update { it.copy(isLoading = false, passName = pass.name) }
            startCountdown(pass)
        }
    }

    /** Updates the remaining time every second until the pass ends. */
    private fun startCountdown(pass: QrPass) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (true) {
                val remaining = pass.remainingMillis()
                _uiState.update { it.copy(remainingMillis = remaining) }
                if (remaining == 0L) break
                delay(COUNTDOWN_TICK_MILLIS)
            }
        }
    }

    private fun showError(message: AuthMessage) {
        _uiState.update { it.copy(isLoading = false, error = message) }
    }

    private companion object {
        const val COUNTDOWN_TICK_MILLIS = 1_000L
    }
}
