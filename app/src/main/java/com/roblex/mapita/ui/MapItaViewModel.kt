package com.roblex.mapita.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roblex.mapita.data.model.QrPass
import com.roblex.mapita.data.model.UserRole
import com.roblex.mapita.data.repository.AuthRepository
import com.roblex.mapita.data.repository.PassRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

/** App-wide session state, used by MapItaApp (bottom bar and forced navigation to Login). */
data class SessionUiState(
    val isLoading: Boolean = true,
    /** Null while there is no usable session: signed out, email not verified yet, or still joining a pass. */
    val role: UserRole? = null,
    /** Visitors only: pass name and end time (Profile can show the remaining time). */
    val passName: String? = null,
    val passExpiresAtMillis: Long? = null,
)

/** One-time events that end the session while the user is inside the app. */
enum class SessionEvent { SIGNED_OUT, PASS_EXPIRED }

/** Internal session states, derived from Firebase Auth and, for visitors, from their pass. */
private sealed interface Session {
    data object SignedOut : Session

    /** Signed in but not usable yet: email not verified, or anonymous user still joining a pass. */
    data object Pending : Session

    data object Member : Session

    data class Visitor(val pass: QrPass) : Session

    /** The visitor's pass expired, was deactivated or no longer exists. */
    data object PassEnded : Session
}

/**
 * Observes the session for the whole app:
 * - Role: email/password with a verified email = MEMBER, anonymous linked to a pass = VISITOR.
 * - Visitors: watches the pass in real time and with a timer until `expiresAt`. When it ends,
 *   it deletes `visitors/{uid}` and the anonymous account, signs out and emits [SessionEvent.PASS_EXPIRED].
 * - Emits [SessionEvent.SIGNED_OUT] when an active session ends (for example, from Profile).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MapItaViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val passRepository: PassRepository = PassRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    private val _events = Channel<SessionEvent>(Channel.BUFFERED)
    val events: Flow<SessionEvent> = _events.receiveAsFlow()

    /**
     * True once the user had a usable session (member or visitor). It tells a real sign-out
     * apart from a sign-in that never completed (for example, a rejected QR pass).
     */
    private var hadSession = false

    init {
        viewModelScope.launch {
            sessionFlow().collect { session -> onSession(session) }
        }
    }

    private fun sessionFlow(): Flow<Session> =
        authRepository.observeAuthUser().flatMapLatest { user ->
            when {
                user == null -> flowOf(Session.SignedOut)
                user.isAnonymous -> visitorSession(user.uid)
                user.isEmailVerified -> flowOf(Session.Member)
                else -> flowOf(Session.Pending)
            }
        }

    /** Follows `visitors/{uid}` and then its pass, ending the session when the pass is no longer valid. */
    /** Follows `visitors/{uid}` and then its pass, ending the session when the pass is no longer valid. */
    private fun visitorSession(uid: String): Flow<Session> =
        passRepository.observeVisitor(uid).flatMapLatest { visitor ->
            if (visitor == null) {
                // Not linked yet (Login is creating visitors/{uid}) or the visitor already left.
                flowOf<Session>(Session.Pending)
            } else {
                passRepository.observePass(visitor.passId).transformLatest<QrPass?, Session> { pass ->
                    if (pass == null || !pass.isValid()) {
                        emit(Session.PassEnded)
                    } else {
                        emit(Session.Visitor(pass))
                        // Restarted on every pass update, so a new expiresAt resets the timer.
                        delay(pass.remainingMillis())
                        emit(Session.PassEnded)
                    }
                }
            }
        }

    private suspend fun onSession(session: Session) {
        when (session) {
            Session.Member -> {
                hadSession = true
                _uiState.value = SessionUiState(isLoading = false, role = UserRole.MEMBER)
            }

            is Session.Visitor -> {
                hadSession = true
                _uiState.value = SessionUiState(
                    isLoading = false,
                    role = UserRole.VISITOR,
                    passName = session.pass.name,
                    passExpiresAtMillis = session.pass.expiresAtMillis,
                )
            }

            Session.Pending -> _uiState.value = SessionUiState(isLoading = false)

            Session.SignedOut -> {
                _uiState.value = SessionUiState(isLoading = false)
                if (hadSession) {
                    hadSession = false
                    _events.send(SessionEvent.SIGNED_OUT)
                }
            }

            Session.PassEnded -> {
                _uiState.value = SessionUiState(isLoading = false)
                // Ignore late listener updates that arrive after the visitor already left.
                if (authRepository.currentUser?.isAnonymous == true) {
                    hadSession = false
                    authRepository.signOut()
                    _events.send(SessionEvent.PASS_EXPIRED)
                }
            }
        }
    }
}
