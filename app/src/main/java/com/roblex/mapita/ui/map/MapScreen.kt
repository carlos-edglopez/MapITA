package com.roblex.mapita.ui.map

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.R
import com.roblex.mapita.ui.area.AreaDetailContent
import com.roblex.mapita.ui.area.AreaDetailViewModel
import com.roblex.mapita.ui.components.AreaSearchBar
import com.roblex.mapita.ui.components.AreaSearchResults
import com.roblex.mapita.ui.components.CampusMap

/** The area panel covers the bottom half of the screen. */
private const val PANEL_HEIGHT_FRACTION = 0.5f

/**
 * Where the selected marker is placed (0 = top, 1 = bottom): between the floating search bar
 * and the panel when it is open, a bit below the middle when it is closed.
 */
private const val FOCUS_BIAS_WITH_PANEL = 0.3f
private const val FOCUS_BIAS_DEFAULT = 0.55f

/** Height of the soft shade behind the floating search bar. */
private val TopShadeHeight = 104.dp

// onOpenRoute is kept for the route screen (it is still a placeholder).
@Composable
fun MapScreen(
    onAreaClick: (areaId: String) -> Unit,
    onOpenRoute: () -> Unit,
    modifier: Modifier = Modifier,
    mapViewModel: MapViewModel = viewModel(),
    areaViewModel: AreaDetailViewModel = viewModel(),
) {
    val uiState by mapViewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val selectedAreaId = uiState.selectedAreaId
    val panelVisible = selectedAreaId != null
    // While writing a review the panel uses the whole height so the keyboard does not hide the form.
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    // Load the area and its reviews every time a marker or a search result is selected.
    LaunchedEffect(selectedAreaId) {
        if (selectedAreaId != null) areaViewModel.load(selectedAreaId)
    }

    // Back first closes the search, then the area panel, then leaves the screen.
    BackHandler(enabled = uiState.isSearching || panelVisible) {
        if (uiState.isSearching) mapViewModel.clearQuery() else mapViewModel.clearSelection()
    }

    val selectArea: (String) -> Unit = { areaId ->
        focusManager.clearFocus()
        mapViewModel.selectArea(areaId)
    }

    // The map fills the whole screen; the search bar and the panel float over it.
    Box(modifier = modifier.fillMaxSize()) {
        CampusMap(
            areas = uiState.areas,
            selectedAreaId = selectedAreaId,
            onMarkerClick = { area -> selectArea(area.id) },
            focusAreaId = selectedAreaId,
            focusVerticalBias = if (panelVisible) FOCUS_BIAS_WITH_PANEL else FOCUS_BIAS_DEFAULT,
            modifier = Modifier.fillMaxSize(),
        )

        // Soft shade so the floating search bar stands out on the satellite image.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(TopShadeHeight)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AreaSearchBar(
                query = uiState.query,
                onQueryChange = mapViewModel::onQueryChange,
                onClear = mapViewModel::clearQuery,
                onFocused = mapViewModel::clearSelection,
            )
            if (uiState.isSearching) {
                AreaSearchResults(
                    results = uiState.searchResults,
                    onResultClick = { area -> selectArea(area.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        AnimatedVisibility(
            visible = panelVisible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(if (imeVisible) 1f else PANEL_HEIGHT_FRACTION),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            AreaPanel(
                areaViewModel = areaViewModel,
                onClose = {
                    focusManager.clearFocus()
                    mapViewModel.clearSelection()
                },
                onOpenDetail = { uiState.selectedAreaId?.let(onAreaClick) },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Bottom panel with the area information (name or code at the top) and its reviews. */
@Composable
private fun AreaPanel(
    areaViewModel: AreaDetailViewModel,
    onClose: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 2.dp,
        shadowElevation = 12.dp,
    ) {
        Column {
            // Visual handle, like a bottom sheet.
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 10.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
            )
            AreaDetailContent(
                viewModel = areaViewModel,
                modifier = Modifier.weight(1f),
                headerActions = {
                    TextButton(onClick = onOpenDetail) { Text(text = stringResource(R.string.mapita_text_242)) }
                    IconButton(onClick = onClose) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.mapita_text_243),
                        )
                    }
                },
            )
        }
    }
}
