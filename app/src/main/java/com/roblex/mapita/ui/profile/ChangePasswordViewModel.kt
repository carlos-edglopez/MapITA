package com.roblex.mapita.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roblex.mapita.data.repository.AuthRepository
import com.roblex.mapita.util.AuthMessage
import com.roblex.mapita.util.PasswordRules
import com.roblex.mapita.util.toAuthMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    /**
     * The current password is wrong. Kept apart from [message] because the shared
     * WRONG_CREDENTIALS text mentions the email, which this form does not ask for.
     */
    val isCurrentPasswordWrong: Boolean = false,
    /** Validation or Firebase error to show below the form. */
    val message: AuthMessage? = null,
    /** True once the password changed. The screen shows a confirmation and goes back. */
    val isSuccess: Boolean = false,
)

/**
 * Change password form for members. Validates with [PasswordRules] and the shared [AuthMessage]s,
 * then calls [AuthRepository.changePassword], which re-authenticates with the current password.
 * Passwords live only in memory (not in SavedState), so they are not written to disk.
 */
class ChangePasswordViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChangePasswordUiState())
    val uiState: StateFlow<ChangePasswordUiState> = _uiState.asStateFlow()

    // Typing clears the previous error so it does not stay on screen after the user fixes it.

    fun onCurrentPasswordChange(value: String) = _uiState.update {
        it.copy(currentPassword = value, isCurrentPasswordWrong = false, message = null)
    }

    fun onNewPasswordChange(value: String) = _uiState.update {
        it.copy(newPassword = value, message = null)
    }

    fun onConfirmPasswordChange(value: String) = _uiState.update {
        it.copy(confirmPassword = value, message = null)
    }

    fun changePassword() {
        val state = _uiState.value
        if (state.isLoading || state.isSuccess) return

        val validationError = validate(state)
        if (validationError != null) {
            _uiState.update { it.copy(message = validationError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, isCurrentPasswordWrong = false, message = null) }
        viewModelScope.launch {
            authRepository.changePassword(state.currentPassword, state.newPassword)
                .onSuccess {
                    _uiState.value = ChangePasswordUiState(isSuccess = true)
                }
                .onFailure { error ->
                    val message = error.toAuthMessage()
                    _uiState.update {
                        if (message == AuthMessage.WRONG_CREDENTIALS) {
                            it.copy(isLoading = false, isCurrentPasswordWrong = true)
                        } else {
                            it.copy(isLoading = false, message = message)
                        }
                    }
                }
        }
    }

    private fun validate(state: ChangePasswordUiState): AuthMessage? = when {
        state.currentPassword.isEmpty() || state.newPassword.isEmpty() || state.confirmPassword.isEmpty() ->
            AuthMessage.EMPTY_FIELDS

        !PasswordRules.isLongEnough(state.newPassword) -> AuthMessage.WEAK_PASSWORD
        state.newPassword != state.confirmPassword -> AuthMessage.PASSWORDS_DO_NOT_MATCH
        else -> null
    }
}
