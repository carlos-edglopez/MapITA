package com.roblex.mapita.ui.schedule

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.R
import com.roblex.mapita.data.model.Subject
import com.roblex.mapita.ui.components.LoadingView
import com.roblex.mapita.ui.components.MessageView
import com.roblex.mapita.ui.components.TopBar

private const val TAB_WEEK = 0
private const val TAB_SUBJECTS = 1

/**
 * Schedule: "Week" tab (timetable from Sunday to Saturday) and "Subjects" tab (subject CRUD).
 * The floating action button adds a class or a subject, depending on the selected tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    onClassClick: (classId: String) -> Unit,
    onAddClass: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScheduleViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_WEEK) }
    val snackbarHostState = remember { SnackbarHostState() }

    val messageText = uiState.message?.let { scheduleMessageText(it) }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.nav_schedule)) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!uiState.isLoading && !uiState.loadError) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == TAB_WEEK) onAddClass() else viewModel.openNewSubject()
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = if (selectedTab == TAB_WEEK) {
                            "TR_Agregar clase"
                        } else {
                            "TR_Agregar materia"
                        },
                    )
                }
            }
        },
        // MapItaApp already applies the system bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == TAB_WEEK,
                    onClick = { selectedTab = TAB_WEEK },
                    text = { Text("TR_Semana") },
                )
                Tab(
                    selected = selectedTab == TAB_SUBJECTS,
                    onClick = { selectedTab = TAB_SUBJECTS },
                    text = { Text("TR_Materias") },
                )
            }

            when {
                uiState.isLoading -> LoadingView()

                uiState.loadError -> MessageView(
                    title = "TR_No se pudo cargar tu horario",
                    body = "TR_Revisa tu conexión a internet e inténtalo de nuevo.",
                    actionLabel = "TR_Reintentar",
                    onAction = viewModel::observeSchedule,
                )

                selectedTab == TAB_WEEK -> if (uiState.items.isEmpty()) {
                    MessageView(
                        title = "TR_Aún no tienes clases",
                        body = "TR_Toca el botón + para agregar tu primera clase.",
                    )
                } else {
                    WeekScheduleGrid(
                        items = uiState.items,
                        onClassClick = onClassClick,
                    )
                }

                else -> if (uiState.subjects.isEmpty()) {
                    MessageView(
                        title = "TR_Aún no tienes materias",
                        body = "TR_Toca el botón + para agregar una materia. También puedes crearla al agregar una clase.",
                    )
                } else {
                    SubjectList(
                        subjects = uiState.subjects,
                        onEdit = viewModel::openEditSubject,
                        onDelete = viewModel::askDeleteSubject,
                    )
                }
            }
        }
    }

    uiState.subjectDialog?.let { dialog ->
        SubjectDialog(
            subject = dialog.subject,
            isSaving = dialog.isSaving,
            onSave = viewModel::saveSubject,
            onDismiss = viewModel::closeSubjectDialog,
        )
    }

    uiState.subjectToDelete?.let { subject ->
        DeleteSubjectDialog(
            subject = subject,
            isDeleting = uiState.isDeleting,
            onConfirm = viewModel::confirmDeleteSubject,
            onDismiss = viewModel::cancelDeleteSubject,
        )
    }
}

@Composable
private fun DeleteSubjectDialog(
    subject: Subject,
    isDeleting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("TR_¿Eliminar materia?") },
        text = {
            Column {
                Text(
                    text = subject.name,
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.height(8.dp))
                Text("TR_También se eliminarán todas sus clases del horario. Esta acción no se puede deshacer.")
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isDeleting) {
                if (isDeleting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("TR_Eliminar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) {
                Text("TR_Cancelar")
            }
        },
    )
}

/** @Composable on purpose: these texts become stringResource(...) when they move to strings.xml. */
@Composable
private fun scheduleMessageText(message: ScheduleMessage): String = when (message) {
    ScheduleMessage.SUBJECT_SAVED -> "TR_Materia guardada"
    ScheduleMessage.SUBJECT_DELETED -> "TR_Materia eliminada"
    ScheduleMessage.SAVE_FAILED -> "TR_No se pudo guardar. Revisa tu conexión e inténtalo de nuevo."
    ScheduleMessage.DELETE_FAILED -> "TR_No se pudo eliminar. Revisa tu conexión e inténtalo de nuevo."
}
