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
 * Picks the document for [type]. It is @Composable on purpose: when the TR_ texts move to
 * strings.xml they become stringResource(...) calls, which need a composable context.
 */
@Composable
private fun legalDocument(type: String): LegalDocument = when (type) {
    Routes.LegalType.PRIVACY -> privacyDocument()
    Routes.LegalType.LICENSE -> licenseDocument()
    else -> termsDocument()
}

// TODO(phase F): provisional texts. Review them with the team before the release build.
// Each TR_ text is a single literal (no "+" concatenation) so the grep finds it whole.

@Composable
private fun termsDocument() = LegalDocument(
    title = "TR_Términos y condiciones",
    lastUpdated = "TR_Última actualización: diciembre de 2026",
    sections = listOf(
        LegalSection(
            heading = "TR_1. Aceptación",
            body = "TR_Al usar MapITA aceptas estos términos. Si no estás de acuerdo con ellos, no uses la app.",
        ),
        LegalSection(
            heading = "TR_2. Propósito de la app",
            body = "TR_MapITA es un proyecto académico desarrollado por estudiantes del Instituto Tecnológico de Aguascalientes para ayudar a orientarse dentro del campus. No es una app oficial del instituto.",
        ),
        LegalSection(
            heading = "TR_3. Cuentas y acceso",
            body = "TR_Las cuentas son para alumnos y docentes con un correo institucional verificado. Eres responsable de mantener tu contraseña en secreto. Los visitantes entran con un pase QR temporal que deja de funcionar cuando vence o se desactiva.",
        ),
        LegalSection(
            heading = "TR_4. Reseñas",
            body = "TR_Las reseñas deben ser respetuosas y estar relacionadas con el área que describen. No publiques datos personales, insultos ni contenido ofensivo. El equipo puede eliminar las reseñas que no cumplan estas reglas.",
        ),
        LegalSection(
            heading = "TR_5. Exactitud de la información",
            body = "TR_El mapa, las rutas y la información de las áreas son orientativos y pueden no reflejar cambios recientes en el campus, como obras o accesos cerrados. Sigue siempre las indicaciones del personal y la señalización del instituto.",
        ),
        LegalSection(
            heading = "TR_6. Limitación de responsabilidad",
            body = "TR_La app se ofrece tal como está, sin garantías de disponibilidad ni de funcionamiento continuo. El equipo no se hace responsable de retrasos, extravíos ni otros inconvenientes derivados de su uso.",
        ),
        LegalSection(
            heading = "TR_7. Cambios",
            body = "TR_Estos términos pueden cambiar. La fecha de la última actualización aparece al inicio de esta pantalla.",
        ),
        LegalSection(
            heading = "TR_8. Contacto",
            body = "TR_Si tienes dudas sobre estos términos, escríbenos desde la sección Contacto de tu perfil.",
        ),
    ),
)

@Composable
private fun privacyDocument() = LegalDocument(
    title = "TR_Aviso de privacidad",
    lastUpdated = "TR_Última actualización: diciembre de 2026",
    sections = listOf(
        LegalSection(
            heading = "TR_1. Datos que recopilamos",
            body = "TR_Alumnos y docentes: nombre y correo institucional. Visitantes: un identificador anónimo y el pase QR que usaron. Además, las clases que agregas a tu horario y las reseñas que publicas.",
        ),
        LegalSection(
            heading = "TR_2. Datos que no recopilamos",
            body = "TR_MapITA no usa tu ubicación ni la cámara: el código QR se lee con el escáner de Google y la app solo recibe su contenido.",
        ),
        LegalSection(
            heading = "TR_3. Para qué los usamos",
            body = "TR_Para iniciar sesión, mostrar tu horario, publicar tus reseñas con tu autoría y controlar la vigencia de los pases de visitante. No vendemos ni compartimos tus datos con fines comerciales.",
        ),
        LegalSection(
            heading = "TR_4. Dónde se guardan",
            body = "TR_Los datos se guardan en Firebase, un servicio de Google, y están protegidos con reglas de seguridad para que cada persona solo pueda modificar su propia información. La app también usa Google Analytics for Firebase, que registra datos de uso de la app y del dispositivo.",
        ),
        LegalSection(
            heading = "TR_5. Preferencias en tu dispositivo",
            body = "TR_El tema y el idioma que eliges se guardan solo en tu teléfono.",
        ),
        LegalSection(
            heading = "TR_6. Cuánto tiempo los conservamos",
            body = "TR_Los datos de los visitantes y su cuenta anónima se eliminan cuando el pase vence. Los datos de alumnos y docentes se conservan mientras su cuenta exista.",
        ),
        LegalSection(
            heading = "TR_7. Tus derechos",
            body = "TR_Puedes editar o eliminar tus clases y reseñas en cualquier momento. Para pedir que eliminemos tu cuenta y tus datos, escríbenos desde la sección Contacto de tu perfil.",
        ),
    ),
)

@Composable
private fun licenseDocument() = LegalDocument(
    title = "TR_Licencias",
    lastUpdated = "TR_Última actualización: diciembre de 2026",
    sections = listOf(
        LegalSection(
            heading = "MapITA",
            body = "TR_© 2026 Equipo MapITA. Proyecto académico del Instituto Tecnológico de Aguascalientes. Todos los derechos reservados.",
        ),
        LegalSection(
            heading = "TR_Software de terceros",
            body = "TR_MapITA usa las siguientes bibliotecas. Cada una conserva su propia licencia.",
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
            body = "TR_Apache License 2.0. Algunos componentes, como Analytics, se distribuyen bajo los términos de Google.",
        ),
        LegalSection(
            heading = "Google Play services (code scanner)",
            body = "Android Software Development Kit License",
        ),
        LegalSection(
            heading = "TR_Texto de las licencias",
            body = "TR_Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0\nAndroid SDK License: https://developer.android.com/studio/terms",
        ),
    ),
)
