package com.roblex.mapita.ui.schedule

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.roblex.mapita.R

/**
 * Read-only field that shows a time (24-hour clock) and opens a time picker on tap.
 * [minutes] and the value passed to [onTimeSelected] are minutes since midnight.
 */
@Composable
fun TimeField(
    label: String,
    minutes: Int,
    onTimeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    enabled: Boolean = true,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val timeText = formatTime(minutes)

    Box(modifier = modifier) {
        OutlinedTextField(
            value = timeText,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = {
                Icon(painter = painterResource(R.drawable.ic_schedule), contentDescription = null)
            },
            isError = isError,
            modifier = Modifier.fillMaxWidth(),
        )
        // Transparent layer: a read-only TextField would only take focus and never open the picker.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(enabled = enabled, role = Role.Button) { showPicker = true }
                .semantics { contentDescription = "$label: $timeText" },
        )
    }

    if (showPicker) {
        ClassTimePickerDialog(
            initialMinutes = minutes,
            onConfirm = { selected ->
                showPicker = false
                onTimeSelected(selected)
            },
            onDismiss = { showPicker = false },
        )
    }
}

/**
 * Time picker in a dialog. In landscape it uses the compact text input, because the clock
 * dial does not fit in the height of the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClassTimePickerDialog(
    initialMinutes: Int,
    onConfirm: (minutes: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = true,
    )
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text(stringResource(R.string.mapita_text_118))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.mapita_text_119))
            }
        },
        text = {
            if (isLandscape) TimeInput(state = state) else TimePicker(state = state)
        },
    )
}
