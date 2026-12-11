package com.bogarabbad.finapp.ui.movimientos

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun hoyIso(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

internal fun horaAhora(): String {
    return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
}

internal fun horaFromCreadoEn(creadoEn: String?): String {
    val raw = creadoEn?.trim().orEmpty()
    if (raw.length >= 19) return raw.substring(11, 19)
    if (raw.length >= 16) return raw.substring(11, 16) + ":00"
    return "12:00:00"
}

internal fun filterHora(value: String): String {
    return value.filter { it.isDigit() || it == ':' }.take(8)
}

internal fun horaIsValid(hora: String): Boolean {
    val parts = hora.trim().split(':')
    if (parts.size !in 2..3) return false
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return false
    val m = parts.getOrNull(1)?.toIntOrNull() ?: return false
    val s = if (parts.size == 3) parts[2].toIntOrNull() ?: return false else 0
    return h in 0..23 && m in 0..59 && s in 0..59
}

internal fun normalizeHora(hora: String): String {
    val parts = hora.trim().split(':')
    val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
    val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val s = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    return "%02d:%02d:%02d".format(h, m, s)
}

internal fun formatMontoField(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
