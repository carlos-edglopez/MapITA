package com.roblex.mapita.ui.schedule

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.R
import com.roblex.mapita.data.model.AreaOption
import com.roblex.mapita.ui.components.LoadingView
import com.roblex.mapita.ui.components.MessageView
import com.roblex.mapita.ui.components.TopBar

/**
 * Class detail: subject, teacher, weekly days, time, room and map location.
 * Top bar actions: edit and delete. "Go to room" opens the Route screen with the class area
 * ([onGoToRoom] receives the areaId); it is disabled when the class has no area.
 */
@Composable
fun ClassDetailScreen(
    classId: String,
    onEdit: (classId: String) -> Unit,
    onGoToRoom: (areaId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClassDetailViewModel = viewModel { ClassDetailViewModel(classId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val item = uiState.item

    LaunchedEffect(uiState.deleted) {
        if (uiState.deleted) onBack()
    }

    val messageText = uiState.message?.let { classDetailMessageText(it) }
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
                title = "TR_Detalle de la clase",
                onBack = onBack,
                actions = {
                    if (item != null) {
                        IconButton(onClick = { onEdit(classId) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = "TR_Editar clase",
                            )
                        }
                        IconButton(onClick = viewModel::askDelete) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = "TR_Eliminar clase",
                            )
                        }
                    }
                },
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
                body = "TR_Revisa tu conexión a internet e inténtalo de nuevo.",
                actionLabel = "TR_Reintentar",
                onAction = viewModel::observeClass,
                modifier = contentModifier,
            )

            item == null -> MessageView(
                title = "TR_Esta clase ya no existe",
                body = "TR_Es posible que se haya eliminado.",
                actionLabel = "TR_Volver al horario",
                onAction = onBack,
                modifier = contentModifier,
            )

            else -> ClassDetailContent(
                item = item,
                area = uiState.area,
                onGoToRoom = onGoToRoom,
                modifier = contentModifier,
            )
        }
    }

    if (uiState.showDeleteConfirm && item != null) {
        DeleteClassDialog(
            subjectName = item.subject.name,
            isDeleting = uiState.isDeleting,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::cancelDelete,
        )
    }
}

@Composable
private fun ClassDetailContent(
    item: ScheduleItem,
    area: AreaOption?,
    onGoToRoom: (areaId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheduleClass = item.scheduleClass
    val subject = item.subject
    val colors = subjectColors(subject.colorIndex)
    val areaId = scheduleClass.areaId

    val areaText = when {
        areaId == null -> "TR_Sin ubicación"
        area != null -> areaDisplayName(area)
        else -> "TR_Área no disponible"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                // In landscape the content keeps a readable width.
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ---------- Subject header, in the subject color ----------
            Surface(
                color = colors.container,
                contentColor = colors.content,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = subject.name,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    if (subject.teacher.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subject.teacher,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }

            // ---------- When and where ----------
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    DetailRow(
                        iconRes = R.drawable.ic_schedule,
                        label = "TR_Horario",
                        value = daysLabel(scheduleClass.days),
                        secondaryValue = formatTimeRange(scheduleClass.startMinutes, scheduleClass.endMinutes),
                    )
                    DetailRow(
                        iconRes = R.drawable.ic_place,
                        label = "TR_Salón",
                        value = scheduleClass.room.ifBlank { "TR_Sin salón" },
                    )
                    DetailRow(
                        iconRes = R.drawable.ic_map,
                        label = "TR_Ubicación en el mapa",
                        value = areaText,
                    )
                }
            }

            // ---------- Go to room ----------
            Button(
                onClick = { areaId?.let(onGoToRoom) },
                enabled = areaId != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_place),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("TR_Ir al salón")
            }
            if (areaId == null) {
                Text(
                    text = "TR_Para trazar la ruta, edita la clase y elige su ubicación en el mapa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Icon + small label + value (and an optional second line). Read as a single item by screen readers. */
@Composable
private fun DetailRow(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    secondaryValue: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (secondaryValue != null) {
                Text(
                    text = secondaryValue,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun DeleteClassDialog(
    subjectName: String,
    isDeleting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("TR_¿Eliminar clase?") },
        text = {
            Column {
                Text(
                    text = subjectName,
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.height(8.dp))
                Text("TR_Se quitará de tu horario en todos los días en que se repite. Esta acción no se puede deshacer.")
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

/** "Name · Building", or only the name when the area has no building. */
private fun areaDisplayName(area: AreaOption): String =
    if (area.building.isBlank()) area.name else "${area.name} · ${area.building}"

/** @Composable on purpose: these texts become stringResource(...) when they move to strings.xml. */
@Composable
private fun classDetailMessageText(message: ClassDetailMessage): String = when (message) {
    ClassDetailMessage.DELETE_FAILED -> "TR_No se pudo eliminar la clase. Revisa tu conexión e inténtalo de nuevo."
}
