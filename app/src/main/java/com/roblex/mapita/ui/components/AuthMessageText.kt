package com.roblex.mapita.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.roblex.mapita.R
import com.roblex.mapita.util.AuthMessage
import com.roblex.mapita.util.PasswordRules

/**
 * Text of every [AuthMessage]. Translation: replace each TR_ text with stringResource(...).
 * It is @Composable on purpose so stringResource can be used here later.
 */
@Composable
fun AuthMessage.text(): String = when (this) {
    AuthMessage.EMPTY_FIELDS -> stringResource(R.string.complete_fields)
    AuthMessage.NOT_INSTITUTIONAL_EMAIL -> stringResource(R.string.institutional_email_help)
    AuthMessage.WEAK_PASSWORD -> stringResource(R.string.password_min_length, PasswordRules.MIN_LENGTH)
    AuthMessage.PASSWORDS_DO_NOT_MATCH -> stringResource(R.string.passwords_mismatch)

    AuthMessage.WRONG_CREDENTIALS -> stringResource(R.string.wrong_credentials)
    AuthMessage.USER_DISABLED -> stringResource(R.string.user_disabled)
    AuthMessage.EMAIL_IN_USE -> stringResource(R.string.email_in_use)
    AuthMessage.RECENT_LOGIN_REQUIRED -> stringResource(R.string.recent_login_required)
    AuthMessage.TOO_MANY_REQUESTS -> stringResource(R.string.too_many_requests)
    AuthMessage.NETWORK -> stringResource(R.string.network_error)
    AuthMessage.PERMISSION_DENIED -> stringResource(R.string.permission_denied)
    AuthMessage.UNKNOWN -> stringResource(R.string.unknown_error)

    AuthMessage.INVALID_QR -> stringResource(R.string.invalid_qr)
    AuthMessage.PASS_NOT_VALID -> stringResource(R.string.invalid_pass)
    AuthMessage.SCANNER_UNAVAILABLE -> stringResource(R.string.scanner_unavailable)

    AuthMessage.VERIFICATION_EMAIL_SENT -> stringResource(R.string.verification_sent)
    AuthMessage.EMAIL_NOT_VERIFIED_YET -> stringResource(R.string.email_not_verified)
    AuthMessage.RESET_EMAIL_SENT -> stringResource(R.string.reset_email_sent)

}

/** Shows [message] in the error color, or in the primary color for confirmations. Shows nothing if null. */
@Composable
fun AuthMessageText(
    message: AuthMessage?,
    modifier: Modifier = Modifier,
) {
    if (message == null) return
    Text(
        text = message.text(),
        modifier = modifier,
        color = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}
