package com.roblex.mapita.ui.area

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.ui.components.TopBar

/**
 * Full-screen area detail (opened from "See more" in the map panel).
 * Same content as the panel, plus "How to get there", which opens the route screen.
 */
@Composable
fun AreaScreen(
    areaId: String,
    onNavigateToRoute: (areaId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    areaViewModel: AreaDetailViewModel = viewModel(),
) {
    LaunchedEffect(areaId) { areaViewModel.load(areaId) }

    Column(modifier = modifier.fillMaxSize()) {
        TopBar(title = stringResource(R.string.mapita_text_281), onBack = onBack)
        AreaDetailContent(
            viewModel = areaViewModel,
            modifier = Modifier.weight(1f),
            headerActions = {
                FilledTonalButton(onClick = { onNavigateToRoute(areaId) }) {
                    Text(text = stringResource(R.string.mapita_text_282))
                }
            },
        )
    }
}
