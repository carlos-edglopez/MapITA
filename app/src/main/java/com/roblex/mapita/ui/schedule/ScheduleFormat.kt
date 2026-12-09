package com.roblex.mapita.ui.schedule

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.roblex.mapita.R
import java.time.DayOfWeek
import java.util.Locale

/** Days of the weekly view and of the day selector, from Sunday to Saturday. */
val weekDays: List<DayOfWeek> = listOf(
    DayOfWeek.SUNDAY,
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY,
)

/** Latest end time of a class (23:59): the time picker cannot pick 24:00. */
const val LAST_MINUTE_OF_DAY = 23 * 60 + 59

/** 24-hour clock, e.g. 450 -> "07:30". Locale.ROOT keeps Western digits on every device. */
fun formatTime(minutes: Int): String =
    String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)

/** e.g. "07:00 – 09:00". */
fun formatTimeRange(startMinutes: Int, endMinutes: Int): String =
    "${formatTime(startMinutes)} – ${formatTime(endMinutes)}"

/**
 * Short day name for the weekly grid header and the day selector.
 * @Composable on purpose: because the translations live in strings.xml they become stringResource(...).
 */
@Composable
fun dayShortLabel(day: DayOfWeek): String = when (day) {
    DayOfWeek.SUNDAY -> stringResource(R.string.mapita_text_138)
    DayOfWeek.MONDAY -> stringResource(R.string.mapita_text_139)
    DayOfWeek.TUESDAY -> stringResource(R.string.mapita_text_140)
    DayOfWeek.WEDNESDAY -> stringResource(R.string.mapita_text_141)
    DayOfWeek.THURSDAY -> stringResource(R.string.mapita_text_142)
    DayOfWeek.FRIDAY -> stringResource(R.string.mapita_text_143)
    DayOfWeek.SATURDAY -> stringResource(R.string.mapita_text_144)
}

/** Full day name (class detail and accessibility). */
@Composable
fun dayLongLabel(day: DayOfWeek): String = when (day) {
    DayOfWeek.SUNDAY -> stringResource(R.string.mapita_text_145)
    DayOfWeek.MONDAY -> stringResource(R.string.mapita_text_146)
    DayOfWeek.TUESDAY -> stringResource(R.string.mapita_text_147)
    DayOfWeek.WEDNESDAY -> stringResource(R.string.mapita_text_148)
    DayOfWeek.THURSDAY -> stringResource(R.string.mapita_text_149)
    DayOfWeek.FRIDAY -> stringResource(R.string.mapita_text_150)
    DayOfWeek.SATURDAY -> stringResource(R.string.mapita_text_151)
}

/** Selected days in week order, e.g. "Lunes, Miércoles, Viernes". */
@Composable
fun daysLabel(days: Set<DayOfWeek>): String =
    weekDays.filter { it in days }
        .map { dayLongLabel(it) }
        .joinToString(", ")
