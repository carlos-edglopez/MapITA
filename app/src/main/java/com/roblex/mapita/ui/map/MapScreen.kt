package com.roblex.mapita.ui.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.ui.components.AreaSearchBar
import com.roblex.mapita.ui.components.AreaSearchResults
import com.roblex.mapita.ui.components.CampusMap

// onAreaClick and onOpenRoute are used in the next commits (area panel and route).
@Composable
fun MapScreen(
    onAreaClick: (areaId: String) -> Unit,
    onOpenRoute: () -> Unit,
    modifier: Modifier = Modifier,
    mapViewModel: MapViewModel = viewModel(),
) {
    val uiState by mapViewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    // Back first closes the search, then clears the selected marker, then leaves the screen.
    BackHandler(enabled = uiState.isSearching || uiState.selectedAreaId != null) {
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
            onSelectArea = { areaId ->
                focusManager.clearFocus()
                mapViewModel.selectArea(areaId)
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
    }
}

/** Map with its markers and, on top, the search results. */
@Composable
private fun MapArea(
    uiState: MapUiState,
    onSelectArea: (areaId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        CampusMap(
            areas = uiState.areas,
            selectedAreaId = uiState.selectedAreaId,
            onMarkerClick = { area -> onSelectArea(area.id) },
            focusAreaId = uiState.selectedAreaId,
            modifier = Modifier.fillMaxSize(),
        )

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
