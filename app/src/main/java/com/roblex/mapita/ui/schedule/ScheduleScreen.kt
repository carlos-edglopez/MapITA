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
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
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
                            stringResource(R.string.mapita_text_120)
                        } else {
                            stringResource(R.string.mapita_text_121)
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
                    text = { Text(stringResource(R.string.mapita_text_122)) },
                )
                Tab(
                    selected = selectedTab == TAB_SUBJECTS,
                    onClick = { selectedTab = TAB_SUBJECTS },
                    text = { Text(stringResource(R.string.mapita_text_123)) },
                )
            }

            when {
                uiState.isLoading -> LoadingView()

                uiState.loadError -> MessageView(
                    title = stringResource(R.string.mapita_text_124),
                    body = stringResource(R.string.mapita_text_125),
                    actionLabel = stringResource(R.string.mapita_text_126),
                    onAction = viewModel::observeSchedule,
                )

                selectedTab == TAB_WEEK -> if (uiState.items.isEmpty()) {
                    MessageView(
                        title = stringResource(R.string.mapita_text_127),
                        body = stringResource(R.string.mapita_text_128),
                    )
                } else {
                    WeekScheduleGrid(
                        items = uiState.items,
                        onClassClick = onClassClick,
                    )
                }

                else -> if (uiState.subjects.isEmpty()) {
                    MessageView(
                        title = stringResource(R.string.mapita_text_129),
                        body = stringResource(R.string.mapita_text_130),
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
        title = { Text(stringResource(R.string.mapita_text_131)) },
        text = {
            Column {
                Text(
                    text = subject.name,
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.mapita_text_132))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isDeleting) {
                if (isDeleting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.mapita_text_133))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) {
                Text(stringResource(R.string.mapita_text_119))
            }
        },
    )
}

/** @Composable on purpose: these texts become stringResource(...) when they move to strings.xml. */
@Composable
private fun scheduleMessageText(message: ScheduleMessage): String = when (message) {
    ScheduleMessage.SUBJECT_SAVED -> stringResource(R.string.mapita_text_134)
    ScheduleMessage.SUBJECT_DELETED -> stringResource(R.string.mapita_text_135)
    ScheduleMessage.SAVE_FAILED -> stringResource(R.string.mapita_text_136)
    ScheduleMessage.DELETE_FAILED -> stringResource(R.string.mapita_text_137)
}
