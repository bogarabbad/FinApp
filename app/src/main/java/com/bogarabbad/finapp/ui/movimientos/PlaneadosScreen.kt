package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.MovimientoPlaneado
import com.bogarabbad.finapp.data.local.model.PeriodoPlaneado
import com.bogarabbad.finapp.data.local.model.Presupuesto
import com.bogarabbad.finapp.ui.components.CrudListScaffold
import com.bogarabbad.finapp.ui.components.DateField
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaEmptyState
import com.bogarabbad.finapp.ui.components.OsnovaFilterChip
import com.bogarabbad.finapp.ui.components.OsnovaFormSheet
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.amountTone
import com.bogarabbad.finapp.ui.components.osnovaPress
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PlaneadosScreen(
    viewModel: PlaneadosViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<MovimientoPlaneado?>(null) }
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }

    if (!state.isLoading && state.presupuestos.isEmpty()) {
        OsnovaEmptyState(
            title = "Falta un presupuesto",
            message = "Crea un presupuesto antes de registrar movimientos planeados.",
        )
    } else {
        CrudListScaffold(
            items = state.items,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onClearError = viewModel::clearError,
            onAddClick = viewModel::startCreate,
            emptyTitle = "Sin planeados",
            emptyMessage = "Agrega pagos o ingresos futuros para hacer forecast.",
            itemKey = { it.id },
            onRefresh = viewModel::refresh,
            refreshNonce = state.refreshNonce,
            canSwipeDelete = { true },
            onSwipeDelete = { pendingDelete = it },
        ) { item ->
            PlaneadoRow(
                item = item,
                montoLabel = currency.format(item.monto),
                onClick = { viewModel.startEdit(item) },
                onDelete = { pendingDelete = item },
            )
        }
    }

    if (state.showEditor && state.editing != null && state.presupuestos.isNotEmpty()) {
        PlaneadoEditorSheet(
            initial = state.editing!!,
            presupuestos = state.presupuestos,
            categorias = state.categorias,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::save,
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar planeado") },
            text = { Text("¿Eliminar \"${item.descripcion}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(item)
                        pendingDelete = null
                    },
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun PlaneadoRow(
    item: MovimientoPlaneado,
    montoLabel: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    OsnovaPressableCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.descripcion,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                )
                Text(
                    text = buildString {
                        append(if (item.direccion == 1) "Entrada" else "Salida")
                        item.presupuestoNombre?.let {
                            append(" · ")
                            append(it)
                        }
                        append(" · ")
                        append(item.fechaEstimada)
                        item.categoriaNombre?.let {
                            append(" · ")
                            append(it)
                        }
                        if (item.esRecurrente) {
                            append(" · Recurrente")
                            item.etiquetaFrecuencia()?.let {
                                append(" ")
                                append(it)
                            }
                            item.cantidadPagos?.let {
                                append(" · ")
                                append(it)
                                append(if (it == 1) " pago" else " pagos")
                            }
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
            OsnovaAmount(
                text = montoLabel,
                tone = amountTone(item.direccion),
            )
            IconButton(onClick = {
                haptic.osnovaPress()
                onDelete()
            }) {
                Icon(Icons.Outlined.Delete, contentDescription = "Eliminar")
            }
        }
    }
}

@Composable
private fun PlaneadoEditorSheet(
    initial: PlaneadoEditorState,
    presupuestos: List<Presupuesto>,
    categorias: List<MovimientoCategoria>,
    onDismiss: () -> Unit,
    onSave: (PlaneadoEditorState) -> Unit,
) {
    var editor by remember(initial.id) { mutableStateOf(initial) }
    val categoriasDireccion = remember(categorias, editor.direccion) {
        categorias.filter { it.direccion == editor.direccion }
    }
    val canSave = editor.descripcion.isNotBlank() &&
        editor.presupuestoId != null &&
        editor.fechaEstimada.isNotBlank() &&
        editor.monto.replace(',', '.').toDoubleOrNull() != null &&
        (
            !editor.esRecurrente ||
                (
                    editor.cantidadPagos.trim().toIntOrNull()?.let { it >= 1 } == true &&
                        (
                            !editor.frecuenciaManual ||
                                editor.diasPeriodo.trim().toIntOrNull()?.let { it >= 1 } == true
                            )
                    )
            )

    OsnovaFormSheet(
        title = if (initial.id == 0L) "Nuevo planeado" else "Editar planeado",
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = editor.descripcion,
                onValueChange = { editor = editor.copy(descripcion = it) },
                label = { Text("Descripción") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Presupuesto", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                presupuestos.forEach { presupuesto ->
                    OsnovaFilterChip(
                        label = presupuesto.nombre,
                        selected = editor.presupuestoId == presupuesto.id,
                        onClick = { editor = editor.copy(presupuestoId = presupuesto.id) },
                    )
                }
            }
            Text("Dirección", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OsnovaFilterChip(
                    label = "Salida",
                    selected = editor.direccion == -1,
                    onClick = {
                        editor = editor.copy(
                            direccion = -1,
                            categoriaId = editor.categoriaId?.takeIf { id ->
                                categorias.any { it.id == id && it.direccion == -1 }
                            },
                        )
                    },
                )
                OsnovaFilterChip(
                    label = "Entrada",
                    selected = editor.direccion == 1,
                    onClick = {
                        editor = editor.copy(
                            direccion = 1,
                            categoriaId = editor.categoriaId?.takeIf { id ->
                                categorias.any { it.id == id && it.direccion == 1 }
                            },
                        )
                    },
                )
            }
            DateField(
                value = editor.fechaEstimada,
                onValueChange = { editor = editor.copy(fechaEstimada = it) },
                label = "Fecha esperada de pago",
                allowClear = false,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = editor.monto,
                onValueChange = { value ->
                    editor = editor.copy(
                        monto = value.filter { it.isDigit() || it == '.' || it == ',' },
                    )
                },
                label = { Text("Monto") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Categoría (opcional)", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                OsnovaFilterChip(
                    label = "Ninguna",
                    selected = editor.categoriaId == null,
                    onClick = { editor = editor.copy(categoriaId = null) },
                )
                categoriasDireccion.forEach { categoria ->
                    OsnovaFilterChip(
                        label = categoria.nombre,
                        selected = editor.categoriaId == categoria.id,
                        onClick = { editor = editor.copy(categoriaId = categoria.id) },
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Checkbox(
                    checked = editor.esRecurrente,
                    onCheckedChange = { editor = editor.copy(esRecurrente = it) },
                )
                Text(
                    text = "Pago recurrente",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.clickable {
                        editor = editor.copy(esRecurrente = !editor.esRecurrente)
                    },
                )
            }
            if (editor.esRecurrente) {
                Text("Frecuencia", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    PeriodoPlaneado.seleccionables.forEach { periodo ->
                        OsnovaFilterChip(
                            label = periodo.etiqueta,
                            selected = !editor.frecuenciaManual && editor.periodo == periodo,
                            onClick = {
                                editor = editor.copy(
                                    frecuenciaManual = false,
                                    periodo = periodo,
                                )
                            },
                        )
                    }
                    OsnovaFilterChip(
                        label = "Cada N días",
                        selected = editor.frecuenciaManual,
                        onClick = { editor = editor.copy(frecuenciaManual = true) },
                    )
                }
                if (editor.frecuenciaManual) {
                    OutlinedTextField(
                        value = editor.diasPeriodo,
                        onValueChange = { value ->
                            editor = editor.copy(diasPeriodo = value.filter { it.isDigit() })
                        },
                        label = { Text("Periodo en días") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = editor.cantidadPagos,
                    onValueChange = { value ->
                        editor = editor.copy(cantidadPagos = value.filter { it.isDigit() })
                    },
                    label = { Text("Cantidad de pagos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OsnovaButton(
                text = "Guardar",
                onClick = { onSave(editor) },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            )
            OsnovaButton(
                text = "Cancelar",
                onClick = onDismiss,
                style = OsnovaButtonStyle.Text,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
