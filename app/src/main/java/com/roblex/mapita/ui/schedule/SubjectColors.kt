package com.roblex.mapita.ui.schedule

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Number of colors a subject can pick.
 * firestore.rules checks `colorIndex < 6`, so keep both values in sync.
 */
const val SUBJECT_COLOR_COUNT = 6

/** Background and content colors of a subject (weekly grid blocks, cards, color picker). */
@Immutable
data class SubjectColors(
    val container: Color,
    val content: Color,
)

/**
 * Subject colors come from the theme (no hardcoded colors), so they follow light/dark mode
 * and the app palette of phase F.
 */
@Composable
fun subjectColors(colorIndex: Int): SubjectColors {
    val scheme = MaterialTheme.colorScheme
    return when (colorIndex.mod(SUBJECT_COLOR_COUNT)) {
        0 -> SubjectColors(scheme.primaryContainer, scheme.onPrimaryContainer)
        1 -> SubjectColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
        2 -> SubjectColors(scheme.tertiaryContainer, scheme.onTertiaryContainer)
        3 -> SubjectColors(scheme.errorContainer, scheme.onErrorContainer)
        4 -> SubjectColors(scheme.primary, scheme.onPrimary)
        else -> SubjectColors(scheme.tertiary, scheme.onTertiary)
    }
}
