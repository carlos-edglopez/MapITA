package com.roblex.mapita.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.roblex.mapita.util.AuthMessage
import com.roblex.mapita.util.PasswordRules

/**
 * Text of every [AuthMessage]. Translation: replace each TR_ text with stringResource(...).
 * It is @Composable on purpose so stringResource can be used here later.
 */
@Composable
fun AuthMessage.text(): String = when (this) {
    AuthMessage.EMPTY_FIELDS -> "TR_Completa todos los campos."
    AuthMessage.NOT_INSTITUTIONAL_EMAIL -> "TR_Usa tu correo institucional (@aguascalientes.tecnm.mx)."
    AuthMessage.WEAK_PASSWORD -> "TR_La contraseña debe tener al menos ${PasswordRules.MIN_LENGTH} caracteres."
    AuthMessage.PASSWORDS_DO_NOT_MATCH -> "TR_Las contraseñas no coinciden."

    AuthMessage.WRONG_CREDENTIALS -> "TR_Correo o contraseña incorrectos."
    AuthMessage.USER_DISABLED -> "TR_Esta cuenta está deshabilitada."
    AuthMessage.EMAIL_IN_USE -> "TR_Ya existe una cuenta con este correo."
    AuthMessage.RECENT_LOGIN_REQUIRED -> "TR_Por seguridad, cierra sesión y vuelve a entrar antes de hacer este cambio."
    AuthMessage.TOO_MANY_REQUESTS -> "TR_Demasiados intentos. Espera unos minutos e intenta de nuevo."
    AuthMessage.NETWORK -> "TR_Sin conexión. Revisa tu internet e intenta de nuevo."
    AuthMessage.PERMISSION_DENIED -> "TR_No tienes permiso para realizar esta acción."
    AuthMessage.UNKNOWN -> "TR_Ocurrió un error. Intenta de nuevo."

    AuthMessage.INVALID_QR -> "TR_Este código QR no es un pase de MapITA."
    AuthMessage.PASS_NOT_VALID -> "TR_El pase no existe, ya venció o fue desactivado."
    AuthMessage.SCANNER_UNAVAILABLE -> "TR_No se pudo abrir el escáner. Verifica que Google Play Services esté actualizado."

    AuthMessage.VERIFICATION_EMAIL_SENT -> "TR_Te enviamos un correo de verificación. Revisa también la carpeta de spam."
    AuthMessage.EMAIL_NOT_VERIFIED_YET -> "TR_Tu correo aún no está verificado. Abre el enlace que te enviamos."
    AuthMessage.RESET_EMAIL_SENT -> "TR_Si existe una cuenta con ese correo, te enviamos un enlace para restablecer tu contraseña."
    AuthMessage.NOT_INSTITUTIONAL_EMAIL -> "TR_Usa tu correo institucional (@aguascalientes.tecnm.mx) o una cuenta de Gmail."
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
