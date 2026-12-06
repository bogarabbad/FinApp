package com.bogarabbad.finapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.components.osnovaConfirm
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val AppDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
    isLenient = false
    timeZone = TimeZone.getTimeZone("UTC")
}

private val DisplayDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale("es", "MX")).apply {
    isLenient = false
    timeZone = TimeZone.getTimeZone("UTC")
}

/**
 * Campo de fecha de solo lectura que abre un calendario Material3 al tocarlo.
 * El valor se maneja en formato `yyyy-MM-dd` (compatible con filtros SQL).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowClear: Boolean = false,
) {
    var showPicker by remember { mutableStateOf(false) }
    val displayValue = remember(value) { formatForDisplay(value) }
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text(label) },
            trailingIcon = {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(
                    enabled = enabled,
                    indication = null,
                    interactionSource = interactionSource,
                ) {
                    haptic.osnovaPress()
                    showPicker = true
                },
        )
    }

    if (showPicker) {
        val initialMillis = parseToUtcMillis(value) ?: utcNoonMillis(System.currentTimeMillis())
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = pickerState.selectedDateMillis
                        if (selected != null) {
                            haptic.osnovaConfirm()
                            onValueChange(formatFromUtcMillis(selected))
                        }
                        showPicker = false
                    },
                ) { Text("Aceptar") }
            },
            dismissButton = {
                Row {
                    if (allowClear && value.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onValueChange("")
                                showPicker = false
                            },
                        ) { Text("Limpiar") }
                    }
                    TextButton(onClick = { showPicker = false }) { Text("Cancelar") }
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun formatForDisplay(value: String): String {
    if (value.isBlank()) return ""
    return runCatching {
        val date = AppDateFormat.parse(value.trim()) ?: return value
        DisplayDateFormat.format(date)
    }.getOrDefault(value)
}

private fun parseToUtcMillis(value: String): Long? {
    if (value.isBlank()) return null
    return runCatching {
        val date = AppDateFormat.parse(value.trim()) ?: return null
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        calendar.timeInMillis
    }.getOrNull()
}

private fun formatFromUtcMillis(millis: Long): String {
    return AppDateFormat.format(Date(utcNoonMillis(millis)))
}

private fun utcNoonMillis(millis: Long): Long {
    val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return calendar.timeInMillis
}
