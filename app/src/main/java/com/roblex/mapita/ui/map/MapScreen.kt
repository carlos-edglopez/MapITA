package com.roblex.mapita.ui.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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

    // Back first clears the selected marker, then leaves the screen.
    BackHandler(enabled = uiState.selectedAreaId != null) { mapViewModel.clearSelection() }

    CampusMap(
        areas = uiState.areas,
        selectedAreaId = uiState.selectedAreaId,
        onMarkerClick = { area -> mapViewModel.selectArea(area.id) },
        focusAreaId = uiState.selectedAreaId,
        modifier = modifier.fillMaxSize(),
    )
}
