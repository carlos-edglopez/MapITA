package com.roblex.mapita.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.data.model.AppLanguage
import com.roblex.mapita.data.model.ThemeMode
import com.roblex.mapita.ui.components.TopBar

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    settingsViewModel: SettingsViewModel = viewModel(),
) {
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    // On Android 13+ the language can also change from the system settings while this screen is open.
    LifecycleResumeEffect(settingsViewModel) {
        settingsViewModel.refresh()
        onPauseOrDispose { }
    }

    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.mapita_text_075), onBack = onBack) },
        // MapItaApp already applies the system bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        SettingsContent(
            uiState = uiState,
            onThemeModeSelected = settingsViewModel::onThemeModeSelected,
            onLanguageSelected = settingsViewModel::onLanguageSelected,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

/** Stateless content: receives the state and reports the user's choices. */
@Composable
private fun SettingsContent(
    uiState: SettingsUiState,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            // Scroll keeps every option reachable in landscape.
            .verticalScroll(rememberScrollState()),
    ) {
        RadioSection(
            title = stringResource(R.string.mapita_text_076),
            options = ThemeMode.entries,
            selected = uiState.themeMode,
            label = { it.label() },
            onSelected = onThemeModeSelected,
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        RadioSection(
            title = stringResource(R.string.mapita_text_077),
            options = AppLanguage.entries,
            selected = uiState.language,
            label = { it.label() },
            onSelected = onLanguageSelected,
        )
    }
}

/** Titled group of single-choice options. The whole row is clickable, not just the radio button. */
@Composable
private fun <T> RadioSection(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelected: (T) -> Unit,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
    // selectableGroup lets TalkBack announce the options as one group ("1 of 3").
    Column(modifier = Modifier.selectableGroup()) {
        options.forEach { option ->
            val isSelected = option == selected
            ListItem(
                headlineContent = { Text(label(option)) },
                leadingContent = {
                    // onClick = null: the row handles the click, so it is announced only once.
                    RadioButton(selected = isSelected, onClick = null)
                },
                modifier = Modifier.selectable(
                    selected = isSelected,
                    onClick = { onSelected(option) },
                    role = Role.RadioButton,
                ),
            )
        }
    }
}

@Composable
private fun ThemeMode.label(): String = when (this) {
    ThemeMode.SYSTEM -> stringResource(R.string.mapita_text_078)
    ThemeMode.LIGHT -> stringResource(R.string.mapita_text_079)
    ThemeMode.DARK -> stringResource(R.string.mapita_text_080)
}

/**
 * Each language is shown in its own name (not translated), so users can find theirs
 * even if the app is currently in a language they do not read.
 */
@Composable
private fun AppLanguage.label(): String = when (this) {
    AppLanguage.SYSTEM -> stringResource(R.string.mapita_text_078)
    AppLanguage.SPANISH -> "Español"
    AppLanguage.ENGLISH -> "English"
    AppLanguage.PORTUGUESE -> "Português"
}
