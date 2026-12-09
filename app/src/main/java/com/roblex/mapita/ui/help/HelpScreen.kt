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
        topBar = { TopBar(title = "TR_Ayuda", onBack = onBack) },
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
 * FAQ content. It is @Composable on purpose: when the TR_ texts move to strings.xml
 * they become stringResource(...) calls, which need a composable context.
 * Each TR_ text is a single literal (no "+" concatenation) so the grep finds it whole.
 */
@Composable
private fun faqSections(): List<FaqSection> = listOf(
    FaqSection(
        title = "TR_Cuenta y acceso",
        entries = listOf(
            FaqEntry(
                question = "TR_¿Qué es MapITA?",
                answer = "TR_MapITA te ayuda a orientarte dentro del Instituto Tecnológico de Aguascalientes: consulta el mapa del campus, la información de cada área, rutas entre dos puntos y tu horario de clases.",
            ),
            FaqEntry(
                question = "TR_¿Quién puede usar MapITA?",
                answer = "TR_Alumnos y docentes con un correo institucional @aguascalientes.tecnm.mx. Las personas externas pueden entrar como visitantes con un código QR que les da el instituto.",
            ),
            FaqEntry(
                question = "TR_¿Cómo creo mi cuenta?",
                answer = "TR_En la pantalla de inicio de sesión, elige crear una cuenta y usa tu correo institucional. Te enviaremos un enlace de verificación; abre ese enlace y vuelve a la app para continuar.",
            ),
            FaqEntry(
                question = "TR_No me llegó el correo de verificación",
                answer = "TR_Revisa la carpeta de spam o correo no deseado. Si no aparece, solicita un nuevo correo desde la pantalla de verificación.",
            ),
            FaqEntry(
                question = "TR_Olvidé mi contraseña",
                answer = "TR_En la pantalla de inicio de sesión, elige restablecer la contraseña y escribe tu correo institucional. Recibirás un enlace para crear una nueva.",
            ),
            FaqEntry(
                question = "TR_¿Cómo entro como visitante?",
                answer = "TR_En la pantalla de inicio de sesión, escanea el código QR que te dio el instituto. El pase es temporal: cuando vence, la app te regresa al inicio de sesión.",
            ),
            FaqEntry(
                question = "TR_¿Qué puedo hacer como visitante?",
                answer = "TR_Puedes ver el mapa, la información y las reseñas de cada área, y trazar rutas. El horario y la opción de escribir reseñas son solo para alumnos y docentes.",
            ),
        ),
    ),
    FaqSection(
        title = "TR_Mapa y rutas",
        entries = listOf(
            FaqEntry(
                question = "TR_¿Cómo encuentro un área?",
                answer = "TR_En el mapa, usa la búsqueda o los filtros, o toca un marcador para ver la información del área.",
            ),
            FaqEntry(
                question = "TR_¿Cómo llego a un lugar?",
                answer = "TR_Abre el área y elige cómo llegar. Después selecciona tu punto de partida y la app dibujará la ruta en el mapa.",
            ),
            FaqEntry(
                question = "TR_¿MapITA usa mi ubicación?",
                answer = "TR_No. La app no usa GPS; tú eliges el punto de partida de cada ruta.",
            ),
            FaqEntry(
                question = "TR_¿Cómo escribo una reseña?",
                answer = "TR_Abre un área y agrega tu reseña con una calificación y un comentario. Después puedes editarla o eliminarla.",
            ),
        ),
    ),
    FaqSection(
        title = "TR_Horario",
        entries = listOf(
            FaqEntry(
                question = "TR_¿Cómo agrego mis clases?",
                answer = "TR_En la pestaña Horario, agrega una clase con su materia, día, hora y salón. Para editarla o eliminarla, ábrela desde tu horario.",
            ),
            FaqEntry(
                question = "TR_¿Cómo llego al salón de una clase?",
                answer = "TR_Abre la clase y elige ir al salón. La app abrirá la ruta con ese salón como destino.",
            ),
        ),
    ),
    FaqSection(
        title = "TR_Configuración y soporte",
        entries = listOf(
            FaqEntry(
                question = "TR_¿Cómo cambio el idioma o el tema?",
                answer = "TR_Ve a Perfil y abre Configuración. Puedes elegir español, inglés o portugués, y tema claro u oscuro.",
            ),
            FaqEntry(
                question = "TR_¿Cómo cambio mi contraseña?",
                answer = "TR_Ve a Perfil y elige cambiar contraseña. Por seguridad, primero tendrás que escribir tu contraseña actual.",
            ),
            FaqEntry(
                question = "TR_¿Cómo reporto un problema?",
                answer = "TR_Ve a Perfil y abre Contacto. Puedes escribirnos por correo, WhatsApp o SMS.",
            ),
        ),
    ),
)
