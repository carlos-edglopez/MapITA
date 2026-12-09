package com.roblex.mapita.ui.verifyemail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.roblex.mapita.data.repository.AuthRepository
import com.roblex.mapita.util.AuthMessage
import com.roblex.mapita.util.toAuthMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VerifyEmailNavigation { VERIFIED, SIGNED_OUT }

data class VerifyEmailUiState(
    val email: String = "",
    val isChecking: Boolean = false,
    val isResending: Boolean = false,
    /** Seconds until the email can be resent again (avoids Firebase's too-many-requests error). */
    val resendCooldownSeconds: Int = 0,
    val message: AuthMessage? = null,
    val navigation: VerifyEmailNavigation? = null,
) {
    val isBusy: Boolean get() = isChecking || isResending
}

class VerifyEmailViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        VerifyEmailUiState(email = authRepository.currentUser?.email.orEmpty()),
    )
    val uiState: StateFlow<VerifyEmailUiState> = _uiState.asStateFlow()

    private var checkInProgress = false
    private var cooldownJob: Job? = null

    init {
        // Nothing to verify without a signed-in user.
        if (authRepository.currentUser == null) {
            _uiState.update { it.copy(navigation = VerifyEmailNavigation.SIGNED_OUT) }
        }
    }

    /**
     * Reloads the user and continues if the email is verified.
     * [silent] is the automatic check when the user comes back to the app: no spinner and
     * no "not verified yet" message, so it does not bother them.
     */
    fun checkVerified(silent: Boolean = false) {
        if (checkInProgress || _uiState.value.navigation != null) return
        checkInProgress = true
        if (!silent) _uiState.update { it.copy(isChecking = true, message = null) }

        viewModelScope.launch {
            val result = authRepository.reloadAndCheckVerified()
            val error = result.exceptionOrNull()
            when {
                result.getOrNull() == true ->
                    _uiState.update { it.copy(isChecking = false, navigation = VerifyEmailNavigation.VERIFIED) }

                // The account was deleted or disabled in the console.
                error is FirebaseAuthInvalidUserException -> {
                    authRepository.signOut()
                    _uiState.update { it.copy(isChecking = false, navigation = VerifyEmailNavigation.SIGNED_OUT) }
                }

                silent -> Unit

                error != null ->
                    _uiState.update { it.copy(isChecking = false, message = error.toAuthMessage()) }

                else ->
                    _uiState.update { it.copy(isChecking = false, message = AuthMessage.EMAIL_NOT_VERIFIED_YET) }
            }
            checkInProgress = false
        }
    }

    fun resendEmail() {
        val state = _uiState.value
        if (state.isBusy || state.resendCooldownSeconds > 0) return

        _uiState.update { it.copy(isResending = true, message = null) }
        viewModelScope.launch {
            authRepository.sendEmailVerification()
                .onSuccess {
                    _uiState.update { it.copy(isResending = false, message = AuthMessage.VERIFICATION_EMAIL_SENT) }
                    startCooldown()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isResending = false, message = error.toAuthMessage()) }
                }
        }
    }

    /** "Use another account": signs out and goes back to Login. */
    fun signOut() {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            authRepository.signOut()
            _uiState.update { it.copy(navigation = VerifyEmailNavigation.SIGNED_OUT) }
        }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(navigation = null) }
    }

    private fun startCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (seconds in RESEND_COOLDOWN_SECONDS downTo 1) {
                _uiState.update { it.copy(resendCooldownSeconds = seconds) }
                delay(1_000)
            }
            _uiState.update { it.copy(resendCooldownSeconds = 0) }
        }
    }

    private companion object {
        const val RESEND_COOLDOWN_SECONDS = 60
    }
}
