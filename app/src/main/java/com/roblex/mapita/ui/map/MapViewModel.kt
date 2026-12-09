package com.roblex.mapita.ui.map

import androidx.lifecycle.ViewModel
import com.roblex.mapita.data.model.Area
import com.roblex.mapita.data.repository.AreaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MapUiState(
    val areas: List<Area> = emptyList(),
    val query: String = "",
    val searchResults: List<Area> = emptyList(),
    val selectedAreaId: String? = null,
) {
    val isSearching: Boolean
        get() = query.isNotBlank()

    val selectedArea: Area?
        get() = areas.firstOrNull { it.id == selectedAreaId }
}

class MapViewModel(
    private val areaRepository: AreaRepository = AreaRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState(areas = areaRepository.getAreas()))
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    /** Typing in the search bar closes the area panel so the results are not hidden. */
    fun onQueryChange(query: String) {
        _uiState.update {
            it.copy(
                query = query,
                searchResults = areaRepository.search(query),
                selectedAreaId = if (query.isBlank()) it.selectedAreaId else null,
            )
        }
    }

    fun clearQuery() {
        _uiState.update { it.copy(query = "", searchResults = emptyList()) }
    }

    /** Selects an area (marker tap or search result) and closes the search. */
    fun selectArea(areaId: String) {
        _uiState.update { it.copy(selectedAreaId = areaId, query = "", searchResults = emptyList()) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedAreaId = null) }
    }
}
