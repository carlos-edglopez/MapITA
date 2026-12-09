package com.roblex.mapita.ui.splash

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.roblex.mapita.data.repository.AuthRepository
import com.roblex.mapita.data.repository.OnboardingRepository
import com.roblex.mapita.data.repository.PassRepository
import com.roblex.mapita.util.InstitutionalEmail
import com.roblex.mapita.util.Routes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class SplashUiState(
    /** Route to open when the check finishes. Null while it is still loading. */
    val destination: String? = null,
)

/**
 * Validates the saved session against the server and decides the first screen.
 * If the network is slow or missing, it falls back to the session cached on the device;
 * MapItaViewModel keeps watching the session after that.
 */
class SplashViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository()
    private val passRepository = PassRepository()
    private val onboardingRepository = OnboardingRepository(application)

    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            val destination = withTimeoutOrNull(CHECK_TIMEOUT_MILLIS) { checkSession() }
                ?: cachedDestination()
            // Avoids a one-frame flash of the splash when the check is instant.
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            delay((MIN_DISPLAY_MILLIS - elapsed).coerceAtLeast(0L))
            _uiState.value = SplashUiState(destination = destination)
        }
    }

    private suspend fun checkSession(): String {
        val user = authRepository.currentUser ?: return signedOutDestination()
        return when {
            user.isAnonymous -> checkVisitor(user.uid)
            // Accounts created outside the app (e.g. in the console) with another domain are not allowed.
            !InstitutionalEmail.isValid(user.email.orEmpty()) -> {
                authRepository.signOut()
                Routes.LOGIN
            }
            else -> checkMember()
        }
    }

    private suspend fun checkMember(): String {
        val result = authRepository.reloadAndCheckVerified()
        // The account was deleted or disabled in the console.
        if (result.exceptionOrNull() is FirebaseAuthInvalidUserException) {
            authRepository.signOut()
            return Routes.LOGIN
        }
        // Other errors (usually no internet): trust the value cached on the device.
        val verified = result.getOrElse { authRepository.currentUser?.isEmailVerified == true }
        return if (verified) Routes.MAP else Routes.VERIFY_EMAIL
    }

    private suspend fun checkVisitor(uid: String): String {
        // On read errors (offline) go on to the map: MapItaViewModel ends the session if the pass is invalid.
        val visitor = passRepository.getVisitor(uid).getOrElse { return Routes.MAP }
        val pass = visitor?.let { passRepository.getPass(it.passId).getOrElse { return Routes.MAP } }
        if (pass != null && pass.isValid()) return Routes.MAP

        // Never joined a pass (sign-in interrupted) or the pass ended: clean up and go to Login.
        authRepository.signOut()
        return Routes.LOGIN
    }

    /** Destination using only the data cached on the device (no network). */
    private fun cachedDestination(): String {
        val user = authRepository.currentUser ?: return signedOutDestination()
        return if (user.isAnonymous || user.isEmailVerified) Routes.MAP else Routes.VERIFY_EMAIL
    }

    private fun signedOutDestination(): String =
        if (onboardingRepository.isCompleted) Routes.LOGIN else Routes.ONBOARDING

    private companion object {
        const val CHECK_TIMEOUT_MILLIS = 8_000L
        const val MIN_DISPLAY_MILLIS = 600L
    }
}
