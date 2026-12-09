package com.roblex.mapita.ui.route

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.roblex.mapita.ui.components.PlaceholderScreen

// Placeholder (phase C): replace with the real screen and its ViewModel in your branch.
// [destinationAreaId] is null when the user opens the route screen without a destination.
@Composable
fun RouteScreen(
    destinationAreaId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderScreen(name = "Route: ${destinationAreaId ?: "-"}", modifier = modifier)
}
