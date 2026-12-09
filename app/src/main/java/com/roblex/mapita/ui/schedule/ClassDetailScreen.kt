package com.roblex.mapita.ui.schedule

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.roblex.mapita.ui.components.PlaceholderScreen

// Placeholder (phase D): replace with the real screen and its ViewModel in your branch.
// [onGoToRoom] receives the class areaId and opens the Route screen.
@Composable
fun ClassDetailScreen(
    classId: String,
    onEdit: (classId: String) -> Unit,
    onGoToRoom: (areaId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderScreen(name = "Class: $classId", modifier = modifier)
}
