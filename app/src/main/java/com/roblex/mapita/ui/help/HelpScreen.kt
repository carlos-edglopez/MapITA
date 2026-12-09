package com.roblex.mapita.ui.help

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.roblex.mapita.R
import com.roblex.mapita.ui.components.TopBar

private data class FaqEntry(
    val question: String,
    val answer: String,
)

private data class FaqSection(
    val title: String,
    val entries: List<FaqEntry>,
)

@Composable
fun HelpScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sections = faqSections()

    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.mapita_text_081), onBack = onBack) },
        // MapItaApp already applies the system bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            sections.forEachIndexed { sectionIndex, section ->
                item(key = "section-$sectionIndex") {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = if (sectionIndex > 0) 16.dp else 0.dp),
                    )
                }
                itemsIndexed(
                    items = section.entries,
                    // Stable keys keep each card's expanded state while scrolling.
                    key = { index, _ -> "faq-$sectionIndex-$index" },
                ) { _, entry ->
                    FaqCard(entry)
                }
            }
        }
    }
}

/** Question card that expands to show its answer. The state survives rotation. */
@Composable
private fun FaqCard(
    entry: FaqEntry,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "faqArrowRotation",
    )

    Card(
        onClick = { expanded = !expanded },
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.question,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = painterResource(R.drawable.ic_expand_more),
                    // The whole card is the button; the question already describes it.
                    contentDescription = null,
                    modifier = Modifier.rotate(arrowRotation),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Text(
                    text = entry.answer,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/**
 * FAQ content. It is @Composable on purpose: because the translations live in strings.xml
 * they become stringResource(...) calls, which need a composable context.
 * Texts are localized through resources.
 */
@Composable
private fun faqSections(): List<FaqSection> = listOf(
    FaqSection(
        title = stringResource(R.string.mapita_text_082),
        entries = listOf(
            FaqEntry(
                question = stringResource(R.string.mapita_text_083),
                answer = stringResource(R.string.mapita_text_084),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_085),
                answer = stringResource(R.string.mapita_text_086),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_087),
                answer = stringResource(R.string.mapita_text_088),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_089),
                answer = stringResource(R.string.mapita_text_090),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_091),
                answer = stringResource(R.string.mapita_text_092),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_093),
                answer = stringResource(R.string.mapita_text_094),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_095),
                answer = stringResource(R.string.mapita_text_096),
            ),
        ),
    ),
    FaqSection(
        title = stringResource(R.string.mapita_text_097),
        entries = listOf(
            FaqEntry(
                question = stringResource(R.string.mapita_text_098),
                answer = stringResource(R.string.mapita_text_099),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_100),
                answer = stringResource(R.string.mapita_text_101),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_102),
                answer = stringResource(R.string.mapita_text_103),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_104),
                answer = stringResource(R.string.mapita_text_105),
            ),
        ),
    ),
    FaqSection(
        title = stringResource(R.string.mapita_text_106),
        entries = listOf(
            FaqEntry(
                question = stringResource(R.string.mapita_text_107),
                answer = stringResource(R.string.mapita_text_108),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_109),
                answer = stringResource(R.string.mapita_text_110),
            ),
        ),
    ),
    FaqSection(
        title = stringResource(R.string.mapita_text_111),
        entries = listOf(
            FaqEntry(
                question = stringResource(R.string.mapita_text_112),
                answer = stringResource(R.string.mapita_text_113),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_114),
                answer = stringResource(R.string.mapita_text_115),
            ),
            FaqEntry(
                question = stringResource(R.string.mapita_text_116),
                answer = stringResource(R.string.mapita_text_117),
            ),
        ),
    ),
)
