package com.roblex.mapita.ui.area

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.roblex.mapita.ui.components.PlaceholderScreen

// Placeholder (phase C): replace with the real screen and its ViewModel in your branch.
@Composable
fun AreaScreen(
    areaId: String,
    onNavigateToRoute: (areaId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderScreen(name = "Area: $areaId", modifier = modifier)
}
