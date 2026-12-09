package com.roblex.mapita.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roblex.mapita.data.repository.AuthRepository
import com.roblex.mapita.data.repository.PassRepository
import com.roblex.mapita.util.AuthMessage
import com.roblex.mapita.util.InstitutionalEmail
import com.roblex.mapita.util.PassLink
import com.roblex.mapita.util.toAuthMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where Login must go after a successful sign-in. Consumed once by the screen. */
enum class LoginNavigation { SIGNED_IN, NEEDS_VERIFICATION }

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isSigningIn: Boolean = false,
    val isJoiningPass: Boolean = false,
    val emailError: Boolean = false,
    val message: AuthMessage? = null,
    val navigation: LoginNavigation? = null,
) {
    val isBusy: Boolean get() = isSigningIn || isJoiningPass
}

class LoginViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val passRepository: PassRepository = PassRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = false, message = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, message = null) }
    }

    /** Institutional email sign-in. Unverified accounts go to Verify email. */
    fun signIn() {
        val state = _uiState.value
        if (state.isBusy) return

        val validationError = when {
            state.email.isBlank() || state.password.isEmpty() -> AuthMessage.EMPTY_FIELDS
            !InstitutionalEmail.isValid(state.email) -> AuthMessage.NOT_INSTITUTIONAL_EMAIL
            else -> null
        }
        if (validationError != null) {
            _uiState.update {
                it.copy(
                    message = validationError,
                    emailError = validationError == AuthMessage.NOT_INSTITUTIONAL_EMAIL,
                )
            }
            return
        }

        _uiState.update { it.copy(isSigningIn = true, message = null) }
        viewModelScope.launch {
            authRepository.signIn(state.email, state.password)
                .onSuccess { user ->
                    _uiState.update {
                        it.copy(
                            isSigningIn = false,
                            navigation = if (user.isEmailVerified) {
                                LoginNavigation.SIGNED_IN
                            } else {
                                LoginNavigation.NEEDS_VERIFICATION
                            },
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isSigningIn = false, message = error.toAuthMessage()) }
                }
        }
    }

    /** Called with the raw content of the scanned QR. */
    fun onQrScanned(rawValue: String?) {
        if (_uiState.value.isBusy) return

        val passId = PassLink.parsePassId(rawValue)
        if (passId == null) {
            _uiState.update { it.copy(message = AuthMessage.INVALID_QR) }
            return
        }

        _uiState.update { it.copy(isJoiningPass = true, message = null) }
        viewModelScope.launch {
            val error = joinPass(passId)
            _uiState.update {
                it.copy(
                    isJoiningPass = false,
                    message = error,
                    navigation = if (error == null) LoginNavigation.SIGNED_IN else null,
                )
            }
        }
    }

    /** The Google code scanner could not open (Play services missing or module not downloaded yet). */
    fun onScannerUnavailable() {
        _uiState.update { it.copy(message = AuthMessage.SCANNER_UNAVAILABLE) }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(navigation = null) }
    }

    /**
     * Anonymous sign-in → validate the pass → create `visitors/{uid}`.
     * Returns null on success, or the message to show. On failure it deletes the anonymous account.
     */
    private suspend fun joinPass(passId: String): AuthMessage? {
        // Start clean: signInAnonymously would reuse a leftover anonymous user from an interrupted attempt.
        if (authRepository.currentUser != null) authRepository.signOut()

        val uid = authRepository.signInAnonymously().getOrElse { return it.toAuthMessage() }

        val pass = passRepository.getPass(passId).getOrElse { error ->
            authRepository.signOut()
            return error.toAuthMessage()
        }
        if (pass == null || !pass.isValid()) {
            authRepository.signOut()
            return AuthMessage.PASS_NOT_VALID
        }

        passRepository.joinPass(uid, passId).exceptionOrNull()?.let { error ->
            authRepository.signOut()
            // The rules reject the write when the pass is no longer valid by server time.
            val message = error.toAuthMessage()
            return if (message == AuthMessage.PERMISSION_DENIED) AuthMessage.PASS_NOT_VALID else message
        }
        return null
    }
}
