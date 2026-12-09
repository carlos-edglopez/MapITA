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
                title = if (uiState.isEditing) "TR_Editar clase" else "TR_Nueva clase",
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
                title = "TR_No se pudo cargar la clase",
                body = "TR_Es posible que se haya eliminado o que no haya conexión a internet.",
                actionLabel = "TR_Reintentar",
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

    val noAreaLabel = "TR_Ninguna"
    val areaLabel = when {
        uiState.areaId == null -> noAreaLabel
        else -> uiState.selectedArea?.let { areaOptionLabel(it) } ?: "TR_Área no disponible"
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
                    label = "TR_Materia",
                    selectedLabel = uiState.selectedSubject?.name.orEmpty(),
                    options = uiState.subjects,
                    optionLabel = { it.name },
                    onSelect = { onSelectSubject(it.id) },
                    isError = showSubjectError,
                    supportingText = when {
                        uiState.subjects.isEmpty() -> "TR_Aún no tienes materias. Crea una nueva."
                        showSubjectError -> "TR_Selecciona una materia"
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
                    Text("TR_Nueva materia")
                }
            }

            // ---------- Weekly frequency ----------
            Column {
                Text(
                    text = "TR_Días de la semana",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "TR_La clase se repite cada semana en los días que elijas.",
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
                        text = "TR_Selecciona al menos un día",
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
                        label = "TR_Inicio",
                        minutes = uiState.startMinutes,
                        onTimeSelected = onStartChange,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                    )
                    TimeField(
                        label = "TR_Fin",
                        minutes = uiState.endMinutes,
                        onTimeSelected = onEndChange,
                        isError = showTimeError,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (showTimeError) {
                    Text(
                        text = "TR_La hora de fin debe ser posterior a la de inicio",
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
                label = { Text("TR_Salón (opcional)") },
                placeholder = { Text("TR_Ej. Aula 12") },
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            SelectField<AreaOption?>(
                label = "TR_Ubicación en el mapa (opcional)",
                selectedLabel = areaLabel,
                options = listOf(null) + uiState.areas,
                optionLabel = { area -> area?.let { areaOptionLabel(it) } ?: noAreaLabel },
                onSelect = onSelectArea,
                supportingText = if (uiState.areas.isEmpty()) {
                    "TR_No hay áreas disponibles por ahora."
                } else {
                    "TR_Permite usar «Ir al salón» para trazar la ruta en el mapa."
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
                    Text("TR_Guardar clase")
                }
            }
        }
    }
}

/** "Name · Building", or only the name when the area has no building. */
private fun areaOptionLabel(area: AreaOption): String =
    if (area.building.isBlank()) area.name else "${area.name} · ${area.building}"

/** @Composable on purpose: these texts become stringResource(...) when they move to strings.xml. */
@Composable
private fun classEditMessageText(message: ClassEditMessage): String = when (message) {
    ClassEditMessage.SAVE_FAILED -> "TR_No se pudo guardar la clase. Revisa tu conexión e inténtalo de nuevo."
    ClassEditMessage.SUBJECT_SAVE_FAILED -> "TR_No se pudo crear la materia. Revisa tu conexión e inténtalo de nuevo."
}
