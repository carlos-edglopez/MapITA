package com.roblex.mapita.ui.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roblex.mapita.data.repository.AuthRepository
import com.roblex.mapita.util.AuthMessage
import com.roblex.mapita.util.InstitutionalEmail
import com.roblex.mapita.util.PasswordRules
import com.roblex.mapita.util.toAuthMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val message: AuthMessage? = null,
    /** True once the account exists; the screen then navigates to Verify email. */
    val registered: Boolean = false,
) {
    // Field highlighting is derived from the current message.
    val emailError: Boolean
        get() = message == AuthMessage.NOT_INSTITUTIONAL_EMAIL || message == AuthMessage.EMAIL_IN_USE
    val passwordError: Boolean
        get() = message == AuthMessage.WEAK_PASSWORD
    val confirmPasswordError: Boolean
        get() = message == AuthMessage.PASSWORDS_DO_NOT_MATCH
}

class RegisterViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        // Same limit as the Firestore rules for users/{uid}.name.
        _uiState.update { it.copy(name = value.take(MAX_NAME_LENGTH), message = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, message = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, message = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, message = null) }
    }

    fun register() {
        val state = _uiState.value
        if (state.isLoading) return

        val validationError = when {
            state.name.isBlank() || state.email.isBlank() ||
                state.password.isEmpty() || state.confirmPassword.isEmpty() -> AuthMessage.EMPTY_FIELDS
            !InstitutionalEmail.isValid(state.email) -> AuthMessage.NOT_INSTITUTIONAL_EMAIL
            !PasswordRules.isLongEnough(state.password) -> AuthMessage.WEAK_PASSWORD
            state.password != state.confirmPassword -> AuthMessage.PASSWORDS_DO_NOT_MATCH
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(message = validationError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, message = null) }
        viewModelScope.launch {
            authRepository.register(state.name, state.email, state.password)
                .onSuccess { _uiState.update { it.copy(isLoading = false, registered = true) } }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, message = error.toAuthMessage()) }
                }
        }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(registered = false) }
    }

    private companion object {
        const val MAX_NAME_LENGTH = 100
    }
}
