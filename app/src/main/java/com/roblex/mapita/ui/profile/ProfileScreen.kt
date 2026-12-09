package com.roblex.mapita.ui.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R

// Placeholder (phase E): replace with the real screen and its ViewModel in your branch.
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
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = stringResource(R.string.nav_profile))
    }
}
