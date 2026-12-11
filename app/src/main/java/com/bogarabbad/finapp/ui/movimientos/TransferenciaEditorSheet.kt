package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.GuardarTransferencia
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.ui.components.DateField
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaFormSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferenciaEditorSheet(
    cuentas: List<Cuenta>,
    movimiento: Movimiento?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (GuardarTransferencia) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val origenInicial = movimiento?.cuentaOrigenId ?: cuentas.firstOrNull()?.id
    val destinoInicial = movimiento?.cuentaDestinoId
        ?: cuentas.firstOrNull { it.id != origenInicial }?.id
    var fecha by remember(movimiento?.id) {
        mutableStateOf(movimiento?.creadoEn?.take(10)?.ifBlank { null } ?: hoyIso())
    }
    var hora by remember(movimiento?.id) {
        mutableStateOf(
            if (movimiento == null) horaAhora() else horaFromCreadoEn(movimiento.creadoEn),
        )
    }
    var monto by remember(movimiento?.id) {
        mutableStateOf(if (movimiento == null) "" else formatMontoField(movimiento.monto))
    }
    var descripcion by remember(movimiento?.id) {
        mutableStateOf(movimiento?.descripcion.orEmpty())
    }
    var origenId by remember(movimiento?.id) { mutableStateOf(origenInicial) }
    var destinoId by remember(movimiento?.id) { mutableStateOf(destinoInicial) }
    var origenExpanded by remember { mutableStateOf(false) }
    var destinoExpanded by remember { mutableStateOf(false) }
    var confirmarBorrado by remember { mutableStateOf(false) }

    val origen = cuentas.firstOrNull { it.id == origenId }
    val destino = cuentas.firstOrNull { it.id == destinoId }
    val montoValue = monto.replace(',', '.').toDoubleOrNull() ?: 0.0
    val canSave = !saving &&
        cuentas.size >= 2 &&
        fecha.isNotBlank() &&
        horaIsValid(hora) &&
        montoValue > 0.0 &&
        origen != null &&
        destino != null &&
        origen.id != destino.id

    OsnovaFormSheet(
        title = if (movimiento == null) "Nueva transferencia" else "Editar transferencia",
        onDismiss = onDismiss,
    ) {
        Text(
            text = "Un solo movimiento. El saldo baja en origen y sube en destino.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (cuentas.size < 2) {
            Text(
                text = "Necesitas al menos dos cuentas para transferir.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            DateField(
                value = fecha,
                onValueChange = { fecha = it },
                label = "Fecha",
                enabled = !saving,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = hora,
                onValueChange = { hora = filterHora(it) },
                label = { Text("Hora") },
                placeholder = { Text("HH:mm:ss") },
                singleLine = true,
                enabled = !saving,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        CuentaDropdown(
            label = "Cuenta origen",
            cuentas = cuentas,
            selectedId = origen?.id,
            expanded = origenExpanded,
            enabled = !saving,
            onExpandedChange = { origenExpanded = it },
            onSelect = { id ->
                origenId = id
                if (destinoId == id) {
                    destinoId = cuentas.firstOrNull { it.id != id }?.id
                }
                origenExpanded = false
            },
        )
        CuentaDropdown(
            label = "Cuenta destino",
            cuentas = cuentas,
            selectedId = destino?.id,
            expanded = destinoExpanded,
            enabled = !saving,
            onExpandedChange = { destinoExpanded = it },
            onSelect = { id ->
                destinoId = id
                if (origenId == id) {
                    origenId = cuentas.firstOrNull { it.id != id }?.id
                }
                destinoExpanded = false
            },
        )
        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            label = { Text("Descripción") },
            enabled = !saving,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = monto,
            onValueChange = { value ->
                monto = value.filter { it.isDigit() || it == '.' || it == ',' }
            },
            label = { Text("Monto") },
            singleLine = true,
            enabled = !saving,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        OsnovaButton(
            text = "Guardar",
            onClick = {
                val origenCuenta = origen ?: return@OsnovaButton
                val destinoCuenta = destino ?: return@OsnovaButton
                onSave(
                    GuardarTransferencia(
                        id = movimiento?.id,
                        cuentaOrigenId = origenCuenta.id,
                        cuentaDestinoId = destinoCuenta.id,
                        descripcion = descripcion,
                        monto = montoValue,
                        creadoEn = "$fecha ${normalizeHora(hora)}",
                    ),
                )
            },
            enabled = canSave,
            loading = saving,
            modifier = Modifier.fillMaxWidth(),
        )
        if (movimiento != null && onDelete != null) {
            OsnovaButton(
                text = "Eliminar",
                onClick = { confirmarBorrado = true },
                enabled = !saving,
                style = OsnovaButtonStyle.Text,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        OsnovaButton(
            text = "Cancelar",
            onClick = onDismiss,
            enabled = !saving,
            style = OsnovaButtonStyle.Text,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (confirmarBorrado && onDelete != null) {
        ConfirmarEliminarTransferenciaDialog(
            onConfirm = {
                confirmarBorrado = false
                onDelete()
            },
            onDismiss = { confirmarBorrado = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CuentaDropdown(
    label: String,
    cuentas: List<Cuenta>,
    selectedId: Long?,
    expanded: Boolean,
    enabled: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (Long) -> Unit,
) {
    val seleccionada = cuentas.firstOrNull { it.id == selectedId }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) onExpandedChange(it) },
    ) {
        OutlinedTextField(
            value = seleccionada?.nombre.orEmpty(),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
        ) {
            cuentas.forEach { cuenta ->
                DropdownMenuItem(
                    text = { Text(cuenta.nombre) },
                    onClick = { onSelect(cuenta.id) },
                )
            }
        }
    }
}

@Composable
internal fun ConfirmarEliminarTransferenciaDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Eliminar transferencia") },
        text = {
            Text("Se revierte el saldo en la cuenta de origen y en la de destino.")
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Eliminar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
