package com.roblex.mapita.ui.resetpassword

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.roblex.mapita.data.repository.AuthRepository
import com.roblex.mapita.util.AuthMessage
import com.roblex.mapita.util.InstitutionalEmail
import com.roblex.mapita.util.toAuthMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ResetPasswordUiState(
    val email: String = "",
    val isSending: Boolean = false,
    val message: AuthMessage? = null,
    /** Seconds until the link can be sent again (avoids Firebase's too-many-requests error). */
    val cooldownSeconds: Int = 0,
) {
    val emailError: Boolean
        get() = message == AuthMessage.NOT_INSTITUTIONAL_EMAIL
    val emailSent: Boolean
        get() = message == AuthMessage.RESET_EMAIL_SENT
}

class ResetPasswordViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ResetPasswordUiState())
    val uiState: StateFlow<ResetPasswordUiState> = _uiState.asStateFlow()

    private var cooldownJob: Job? = null

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, message = null) }
    }

    fun sendResetEmail() {
        val state = _uiState.value
        if (state.isSending || state.cooldownSeconds > 0) return

        val validationError = when {
            state.email.isBlank() -> AuthMessage.EMPTY_FIELDS
            // Only the allowed domains can have an account, so other emails are rejected right away.
            !InstitutionalEmail.isValid(state.email) -> AuthMessage.NOT_INSTITUTIONAL_EMAIL
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(message = validationError) }
            return
        }

        _uiState.update { it.copy(isSending = true, message = null) }
        viewModelScope.launch {
            val error = authRepository.sendPasswordReset(state.email).exceptionOrNull()
            // Without email enumeration protection, Firebase reports unknown emails. Show the same
            // message as a success so the app never reveals whether an account exists.
            if (error == null || error is FirebaseAuthInvalidUserException) {
                _uiState.update { it.copy(isSending = false, message = AuthMessage.RESET_EMAIL_SENT) }
                startCooldown()
            } else {
                _uiState.update { it.copy(isSending = false, message = error.toAuthMessage()) }
            }
        }
    }

    private fun startCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (seconds in COOLDOWN_SECONDS downTo 1) {
                _uiState.update { it.copy(cooldownSeconds = seconds) }
                delay(1_000)
            }
            _uiState.update { it.copy(cooldownSeconds = 0) }
        }
    }

    private companion object {
        const val COOLDOWN_SECONDS = 60
    }
}
