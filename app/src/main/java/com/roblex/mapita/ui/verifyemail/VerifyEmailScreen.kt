package com.roblex.mapita.ui.verifyemail

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.ui.components.AuthLayout
import com.roblex.mapita.ui.components.AuthMessageText
import com.roblex.mapita.ui.components.LoadingButton

/**
 * Waits for the user to open the verification link.
 * It checks automatically every time the user comes back to the app (ON_RESUME).
 */
@Composable
fun VerifyEmailScreen(
    onVerified: () -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VerifyEmailViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnVerified by rememberUpdatedState(onVerified)
    val currentOnSignedOut by rememberUpdatedState(onSignedOut)

    // The user usually leaves to open the email app; check again when they return.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.checkVerified(silent = true)
    }

    LaunchedEffect(uiState.navigation) {
        when (uiState.navigation) {
            VerifyEmailNavigation.VERIFIED -> currentOnVerified()
            VerifyEmailNavigation.SIGNED_OUT -> currentOnSignedOut()
            null -> return@LaunchedEffect
        }
        viewModel.onNavigationHandled()
    }

    AuthLayout(
        title = stringResource(R.string.verify_email),
        subtitle = stringResource(R.string.verify_email_help),
        modifier = modifier,
    ) {
        Text(
            text = uiState.email,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.check_spam),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        AuthMessageText(message = uiState.message, modifier = Modifier.fillMaxWidth())

        LoadingButton(
            text = stringResource(R.string.email_verified),
            onClick = { viewModel.checkVerified() },
            loading = uiState.isChecking,
            enabled = !uiState.isResending,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = viewModel::resendEmail,
            enabled = !uiState.isBusy && uiState.resendCooldownSeconds == 0,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (uiState.isResending) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else if (uiState.resendCooldownSeconds > 0) {
                Text(stringResource(R.string.resend_email_timer, uiState.resendCooldownSeconds))
            } else {
                Text(stringResource(R.string.resend_email))
            }
        }
        TextButton(
            onClick = viewModel::signOut,
            enabled = !uiState.isBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.use_another_account))
        }
    }
}
