package com.roblex.mapita.ui.profile

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roblex.mapita.R
import com.roblex.mapita.data.model.UserRole
import com.roblex.mapita.ui.components.AuthMessageText
import com.roblex.mapita.ui.components.TopBar
import com.roblex.mapita.util.Routes

// [onOpenLegal] receives one of Routes.LegalType.
@Composable
fun ProfileScreen(
    onChangePassword: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenLegal: (type: String) -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    profileViewModel: ProfileViewModel = viewModel(),
) {
    val uiState by profileViewModel.uiState.collectAsStateWithLifecycle()
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    // Navigate once the session ends (always the latest callback, even after recomposition).
    val currentOnSignedOut by rememberUpdatedState(onSignedOut)
    LaunchedEffect(uiState.isSignedOut) {
        if (uiState.isSignedOut) currentOnSignedOut()
    }

    Scaffold(
        modifier = modifier,
        // Top-level screen (bottom bar): no back button.
        topBar = { TopBar(title = stringResource(R.string.mapita_text_207)) },
        // MapItaApp already applies the system bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        ProfileContent(
            uiState = uiState,
            onRetry = profileViewModel::load,
            onChangePassword = onChangePassword,
            onOpenSettings = onOpenSettings,
            onOpenContact = onOpenContact,
            onOpenHelp = onOpenHelp,
            onOpenLegal = onOpenLegal,
            onSignOutClick = { showSignOutDialog = true },
            modifier = Modifier.padding(innerPadding),
        )
    }

    if (showSignOutDialog) {
        SignOutDialog(
            isVisitor = uiState.role == UserRole.VISITOR,
            onConfirm = {
                showSignOutDialog = false
                profileViewModel.signOut()
            },
            onDismiss = { showSignOutDialog = false },
        )
    }
}

/** Stateless content: receives the state and reports the user's actions. */
@Composable
private fun ProfileContent(
    uiState: ProfileUiState,
    onRetry: () -> Unit,
    onChangePassword: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenLegal: (type: String) -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isVisitor = uiState.role == UserRole.VISITOR

    Column(
        modifier = modifier
            .fillMaxSize()
            // Scroll keeps every option reachable in landscape.
            .verticalScroll(rememberScrollState()),
    ) {
        // Header: loading, error (visitor pass) or the user's data.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator()
                uiState.error != null -> HeaderError(uiState, onRetry)
                isVisitor -> VisitorHeader(uiState)
                else -> MemberHeader(uiState)
            }
        }

        HorizontalDivider()

        // Account (members only: visitors have no password)
        if (!isVisitor) {
            MenuItem(R.drawable.ic_lock, stringResource(R.string.mapita_text_199), onChangePassword)
        }
        MenuItem(R.drawable.ic_settings, stringResource(R.string.mapita_text_075), onOpenSettings)
        MenuItem(R.drawable.ic_chat, stringResource(R.string.mapita_text_208), onOpenContact)
        MenuItem(R.drawable.ic_help, stringResource(R.string.mapita_text_081), onOpenHelp)

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        Text(
            text = stringResource(R.string.mapita_text_209),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        MenuItem(R.drawable.ic_description, stringResource(R.string.mapita_text_210)) {
            onOpenLegal(Routes.LegalType.TERMS)
        }
        MenuItem(R.drawable.ic_description, stringResource(R.string.mapita_text_211)) {
            onOpenLegal(Routes.LegalType.PRIVACY)
        }
        MenuItem(R.drawable.ic_description, stringResource(R.string.mapita_text_212)) {
            onOpenLegal(Routes.LegalType.LICENSE)
        }

        // Sign out (visitors "leave": their anonymous account is deleted)
        OutlinedButton(
            onClick = onSignOutClick,
            enabled = !uiState.isSigningOut,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            if (uiState.isSigningOut) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(painterResource(R.drawable.ic_logout), contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isVisitor) stringResource(R.string.mapita_text_213) else stringResource(R.string.mapita_text_214))
            }
        }
    }
}

@Composable
private fun MemberHeader(uiState: ProfileUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Avatar(initial = (uiState.name.ifBlank { uiState.email }).firstOrNull())
        Column(modifier = Modifier.weight(1f)) {
            // An empty name (e.g. the profile update failed at registration) shows only the email.
            if (uiState.name.isNotBlank()) {
                Text(
                    text = uiState.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = uiState.email,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun VisitorHeader(uiState: ProfileUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_schedule),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column {
                Text(text = stringResource(R.string.mapita_text_215), style = MaterialTheme.typography.titleLarge)
                if (uiState.passName.isNotBlank()) {
                    Text(text = uiState.passName, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    text = stringResource(R.string.mapita_text_216, formatRemaining(uiState.remainingMillis)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HeaderError(uiState: ProfileUiState, onRetry: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AuthMessageText(message = uiState.error)
        OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.mapita_text_126)) }
    }
}

/** Circle with the first letter of the name (or email). */
@Composable
private fun Avatar(initial: Char?) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(56.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (initial != null) {
                Text(
                    text = initial.uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                Icon(painterResource(R.drawable.ic_person), contentDescription = null)
            }
        }
    }
}

@Composable
private fun MenuItem(
    @DrawableRes iconRes: Int,
    title: String,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        // The title already describes the icons (accessibility).
        leadingContent = { Icon(painterResource(iconRes), contentDescription = null) },
        trailingContent = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun SignOutDialog(
    isVisitor: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isVisitor) stringResource(R.string.mapita_text_217) else stringResource(R.string.mapita_text_218)) },
        text = {
            Text(
                if (isVisitor) {
                    stringResource(R.string.mapita_text_219)
                } else {
                    stringResource(R.string.mapita_text_220)
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(if (isVisitor) stringResource(R.string.mapita_text_213) else stringResource(R.string.mapita_text_214))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.mapita_text_119)) }
        },
    )
}

/**
 * "1 h 05 min" when an hour or more is left, otherwise "4 min 09 s".
 * Not translated: h, min and s are the same in Spanish, English and Portuguese.
 */
private fun formatRemaining(millis: Long): String {
    val totalSeconds = millis / 1_000
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    fun Long.twoDigits() = toString().padStart(2, '0')
    return if (hours > 0) "$hours h ${minutes.twoDigits()} min" else "$minutes min ${seconds.twoDigits()} s"
}
