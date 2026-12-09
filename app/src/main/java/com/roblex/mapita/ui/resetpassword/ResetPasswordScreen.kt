package com.roblex.mapita.ui.resetpassword

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.ui.components.AuthLayout
import com.roblex.mapita.ui.components.AuthMessageText
import com.roblex.mapita.ui.components.EmailField
import com.roblex.mapita.ui.components.LoadingButton

/**
 * Sends a password reset link. The link opens a Firebase web page where the user sets the
 * new password; then they sign in again from Login.
 */
@Composable
fun ResetPasswordScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ResetPasswordViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    val submit = {
        focusManager.clearFocus()
        viewModel.sendResetEmail()
    }

    AuthLayout(
        title = stringResource(R.string.reset_password),
        subtitle = stringResource(R.string.reset_password_help),
        onBack = onBack,
        modifier = modifier,
    ) {
        EmailField(
            value = uiState.email,
            onValueChange = viewModel::onEmailChange,
            isError = uiState.emailError,
            enabled = !uiState.isSending,
            imeAction = ImeAction.Done,
            onDone = submit,
        )

        AuthMessageText(message = uiState.message, modifier = Modifier.fillMaxWidth())

        if (uiState.emailSent) {
            Text(
                text = stringResource(R.string.reset_check_spam),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        LoadingButton(
            text = when {
                uiState.cooldownSeconds > 0 -> stringResource(R.string.resend_link_timer, uiState.cooldownSeconds)
                uiState.emailSent -> stringResource(R.string.resend_link)
                else -> stringResource(R.string.send_link)
            },
            onClick = submit,
            loading = uiState.isSending,
            enabled = uiState.cooldownSeconds == 0,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = onBack,
            enabled = !uiState.isSending,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.back_to_sign_in))
        }
    }
}
