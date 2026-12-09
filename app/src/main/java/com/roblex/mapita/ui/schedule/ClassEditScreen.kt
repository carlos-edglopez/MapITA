package com.roblex.mapita.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.roblex.mapita.ui.components.localizedName
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.R
import com.roblex.mapita.data.model.AreaOption
import com.roblex.mapita.ui.components.LoadingView
import com.roblex.mapita.ui.components.MessageView
import com.roblex.mapita.ui.components.SelectField
import com.roblex.mapita.ui.components.TopBar
import java.time.DayOfWeek

/**
 * Create ([classId] = null) or edit a weekly class. Goes back with [onBack] after saving.
 */
@Composable
fun ClassEditScreen(
    classId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClassEditViewModel = viewModel { ClassEditViewModel(classId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onBack()
    }

    val messageText = uiState.message?.let { classEditMessageText(it) }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = if (uiState.isEditing) stringResource(R.string.mapita_text_152) else stringResource(R.string.mapita_text_153),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // MapItaApp already applies the system bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when {
            uiState.isLoading -> LoadingView(modifier = contentModifier)

            uiState.loadError -> MessageView(
                title = stringResource(R.string.mapita_text_154),
                body = stringResource(R.string.mapita_text_155),
                actionLabel = stringResource(R.string.mapita_text_126),
                onAction = viewModel::load,
                modifier = contentModifier,
            )

            else -> ClassForm(
                uiState = uiState,
                onSelectSubject = viewModel::selectSubject,
                onNewSubject = viewModel::openSubjectDialog,
                onToggleDay = viewModel::toggleDay,
                onStartChange = viewModel::setStartTime,
                onEndChange = viewModel::setEndTime,
                onRoomChange = viewModel::setRoom,
                onSelectArea = viewModel::selectArea,
                onSave = viewModel::save,
                modifier = contentModifier,
            )
        }
    }

    if (uiState.subjectDialogOpen) {
        SubjectDialog(
            subject = null,
            isSaving = uiState.isSavingSubject,
            onSave = viewModel::createSubject,
            onDismiss = viewModel::closeSubjectDialog,
        )
    }
}

@Composable
private fun ClassForm(
    uiState: ClassEditUiState,
    onSelectSubject: (subjectId: String) -> Unit,
    onNewSubject: () -> Unit,
    onToggleDay: (DayOfWeek) -> Unit,
    onStartChange: (minutes: Int) -> Unit,
    onEndChange: (minutes: Int) -> Unit,
    onRoomChange: (String) -> Unit,
    onSelectArea: (AreaOption?) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = !uiState.isSaving
    val showSubjectError = uiState.showErrors && uiState.subjectError
    val showDaysError = uiState.showErrors && uiState.daysError
    val showTimeError = uiState.showErrors && uiState.timeError

    val noAreaLabel = stringResource(R.string.mapita_text_156)
    val areaLabel = when {
        uiState.areaId == null -> noAreaLabel
        else -> uiState.selectedArea?.let { areaOptionLabel(it) } ?: stringResource(R.string.mapita_text_157)
    }
    // SelectField.optionLabel is a regular callback, so resolve localized names here.
    val areaOptionLabels = mutableMapOf<String, String>()
    for (area in uiState.areas) {
        areaOptionLabels[area.id] = areaOptionLabel(area)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                // In landscape the form keeps a readable width.
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ---------- Subject ----------
            Column {
                SelectField(
                    label = stringResource(R.string.mapita_text_158),
                    selectedLabel = uiState.selectedSubject?.name.orEmpty(),
                    options = uiState.subjects,
                    optionLabel = { it.name },
                    onSelect = { onSelectSubject(it.id) },
                    isError = showSubjectError,
                    supportingText = when {
                        uiState.subjects.isEmpty() -> stringResource(R.string.mapita_text_159)
                        showSubjectError -> stringResource(R.string.mapita_text_160)
                        else -> null
                    },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onNewSubject, enabled = enabled) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.mapita_text_161))
                }
            }

            // ---------- Weekly frequency ----------
            Column {
                Text(
                    text = stringResource(R.string.mapita_text_162),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.mapita_text_163),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                DaySelector(
                    selectedDays = uiState.days,
                    onToggle = onToggleDay,
                    isError = showDaysError,
                    enabled = enabled,
                )
                if (showDaysError) {
                    Text(
                        text = stringResource(R.string.mapita_text_164),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            // ---------- Time ----------
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TimeField(
                        label = stringResource(R.string.mapita_text_165),
                        minutes = uiState.startMinutes,
                        onTimeSelected = onStartChange,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                    )
                    TimeField(
                        label = stringResource(R.string.mapita_text_166),
                        minutes = uiState.endMinutes,
                        onTimeSelected = onEndChange,
                        isError = showTimeError,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (showTimeError) {
                    Text(
                        text = stringResource(R.string.mapita_text_167),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            // ---------- Place ----------
            OutlinedTextField(
                value = uiState.room,
                onValueChange = onRoomChange,
                label = { Text(stringResource(R.string.mapita_text_168)) },
                placeholder = { Text(stringResource(R.string.mapita_text_169)) },
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            SelectField<AreaOption?>(
                label = stringResource(R.string.mapita_text_170),
                selectedLabel = areaLabel,
                options = listOf(null) + uiState.areas,
                optionLabel = { area -> area?.let { areaOptionLabels[it.id] ?: it.name } ?: noAreaLabel },
                onSelect = onSelectArea,
                supportingText = if (uiState.areas.isEmpty()) {
                    stringResource(R.string.mapita_text_171)
                } else {
                    stringResource(R.string.mapita_text_172)
                },
                enabled = enabled && uiState.areas.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = onSave,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.mapita_text_173))
                }
            }
        }
    }
}

/** "Name · Building", or only the name when the area has no building. */
@Composable
private fun areaOptionLabel(area: AreaOption): String =
    if (area.building.isBlank()) area.localizedName() else "${area.localizedName()} · ${area.building}"

/** @Composable on purpose: these texts become stringResource(...) when they move to strings.xml. */
@Composable
private fun classEditMessageText(message: ClassEditMessage): String = when (message) {
    ClassEditMessage.SAVE_FAILED -> stringResource(R.string.mapita_text_174)
    ClassEditMessage.SUBJECT_SAVE_FAILED -> stringResource(R.string.mapita_text_175)
}
