package com.roblex.mapita.ui.login

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.roblex.mapita.ui.components.PlaceholderScreen

// Placeholder (phase B): replace with the real screen and its ViewModel in your branch.
// [onSignedIn] is used for both members (verified email) and visitors (QR pass).
@Composable
fun LoginScreen(
    onSignedIn: () -> Unit,
    onNeedsVerification: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToResetPassword: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderScreen(name = "Login", modifier = modifier)
}
