package com.roblex.mapita.ui.schedule

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.roblex.mapita.ui.components.PlaceholderScreen

// Placeholder (phase D): replace with the real screen and its ViewModel in your branch.
// [classId] is null when creating a new class, and set when editing one.
// Call [onBack] after saving.
@Composable
fun ClassEditScreen(
    classId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderScreen(name = "Edit class: ${classId ?: "new"}", modifier = modifier)
}
