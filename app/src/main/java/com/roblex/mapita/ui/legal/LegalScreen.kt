package com.roblex.mapita.ui.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roblex.mapita.ui.components.TopBar
import com.roblex.mapita.util.Routes

private data class LegalSection(
    val heading: String,
    val body: String,
)

private data class LegalDocument(
    val title: String,
    val lastUpdated: String,
    val sections: List<LegalSection>,
)

/** [type] is one of Routes.LegalType (terms, privacy, license). Unknown values show the terms. */
@Composable
fun LegalScreen(
    type: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val document = legalDocument(type)

    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = document.title, onBack = onBack) },
        // MapItaApp already applies the system bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        // Lets the user select and copy the text.
        SelectionContainer {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = document.lastUpdated,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                document.sections.forEach { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = section.heading, style = MaterialTheme.typography.titleMedium)
                        Text(text = section.body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/**
 * Picks the document for [type]. It is @Composable on purpose: when the translated texts use
 * strings.xml they become stringResource(...) calls, which need a composable context.
 */
@Composable
private fun legalDocument(type: String): LegalDocument = when (type) {
    Routes.LegalType.PRIVACY -> privacyDocument()
    Routes.LegalType.LICENSE -> licenseDocument()
    else -> termsDocument()
}

// TODO(phase F): provisional texts. Review them with the team before the release build.
// Texts are localized through resources.

@Composable
private fun termsDocument() = LegalDocument(
    title = stringResource(R.string.mapita_text_210),
    lastUpdated = stringResource(R.string.mapita_text_244),
    sections = listOf(
        LegalSection(
            heading = stringResource(R.string.mapita_text_245),
            body = stringResource(R.string.mapita_text_246),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_247),
            body = stringResource(R.string.mapita_text_248),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_249),
            body = stringResource(R.string.mapita_text_250),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_251),
            body = stringResource(R.string.mapita_text_252),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_253),
            body = stringResource(R.string.mapita_text_254),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_255),
            body = stringResource(R.string.mapita_text_256),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_257),
            body = stringResource(R.string.mapita_text_258),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_259),
            body = stringResource(R.string.mapita_text_260),
        ),
    ),
)

@Composable
private fun privacyDocument() = LegalDocument(
    title = stringResource(R.string.mapita_text_211),
    lastUpdated = stringResource(R.string.mapita_text_244),
    sections = listOf(
        LegalSection(
            heading = stringResource(R.string.mapita_text_261),
            body = stringResource(R.string.mapita_text_262),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_263),
            body = stringResource(R.string.mapita_text_264),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_265),
            body = stringResource(R.string.mapita_text_266),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_267),
            body = stringResource(R.string.mapita_text_268),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_269),
            body = stringResource(R.string.mapita_text_270),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_271),
            body = stringResource(R.string.mapita_text_272),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_273),
            body = stringResource(R.string.mapita_text_274),
        ),
    ),
)

@Composable
private fun licenseDocument() = LegalDocument(
    title = stringResource(R.string.mapita_text_212),
    lastUpdated = stringResource(R.string.mapita_text_244),
    sections = listOf(
        LegalSection(
            heading = "MapITA",
            body = stringResource(R.string.mapita_text_275),
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_276),
            body = stringResource(R.string.mapita_text_277),
        ),
        LegalSection(
            heading = "Android Jetpack (AndroidX, Compose, Navigation, Lifecycle)",
            body = "Apache License 2.0",
        ),
        LegalSection(
            heading = "Kotlin, kotlinx.coroutines",
            body = "Apache License 2.0",
        ),
        LegalSection(
            heading = "Material Icons",
            body = "Apache License 2.0",
        ),
        LegalSection(
            heading = "Firebase Android SDK (Auth, Firestore, Analytics)",
            body = stringResource(R.string.mapita_text_278),
        ),
        LegalSection(
            heading = "Google Play services (code scanner)",
            body = "Android Software Development Kit License",
        ),
        LegalSection(
            heading = stringResource(R.string.mapita_text_279),
            body = stringResource(R.string.mapita_text_280),
        ),
    ),
)
