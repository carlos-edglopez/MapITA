package com.roblex.mapita.ui.area

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roblex.mapita.data.model.Area
import com.roblex.mapita.data.model.Review
import com.roblex.mapita.ui.components.AreaMarkerDot
import com.roblex.mapita.ui.components.localizedTitle
import com.roblex.mapita.ui.components.localizedName
import com.roblex.mapita.ui.components.localizedLabel
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Area information (header) and its reviews with create, edit and delete.
 * Used by the map panel and by AreaScreen.
 *
 * @param headerActions buttons shown at the top-end of the header (close, see more, how to get there...).
 */
@Composable
fun AreaDetailContent(
    viewModel: AreaDetailViewModel,
    modifier: Modifier = Modifier,
    headerActions: @Composable RowScope.() -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            AreaHeader(area = uiState.area, actions = headerActions)
        }
        item(key = "divider") {
            HorizontalDivider()
        }
        item(key = "summary") {
            ReviewsSummary(average = uiState.averageRating, count = uiState.reviews.size)
        }
        item(key = "form") {
            if (uiState.canWrite) {
                ReviewForm(
                    state = uiState,
                    onRatingChange = viewModel::onRatingChange,
                    onTextChange = viewModel::onTextChange,
                    onSubmit = viewModel::submit,
                    onCancel = viewModel::cancelEdit,
                )
            } else {
                Text(
                    text = stringResource(R.string.mapita_text_283),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val errorMessage = uiState.errorMessage
        when {
            uiState.isLoading -> item(key = "loading") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            errorMessage != null -> item(key = "error") {
                ErrorMessage(message = stringResource(errorMessage), onRetry = viewModel::retry)
            }

            uiState.reviews.isEmpty() -> item(key = "empty") {
                Text(
                    text = stringResource(R.string.mapita_text_284),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            else -> items(uiState.reviews, key = { it.id }) { review ->
                ReviewItem(
                    review = review,
                    isMine = review.authorUid == uiState.currentUid,
                    actionsEnabled = !uiState.isSaving,
                    onEdit = { viewModel.startEdit(review) },
                    onDelete = { viewModel.requestDelete(review) },
                )
            }
        }
    }

    if (uiState.pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text(text = stringResource(R.string.mapita_text_285)) },
            text = { Text(text = stringResource(R.string.mapita_text_286)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) { Text(text = stringResource(R.string.mapita_text_133)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDelete) { Text(text = stringResource(R.string.mapita_text_119)) }
            },
        )
    }
}

/** Code (or name) at the top, then the full name and the type of area. */
@Composable
private fun AreaHeader(area: Area?, actions: @Composable RowScope.() -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (area != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AreaMarkerDot(type = area.type)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = area.localizedTitle(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (area.hasCode) {
                    Text(text = area.localizedName(), style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    text = area.type.localizedLabel(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        actions()
    }
}

@Composable
private fun ReviewsSummary(average: Double?, count: Int) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.mapita_text_287),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        if (average != null) {
            Text(
                text = starsText(average.roundToInt()),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = String.format(Locale.getDefault(), "%.1f (%d)", average, count),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ReviewForm(
    state: AreaDetailUiState,
    onRatingChange: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (state.isEditing) stringResource(R.string.mapita_text_288) else stringResource(R.string.mapita_text_289),
            style = MaterialTheme.typography.titleSmall,
        )
        RatingSelector(rating = state.draftRating, enabled = !state.isSaving, onRatingChange = onRatingChange)
        OutlinedTextField(
            value = state.draftText,
            onValueChange = onTextChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isSaving,
            placeholder = { Text(text = stringResource(R.string.mapita_text_290)) },
            supportingText = { Text(text = "${state.draftText.length}/${Review.MAX_TEXT_LENGTH}") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            minLines = 2,
            maxLines = 4,
        )
        state.actionError?.let { message ->
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.isEditing) {
                TextButton(onClick = onCancel, enabled = !state.isSaving) { Text(text = stringResource(R.string.mapita_text_119)) }
                Spacer(modifier = Modifier.width(8.dp))
            }
            Button(onClick = onSubmit, enabled = state.canSubmit) {
                if (state.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(text = if (state.isEditing) stringResource(R.string.mapita_text_291) else stringResource(R.string.mapita_text_292))
                }
            }
        }
    }
}

@Composable
private fun RatingSelector(rating: Int, enabled: Boolean, onRatingChange: (Int) -> Unit) {
    Row {
        for (value in 1..Review.MAX_RATING) {
            Text(
                text = if (value <= rating) FULL_STAR else EMPTY_STAR,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = enabled, onClickLabel = stringResource(R.string.mapita_text_293, value, Review.MAX_RATING)) {
                        onRatingChange(value)
                    }
                    .padding(4.dp),
            )
        }
    }
}

@Composable
private fun ReviewItem(
    review: Review,
    isMine: Boolean,
    actionsEnabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        isMine -> stringResource(R.string.mapita_text_294)
                        review.authorName.isNotBlank() -> review.authorName
                        else -> stringResource(R.string.mapita_text_295)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = starsText(review.rating),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            val details = listOfNotNull(
                review.createdAtMillis?.let { formatDate(it) },
                if (review.edited) stringResource(R.string.mapita_text_296) else null,
            ).joinToString(" · ")
            if (details.isNotEmpty()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(text = review.text, style = MaterialTheme.typography.bodyMedium)
            if (isMine) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onEdit, enabled = actionsEnabled) { Text(text = stringResource(R.string.mapita_text_297)) }
                    TextButton(
                        onClick = onDelete,
                        enabled = actionsEnabled,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(text = stringResource(R.string.mapita_text_133))
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorMessage(message: String, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        TextButton(onClick = onRetry) { Text(text = stringResource(R.string.mapita_text_126)) }
    }
}

private const val FULL_STAR = "★"
private const val EMPTY_STAR = "☆"

private fun starsText(rating: Int): String {
    val filled = rating.coerceIn(0, Review.MAX_RATING)
    return FULL_STAR.repeat(filled) + EMPTY_STAR.repeat(Review.MAX_RATING - filled)
}

private fun formatDate(millis: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
