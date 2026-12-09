package com.roblex.mapita.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.roblex.mapita.ui.components.AuthLayout
import com.roblex.mapita.ui.components.AuthMessageText
import com.roblex.mapita.ui.components.EmailField
import com.roblex.mapita.ui.components.LoadingButton
import com.roblex.mapita.ui.components.PasswordField

/**
 * Sign-in with an institutional email, or as a visitor by scanning a QR pass.
 * [onSignedIn] is used for both members (verified email) and visitors (QR pass).
 */
@Composable
fun LoginScreen(
    onSignedIn: () -> Unit,
    onNeedsVerification: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToResetPassword: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val currentOnSignedIn by rememberUpdatedState(onSignedIn)
    val currentOnNeedsVerification by rememberUpdatedState(onNeedsVerification)
    val scanQr = rememberQrScanner(
        onResult = viewModel::onQrScanned,
        onUnavailable = viewModel::onScannerUnavailable,
    )

    LaunchedEffect(uiState.navigation) {
        when (uiState.navigation) {
            LoginNavigation.SIGNED_IN -> currentOnSignedIn()
            LoginNavigation.NEEDS_VERIFICATION -> currentOnNeedsVerification()
            null -> return@LaunchedEffect
        }
        viewModel.onNavigationHandled()
    }

    val submit = {
        focusManager.clearFocus()
        viewModel.signIn()
    }

    AuthLayout(
        title = stringResource(R.string.sign_in),
        subtitle = stringResource(R.string.sign_in_subtitle),
        modifier = modifier,
    ) {
        EmailField(
            value = uiState.email,
            onValueChange = viewModel::onEmailChange,
            isError = uiState.emailError,
            enabled = !uiState.isBusy,
        )
        PasswordField(
            value = uiState.password,
            onValueChange = viewModel::onPasswordChange,
            enabled = !uiState.isBusy,
            onDone = submit,
        )
        TextButton(
            onClick = onNavigateToResetPassword,
            enabled = !uiState.isBusy,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(stringResource(R.string.forgot_password))
        }

        AuthMessageText(message = uiState.message, modifier = Modifier.fillMaxWidth())

        LoadingButton(
            text = stringResource(R.string.sign_in),
            onClick = submit,
            loading = uiState.isSigningIn,
            enabled = !uiState.isJoiningPass,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = onNavigateToRegister,
            enabled = !uiState.isBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.register_prompt))
        }

        OrDivider()

        OutlinedButton(
            onClick = {
                focusManager.clearFocus()
                scanQr()
            },
            enabled = !uiState.isBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (uiState.isJoiningPass) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(stringResource(R.string.visitor_qr))
            }
        }
        Text(
            text = stringResource(R.string.visitor_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun OrDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.or),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

/**
 * Returns a function that opens the Google code scanner. It has its own UI and
 * needs no camera permission. Canceling (closing the scanner) needs no action.
 */
@Composable
private fun rememberQrScanner(
    onResult: (String?) -> Unit,
    onUnavailable: () -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnUnavailable by rememberUpdatedState(onUnavailable)

    val scanner = remember(context) {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(context, options)
    }

    return remember<() -> Unit>(scanner) {
        {
            scanner.startScan()
                .addOnSuccessListener { barcode -> currentOnResult(barcode.rawValue) }
                .addOnFailureListener { currentOnUnavailable() }
        }
    }
}
