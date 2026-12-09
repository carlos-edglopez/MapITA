package com.roblex.mapita.ui.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
        title = "TR_Cambiar contraseña",
        subtitle = "TR_Escribe tu contraseña actual y la nueva. La nueva debe tener al menos ${PasswordRules.MIN_LENGTH} caracteres.",
        onBack = onBack,
        modifier = modifier,
    ) {
        PasswordField(
            value = uiState.currentPassword,
            onValueChange = onCurrentPasswordChange,
            label = "TR_Contraseña actual",
            isError = uiState.isCurrentPasswordWrong,
            enabled = enabled,
            imeAction = ImeAction.Next,
        )
        if (uiState.isCurrentPasswordWrong) {
            Text(
                text = "TR_La contraseña actual es incorrecta.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        PasswordField(
            value = uiState.newPassword,
            onValueChange = onNewPasswordChange,
            label = "TR_Nueva contraseña",
            isError = uiState.message == AuthMessage.WEAK_PASSWORD,
            enabled = enabled,
            imeAction = ImeAction.Next,
        )
        PasswordField(
            value = uiState.confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = "TR_Confirmar nueva contraseña",
            isError = uiState.message == AuthMessage.PASSWORDS_DO_NOT_MATCH,
            enabled = enabled,
            imeAction = ImeAction.Done,
            onDone = onSubmit,
        )
        AuthMessageText(message = uiState.message, modifier = Modifier.fillMaxWidth())
        LoadingButton(
            text = "TR_Guardar",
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
        title = { Text("TR_Contraseña actualizada") },
        text = { Text("TR_Usa tu nueva contraseña la próxima vez que inicies sesión.") },
        confirmButton = {
            TextButton(onClick = onDone) { Text("TR_Aceptar") }
        },
    )
}
