package com.roblex.mapita.ui.map

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/** The area panel covers the bottom half of the map. */
private const val PANEL_HEIGHT_FRACTION = 0.5f

/** With the panel open, the selected marker moves to the top quarter of the map. */
private const val FOCUS_BIAS_WITH_PANEL = 0.25f
private const val FOCUS_BIAS_DEFAULT = 0.5f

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

    // Load the area and its reviews every time a marker or a search result is selected.
    LaunchedEffect(selectedAreaId) {
        if (selectedAreaId != null) areaViewModel.load(selectedAreaId)
    }

    // Back first closes the search, then the area panel, then leaves the screen.
    BackHandler(enabled = uiState.isSearching || selectedAreaId != null) {
        if (uiState.isSearching) mapViewModel.clearQuery() else mapViewModel.clearSelection()
    }

    Column(modifier = modifier.fillMaxSize()) {
        AreaSearchBar(
            query = uiState.query,
            onQueryChange = mapViewModel::onQueryChange,
            onClear = mapViewModel::clearQuery,
            onFocused = mapViewModel::clearSelection,
        )
        MapArea(
            uiState = uiState,
            areaViewModel = areaViewModel,
            onSelectArea = { areaId ->
                focusManager.clearFocus()
                mapViewModel.selectArea(areaId)
            },
            onClosePanel = {
                focusManager.clearFocus()
                mapViewModel.clearSelection()
            },
            onOpenAreaDetail = onAreaClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
    }
}

/** Map with its markers, the search results on top and the area panel at the bottom. */
@Composable
private fun MapArea(
    uiState: MapUiState,
    areaViewModel: AreaDetailViewModel,
    onSelectArea: (areaId: String) -> Unit,
    onClosePanel: () -> Unit,
    onOpenAreaDetail: (areaId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val panelVisible = uiState.selectedAreaId != null
    // While writing a review the panel uses the whole map height so the keyboard does not hide the form.
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Box(modifier = modifier) {
        CampusMap(
            areas = uiState.areas,
            selectedAreaId = uiState.selectedAreaId,
            onMarkerClick = { area -> onSelectArea(area.id) },
            focusAreaId = uiState.selectedAreaId,
            focusVerticalBias = if (panelVisible) FOCUS_BIAS_WITH_PANEL else FOCUS_BIAS_DEFAULT,
            modifier = Modifier.fillMaxSize(),
        )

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
                onClose = onClosePanel,
                onOpenDetail = { uiState.selectedAreaId?.let(onOpenAreaDetail) },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (uiState.isSearching) {
            AreaSearchResults(
                results = uiState.searchResults,
                onResultClick = { area -> onSelectArea(area.id) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                    TextButton(onClick = onOpenDetail) { Text(text = "TR_Ver más") }
                    IconButton(onClick = onClose) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = "TR_Cerrar",
                        )
                    }
                },
            )
        }
    }
}
