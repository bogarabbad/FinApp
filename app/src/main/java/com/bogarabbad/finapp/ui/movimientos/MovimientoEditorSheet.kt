package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bogarabbad.finapp.data.local.model.ActualizarMovimiento
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.ui.components.DateField
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaFilterChip
import com.bogarabbad.finapp.ui.components.OsnovaFormSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovimientoEditorSheet(
    movimiento: Movimiento,
    cuentas: List<Cuenta>,
    categorias: List<MovimientoCategoria>,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ActualizarMovimiento) -> Unit,
) {
    val inicialCuentaId = remember(movimiento.id) {
        cuentaPrincipalId(movimiento)
    }
    val inicialDireccion = remember(movimiento.id) {
        movimiento.categoriaDireccion?.takeIf { it == 1 || it == -1 } ?: -1
    }
    var fecha by remember(movimiento.id) {
        mutableStateOf(movimiento.creadoEn?.take(10).orEmpty())
    }
    var hora by remember(movimiento.id) {
        mutableStateOf(horaFromCreadoEn(movimiento.creadoEn))
    }
    var monto by remember(movimiento.id) {
        mutableStateOf(formatMontoField(movimiento.monto))
    }
    var descripcion by remember(movimiento.id) {
        mutableStateOf(movimiento.descripcion.orEmpty())
    }
    var direccion by remember(movimiento.id) { mutableStateOf(inicialDireccion) }
    var categoriaId by remember(movimiento.id) { mutableStateOf(movimiento.categoriaId) }
    var cuentaId by remember(movimiento.id) { mutableStateOf(inicialCuentaId) }
    var cuentaExpanded by remember { mutableStateOf(false) }
    var categoriaExpanded by remember { mutableStateOf(false) }

    val categoriasDireccion = categorias.filter { it.direccion == direccion }
    val categoriaSeleccionada = categoriasDireccion.firstOrNull { it.id == categoriaId }
        ?: categoriasDireccion.firstOrNull()
    val cuentaSeleccionada = cuentas.firstOrNull { it.id == cuentaId } ?: cuentas.firstOrNull()
    val montoValue = monto.replace(',', '.').toDoubleOrNull() ?: 0.0
    val canSave = !saving &&
        fecha.isNotBlank() &&
        horaIsValid(hora) &&
        montoValue > 0.0 &&
        categoriaSeleccionada != null &&
        cuentaSeleccionada != null

    OsnovaFormSheet(title = "Editar movimiento", onDismiss = onDismiss) {
        Text(
            text = "La fecha de registro es CREADO_EN. Los saldos de las cuentas se recalculan al guardar.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OsnovaFilterChip(
                label = "Salida",
                selected = direccion == -1,
                onClick = {
                    if (direccion != -1) {
                        direccion = -1
                        categoriaId = categorias.firstOrNull { it.direccion == -1 }?.id
                            ?: categoriaId
                    }
                },
                enabled = !saving,
            )
            OsnovaFilterChip(
                label = "Entrada",
                selected = direccion == 1,
                onClick = {
                    if (direccion != 1) {
                        direccion = 1
                        categoriaId = categorias.firstOrNull { it.direccion == 1 }?.id
                            ?: categoriaId
                    }
                },
                enabled = !saving,
            )
        }
        ExposedDropdownMenuBox(
            expanded = categoriaExpanded,
            onExpandedChange = { if (!saving) categoriaExpanded = it },
        ) {
            OutlinedTextField(
                value = categoriaSeleccionada?.nombre.orEmpty(),
                onValueChange = {},
                readOnly = true,
                enabled = !saving,
                label = { Text("Categoría") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(categoriaExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded = categoriaExpanded,
                onDismissRequest = { categoriaExpanded = false },
            ) {
                categoriasDireccion.forEach { categoria ->
                    DropdownMenuItem(
                        text = { Text(categoria.nombre) },
                        onClick = {
                            categoriaId = categoria.id
                            categoriaExpanded = false
                        },
                    )
                }
            }
        }
        ExposedDropdownMenuBox(
            expanded = cuentaExpanded,
            onExpandedChange = { if (!saving) cuentaExpanded = it },
        ) {
            OutlinedTextField(
                value = cuentaSeleccionada?.nombre.orEmpty(),
                onValueChange = {},
                readOnly = true,
                enabled = !saving,
                label = { Text("Cuenta") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(cuentaExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded = cuentaExpanded,
                onDismissRequest = { cuentaExpanded = false },
            ) {
                cuentas.forEach { cuenta ->
                    DropdownMenuItem(
                        text = { Text(cuenta.nombre) },
                        onClick = {
                            cuentaId = cuenta.id
                            cuentaExpanded = false
                        },
                    )
                }
            }
        }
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
                val categoria = categoriaSeleccionada ?: return@OsnovaButton
                val cuenta = cuentaSeleccionada ?: return@OsnovaButton
                val creadoEn = "$fecha ${normalizeHora(hora)}"
                val (origen, destino) = if (categoria.direccion == 1) {
                    null to cuenta.id
                } else {
                    cuenta.id to null
                }
                onSave(
                    ActualizarMovimiento(
                        id = movimiento.id,
                        cuentaOrigenId = origen,
                        cuentaDestinoId = destino,
                        categoriaId = categoria.id,
                        descripcion = descripcion,
                        monto = montoValue,
                        creadoEn = creadoEn,
                    ),
                )
            },
            enabled = canSave,
            loading = saving,
            modifier = Modifier.fillMaxWidth(),
        )
        OsnovaButton(
            text = "Cancelar",
            onClick = onDismiss,
            enabled = !saving,
            style = OsnovaButtonStyle.Text,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun cuentaPrincipalId(movimiento: Movimiento): Long? {
    return when (movimiento.categoriaDireccion) {
        1 -> movimiento.cuentaDestinoId ?: movimiento.cuentaOrigenId
        -1 -> movimiento.cuentaOrigenId ?: movimiento.cuentaDestinoId
        else -> movimiento.cuentaOrigenId ?: movimiento.cuentaDestinoId
    }
}

private fun horaFromCreadoEn(creadoEn: String?): String {
    val raw = creadoEn?.trim().orEmpty()
    if (raw.length >= 19) return raw.substring(11, 19)
    if (raw.length >= 16) return raw.substring(11, 16) + ":00"
    return "12:00:00"
}

private fun filterHora(value: String): String {
    return value.filter { it.isDigit() || it == ':' }.take(8)
}

private fun horaIsValid(hora: String): Boolean {
    val parts = hora.trim().split(':')
    if (parts.size !in 2..3) return false
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return false
    val m = parts.getOrNull(1)?.toIntOrNull() ?: return false
    val s = if (parts.size == 3) parts[2].toIntOrNull() ?: return false else 0
    return h in 0..23 && m in 0..59 && s in 0..59
}

private fun normalizeHora(hora: String): String {
    val parts = hora.trim().split(':')
    val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
    val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val s = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    return "%02d:%02d:%02d".format(h, m, s)
}

private fun formatMontoField(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
