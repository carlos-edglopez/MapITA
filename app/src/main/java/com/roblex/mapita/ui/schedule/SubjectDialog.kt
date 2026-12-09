package com.roblex.mapita.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.roblex.mapita.R
import com.roblex.mapita.data.model.Subject

/** Max length of the subject name and teacher. firestore.rules checks the same value. */
const val SUBJECT_TEXT_MAX_LENGTH = 80

/**
 * Dialog to create ([subject] = null) or edit a subject: name (required), teacher (optional)
 * and color. The fields survive rotation. [onSave] receives the values as typed; the
 * repository trims them.
 */
@Composable
fun SubjectDialog(
    subject: Subject?,
    isSaving: Boolean,
    onSave: (name: String, teacher: String, colorIndex: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(subject?.id) { mutableStateOf(subject?.name.orEmpty()) }
    var teacher by rememberSaveable(subject?.id) { mutableStateOf(subject?.teacher.orEmpty()) }
    var colorIndex by rememberSaveable(subject?.id) { mutableIntStateOf(subject?.colorIndex ?: 0) }
    var showErrors by rememberSaveable(subject?.id) { mutableStateOf(false) }
    val nameError = showErrors && name.isBlank()

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(if (subject == null) stringResource(R.string.mapita_text_161) else stringResource(R.string.mapita_text_177)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= SUBJECT_TEXT_MAX_LENGTH) name = it },
                    label = { Text(stringResource(R.string.mapita_text_193)) },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text(stringResource(R.string.mapita_text_194)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { if (it.length <= SUBJECT_TEXT_MAX_LENGTH) teacher = it },
                    label = { Text(stringResource(R.string.mapita_text_195)) },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.mapita_text_196),
                    style = MaterialTheme.typography.labelLarge,
                )
                SubjectColorPicker(
                    selectedIndex = colorIndex,
                    onSelect = { colorIndex = it },
                    enabled = !isSaving,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    if (name.isBlank()) showErrors = true else onSave(name, teacher, colorIndex)
                },
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.mapita_text_197))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.mapita_text_119))
            }
        },
    )
}

/** Row of color circles (one per subject color). The selected one shows a check mark. */
@Composable
private fun SubjectColorPicker(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colorDescription = stringResource(R.string.mapita_text_198)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        repeat(SUBJECT_COLOR_COUNT) { index ->
            val colors = subjectColors(index)
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.container)
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape,
                    )
                    .selectable(
                        selected = selected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(index) },
                    )
                    .semantics { contentDescription = colorDescription },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = colors.content,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
