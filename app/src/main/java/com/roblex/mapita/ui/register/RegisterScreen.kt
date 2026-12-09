package com.roblex.mapita.ui.register

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.ui.components.AuthLayout
import com.roblex.mapita.ui.components.AuthMessageText
import com.roblex.mapita.ui.components.EmailField
import com.roblex.mapita.ui.components.LoadingButton
import com.roblex.mapita.ui.components.PasswordField
import com.roblex.mapita.util.PasswordRules

/** Creates an institutional account. [onRegistered] goes to Verify email. */
@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegisterViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val currentOnRegistered by rememberUpdatedState(onRegistered)

    LaunchedEffect(uiState.registered) {
        if (uiState.registered) {
            currentOnRegistered()
            viewModel.onNavigationHandled()
        }
    }

    val submit = {
        focusManager.clearFocus()
        viewModel.register()
    }

    AuthLayout(
        title = "TR_Crear cuenta",
        subtitle = "TR_Usa tu correo institucional (@aguascalientes.tecnm.mx) o una cuenta de Gmail.",
        onBack = onBack,
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = uiState.name,
            onValueChange = viewModel::onNameChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = !uiState.isLoading,
            label = { Text("TR_Nombre completo") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
        )
        EmailField(
            value = uiState.email,
            onValueChange = viewModel::onEmailChange,
            isError = uiState.emailError,
            enabled = !uiState.isLoading,
        )
        PasswordField(
            value = uiState.password,
            onValueChange = viewModel::onPasswordChange,
            isError = uiState.passwordError,
            enabled = !uiState.isLoading,
            imeAction = ImeAction.Next,
        )
        PasswordField(
            value = uiState.confirmPassword,
            onValueChange = viewModel::onConfirmPasswordChange,
            label = "TR_Confirmar contraseña",
            isError = uiState.confirmPasswordError,
            enabled = !uiState.isLoading,
            onDone = submit,
        )
        Text(
            text = "TR_La contraseña debe tener al menos ${PasswordRules.MIN_LENGTH} caracteres.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AuthMessageText(message = uiState.message, modifier = Modifier.fillMaxWidth())

        LoadingButton(
            text = "TR_Crear cuenta",
            onClick = submit,
            loading = uiState.isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = onBack,
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("TR_¿Ya tienes cuenta? Inicia sesión")
        }
    }
}
