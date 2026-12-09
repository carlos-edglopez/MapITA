package com.roblex.mapita.ui.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek

/**
 * Weekly frequency of a class: one round toggle per day, from Sunday to Saturday.
 * Several days can be selected. [isError] outlines the days when none is selected.
 */
@Composable
fun DaySelector(
    selectedDays: Set<DayOfWeek>,
    onToggle: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        weekDays.forEach { day ->
            val selected = day in selectedDays
            val longLabel = dayLongLabel(day)
            Surface(
                checked = selected,
                onCheckedChange = { onToggle(day) },
                enabled = enabled,
                shape = CircleShape,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                contentColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                border = if (isError && !selected) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                } else {
                    null
                },
                modifier = Modifier
                    .size(42.dp)
                    // Screen readers say the full day name instead of the abbreviation.
                    .semantics { contentDescription = longLabel },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = dayShortLabel(day),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                }
            }
        }
    }
}
