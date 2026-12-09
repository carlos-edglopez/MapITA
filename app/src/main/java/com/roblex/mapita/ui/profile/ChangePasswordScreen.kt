package com.roblex.mapita.ui.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.ui.components.AuthLayout
import com.roblex.mapita.ui.components.AuthMessageText
import com.roblex.mapita.ui.components.LoadingButton
import com.roblex.mapita.ui.components.PasswordField
import com.roblex.mapita.util.AuthMessage
import com.roblex.mapita.util.PasswordRules

@Composable
fun ChangePasswordScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    changePasswordViewModel: ChangePasswordViewModel = viewModel(),
) {
    val uiState by changePasswordViewModel.uiState.collectAsStateWithLifecycle()

    ChangePasswordContent(
        uiState = uiState,
        onCurrentPasswordChange = changePasswordViewModel::onCurrentPasswordChange,
        onNewPasswordChange = changePasswordViewModel::onNewPasswordChange,
        onConfirmPasswordChange = changePasswordViewModel::onConfirmPasswordChange,
        onSubmit = changePasswordViewModel::changePassword,
        onBack = onBack,
        modifier = modifier,
    )

    if (uiState.isSuccess) {
        PasswordChangedDialog(onDone = onBack)
    }
}

/**
 * Stateless form. Uses the shared auth components (AuthLayout, PasswordField, LoadingButton,
 * AuthMessageText) so it looks like Login and Register, including landscape and keyboard handling.
 */
@Composable
private fun ChangePasswordContent(
    uiState: ChangePasswordUiState,
    onCurrentPasswordChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = !uiState.isLoading

    AuthLayout(
        title = stringResource(R.string.mapita_text_199),
        subtitle = stringResource(R.string.mapita_text_200, PasswordRules.MIN_LENGTH),
        onBack = onBack,
        modifier = modifier,
    ) {
        PasswordField(
            value = uiState.currentPassword,
            onValueChange = onCurrentPasswordChange,
            label = stringResource(R.string.mapita_text_201),
            isError = uiState.isCurrentPasswordWrong,
            enabled = enabled,
            imeAction = ImeAction.Next,
        )
        if (uiState.isCurrentPasswordWrong) {
            Text(
                text = stringResource(R.string.mapita_text_202),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        PasswordField(
            value = uiState.newPassword,
            onValueChange = onNewPasswordChange,
            label = stringResource(R.string.mapita_text_203),
            isError = uiState.message == AuthMessage.WEAK_PASSWORD,
            enabled = enabled,
            imeAction = ImeAction.Next,
        )
        PasswordField(
            value = uiState.confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = stringResource(R.string.mapita_text_204),
            isError = uiState.message == AuthMessage.PASSWORDS_DO_NOT_MATCH,
            enabled = enabled,
            imeAction = ImeAction.Done,
            onDone = onSubmit,
        )
        AuthMessageText(message = uiState.message, modifier = Modifier.fillMaxWidth())
        LoadingButton(
            text = stringResource(R.string.mapita_text_197),
            onClick = onSubmit,
            loading = uiState.isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Confirms the change. Closing it in any way goes back to Profile. */
@Composable
private fun PasswordChangedDialog(onDone: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(stringResource(R.string.mapita_text_205)) },
        text = { Text(stringResource(R.string.mapita_text_206)) },
        confirmButton = {
            TextButton(onClick = onDone) { Text(stringResource(R.string.mapita_text_118)) }
        },
    )
}
