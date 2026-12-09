package com.roblex.mapita.ui.contact

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.roblex.mapita.R
import com.roblex.mapita.ui.components.TopBar
import kotlinx.coroutines.launch

/** Contact data. Contact data are not user-facing text. */
private object ContactInfo {
    // Instituto Tecnológico de Aguascalientes
    const val ITA_PHONE = "+524499105002"
    const val ITA_PHONE_DISPLAY = "449 910 5002"
    const val ITA_WEBSITE = "https://aguascalientes.tecnm.mx"
    const val ITA_ADDRESS =
        "Av. Adolfo López Mateos Ote. 1801, Bona Gens, 20256 Aguascalientes, Ags."

    // MapITA support (development team)
    const val SUPPORT_EMAIL = "roma69343@gmail.com"
    const val SUPPORT_PHONE = "+524493438195"
    const val SUPPORT_PHONE_DISPLAY = "449 343 8195"
    const val SUPPORT_WHATSAPP_URL = "https://wa.me/524493438195"
}

private data class ContactItem(
    @DrawableRes val iconRes: Int,
    val title: String,
    val detail: String,
    val intent: Intent,
)

private data class ContactSection(
    val title: String,
    val items: List<ContactItem>,
)

@Composable
fun ContactScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val noAppMessage = stringResource(R.string.mapita_text_233)
    val sections = contactSections()

    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.mapita_text_208), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // MapItaApp already applies the system bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                // Scroll keeps every option reachable in landscape.
                .verticalScroll(rememberScrollState()),
        ) {
            sections.forEachIndexed { index, section ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )

                section.items.forEach { item ->
                    ListItem(
                        headlineContent = { Text(item.title) },
                        supportingContent = { Text(item.detail) },
                        leadingContent = {
                            // The headline already describes the icon (accessibility).
                            Icon(painterResource(item.iconRes), contentDescription = null)
                        },
                        modifier = Modifier.clickable {
                            if (!context.tryStartActivity(item.intent)) {
                                scope.launch { snackbarHostState.showSnackbar(noAppMessage) }
                            }
                        },
                    )
                }
            }
        }
    }
}

/**
 * Builds the contact options. It is @Composable on purpose: when the translated texts use
 * strings.xml they become stringResource(...) calls, which need a composable context.
 */
@Composable
private fun contactSections(): List<ContactSection> = listOf(
    ContactSection(
        title = stringResource(R.string.mapita_text_234),
        items = listOf(
            ContactItem(
                iconRes = R.drawable.ic_phone,
                title = stringResource(R.string.mapita_text_235),
                detail = ContactInfo.ITA_PHONE_DISPLAY,
                // ACTION_DIAL opens the dialer with the number; no CALL_PHONE permission needed.
                intent = Intent(Intent.ACTION_DIAL, "tel:${ContactInfo.ITA_PHONE}".toUri()),
            ),
            ContactItem(
                iconRes = R.drawable.ic_open_in_new,
                title = stringResource(R.string.mapita_text_236),
                detail = ContactInfo.ITA_WEBSITE.removePrefix("https://"),
                intent = Intent(Intent.ACTION_VIEW, ContactInfo.ITA_WEBSITE.toUri()),
            ),
            ContactItem(
                iconRes = R.drawable.ic_place,
                title = stringResource(R.string.mapita_text_237),
                detail = ContactInfo.ITA_ADDRESS,
                intent = Intent(
                    Intent.ACTION_VIEW,
                    "geo:0,0?q=${Uri.encode(ContactInfo.ITA_ADDRESS)}".toUri(),
                ),
            ),
        ),
    ),
    ContactSection(
        title = stringResource(R.string.mapita_text_238),
        items = listOf(
            ContactItem(
                iconRes = R.drawable.ic_email,
                title = stringResource(R.string.mapita_text_239),
                detail = ContactInfo.SUPPORT_EMAIL,
                // "mailto:" limits the chooser to email apps.
                intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(ContactInfo.SUPPORT_EMAIL))
                    putExtra(Intent.EXTRA_SUBJECT, stringResource(R.string.mapita_text_240))
                },
            ),
            ContactItem(
                iconRes = R.drawable.ic_chat,
                title = "WhatsApp", // Brand name: same in every language.
                detail = ContactInfo.SUPPORT_PHONE_DISPLAY,
                // wa.me opens WhatsApp if installed, otherwise the browser.
                intent = Intent(Intent.ACTION_VIEW, ContactInfo.SUPPORT_WHATSAPP_URL.toUri()),
            ),
            ContactItem(
                iconRes = R.drawable.ic_sms,
                title = stringResource(R.string.mapita_text_241),
                detail = ContactInfo.SUPPORT_PHONE_DISPLAY,
                intent = Intent(Intent.ACTION_SENDTO, "smsto:${ContactInfo.SUPPORT_PHONE}".toUri()),
            ),
        ),
    ),
)

/** Starts [intent] and returns false if no installed app can handle it (instead of crashing). */
private fun Context.tryStartActivity(intent: Intent): Boolean =
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
