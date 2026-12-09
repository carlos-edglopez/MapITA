package com.roblex.mapita.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.roblex.mapita.R
import com.roblex.mapita.ui.theme.MapITATheme
import com.roblex.mapita.util.AuthMessage

/**
 * Common layout for the authentication screens: optional back button, title, subtitle and a
 * scrollable column limited to 480dp wide (readable in landscape and on tablets).
 * imePadding keeps the focused field visible above the keyboard.
 */
@Composable
fun AuthLayout(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (onBack != null) {
            TopBar(title = "", onBack = onBack)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                content()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AuthLayoutPreview() {
    MapITATheme {
        AuthLayout(
            title = stringResource(R.string.sign_in),
            subtitle = stringResource(R.string.preview_email_subtitle),
            onBack = {},
        ) {
            EmailField(value = "", onValueChange = {})
            PasswordField(value = "secret", onValueChange = {})
            AuthMessageText(message = AuthMessage.WRONG_CREDENTIALS, modifier = Modifier.fillMaxWidth())
            LoadingButton(text = stringResource(R.string.enter), onClick = {}, loading = false, modifier = Modifier.fillMaxWidth())
            LoadingButton(text = stringResource(R.string.enter), onClick = {}, loading = true, modifier = Modifier.fillMaxWidth())
        }
    }
}
