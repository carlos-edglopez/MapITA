package com.roblex.mapita.ui.legal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.roblex.mapita.ui.components.PlaceholderScreen

// Placeholder (phase E): replace with the real screen in your branch.
// [type] is one of Routes.LegalType (terms, privacy, license).
@Composable
fun LegalScreen(
    type: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderScreen(name = "Legal: $type", modifier = modifier)
}
