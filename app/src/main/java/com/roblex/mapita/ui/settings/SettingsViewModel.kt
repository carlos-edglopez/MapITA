package com.roblex.mapita.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.roblex.mapita.data.model.AppLanguage
import com.roblex.mapita.data.model.ThemeMode
import com.roblex.mapita.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Settings are local and read synchronously, so there is no loading, empty or error state:
 * the values are always available.
 */
data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
)

/**
 * AndroidViewModel because the repository needs a Context. The default factory of viewModel()
 * already creates it with the Application, so no custom factory is needed.
 *
 * Changing the theme or the language recreates the activity. This ViewModel survives that,
 * so the screen keeps its state.
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)

    private val _uiState = MutableStateFlow(readSettings())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    /**
     * Reads the values again. The screen calls it on resume because, on Android 13+, the user
     * can also change the app language from the system settings while this screen is open.
     */
    fun refresh() {
        _uiState.value = readSettings()
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        if (mode == _uiState.value.themeMode) return
        _uiState.update { it.copy(themeMode = mode) }
        repository.setThemeMode(mode)
    }

    fun onLanguageSelected(language: AppLanguage) {
        if (language == _uiState.value.language) return
        _uiState.update { it.copy(language = language) }
        repository.setLanguage(language)
    }

    private fun readSettings() = SettingsUiState(
        themeMode = repository.themeMode,
        language = repository.language,
    )
}
