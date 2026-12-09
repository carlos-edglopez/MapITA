package com.roblex.mapita.ui.splash

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.roblex.mapita.ui.components.PlaceholderScreen
import com.roblex.mapita.util.Routes

// Placeholder (phase B): replace with the real screen and its ViewModel in your branch.
// [onFinished] receives the destination route decided by the session
// (Routes.ONBOARDING, Routes.LOGIN, Routes.VERIFY_EMAIL or Routes.MAP).
@Composable
fun SplashScreen(
    onFinished: (destination: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Temporary: go straight to the map so the app stays usable while phase B is in progress.
    LaunchedEffect(Unit) { onFinished(Routes.MAP) }
    PlaceholderScreen(name = "Splash", modifier = modifier)
}
