package com.roblex.mapita.ui.resetpassword

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
        title = "TR_Restablecer contraseña",
        subtitle = "TR_Escribe el correo de tu cuenta y te enviaremos un enlace para crear una nueva contraseña.",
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
                text = "TR_Revisa también la carpeta de spam. Después de cambiarla, inicia sesión con tu nueva contraseña.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        LoadingButton(
            text = when {
                uiState.cooldownSeconds > 0 -> "TR_Reenviar enlace (${uiState.cooldownSeconds} s)"
                uiState.emailSent -> "TR_Reenviar enlace"
                else -> "TR_Enviar enlace"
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
            Text("TR_Volver a iniciar sesión")
        }
    }
}
