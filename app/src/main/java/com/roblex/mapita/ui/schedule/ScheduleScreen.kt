package com.roblex.mapita.ui.schedule

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R

// Placeholder (phase D): replace with the real screen and its ViewModel in your branch.
@Composable
fun ScheduleScreen(
    onClassClick: (classId: String) -> Unit,
    onAddClass: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = stringResource(R.string.nav_schedule))
    }
}
