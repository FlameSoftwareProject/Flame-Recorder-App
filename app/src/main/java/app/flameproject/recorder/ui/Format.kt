package app.flameproject.recorder.ui

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Formats a byte count with a binary unit suffix.
 */
fun formatSizeBytes(bytes: Long): String {
    val value = bytes.coerceAtLeast(0L).toDouble()
    return when {
        value < 1024.0 -> "$bytes B"
        value < 1024.0 * 1024.0 -> "%.1f KB".format(Locale.US, value / 1024.0)
        value < 1024.0 * 1024.0 * 1024.0 -> "%.1f MB".format(Locale.US, value / (1024.0 * 1024.0))
        else -> "%.2f GB".format(Locale.US, value / (1024.0 * 1024.0 * 1024.0))
    }
}

/**
 * Formats a timestamp with medium date and short time in the supplied locale.
 */
fun formatDateTime(millis: Long, locale: Locale): String {
    if (millis <= 0L) return ""
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
        .format(Date(millis))
}

/**
 * Formats a timestamp with medium date and short time in the default locale.
 */
fun formatDateTimeDefault(millis: Long): String = formatDateTime(millis, Locale.getDefault())

/**
 * Formats a timestamp as yyyy-MM-dd HH:mm in the supplied locale.
 */
fun formatDateShort(millis: Long, locale: Locale): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd HH:mm", locale).format(Date(millis))
}
