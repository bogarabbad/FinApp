package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.db.SeedData
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.ui.components.CrudListScaffold
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaFilterChip
import com.bogarabbad.finapp.ui.components.OsnovaFormSheet
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.theme.AzulOsnova
import com.bogarabbad.finapp.ui.theme.Coral
import com.bogarabbad.finapp.ui.theme.LimaSenal

@Composable
fun CategoriasMovimientosScreen(
    viewModel: CategoriasMovimientosViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<MovimientoCategoria?>(null) }
    val emptyMessage = when {
        state.items.isEmpty() -> "Agrega la primera para clasificar movimientos."
        state.filtroDireccion == ResumenDireccion.ENTRADA ->
            "No hay categorías de entrada con este filtro."
        state.filtroDireccion == ResumenDireccion.SALIDA ->
            "No hay categorías de salida con este filtro."
        else -> "Agrega la primera para clasificar movimientos."
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            OsnovaFilterChip(
                label = "Todas",
                selected = state.filtroDireccion == ResumenDireccion.TODAS,
                onClick = { viewModel.setFiltroDireccion(ResumenDireccion.TODAS) },
            )
            OsnovaFilterChip(
                label = "Entradas",
                selected = state.filtroDireccion == ResumenDireccion.ENTRADA,
                onClick = { viewModel.setFiltroDireccion(ResumenDireccion.ENTRADA) },
            )
            OsnovaFilterChip(
                label = "Salidas",
                selected = state.filtroDireccion == ResumenDireccion.SALIDA,
                onClick = { viewModel.setFiltroDireccion(ResumenDireccion.SALIDA) },
            )
        }
        CrudListScaffold(
            items = state.itemsVisibles,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onClearError = viewModel::clearError,
            onAddClick = viewModel::startCreate,
            emptyTitle = if (state.items.isEmpty()) "Sin categorías" else "Sin coincidencias",
            emptyMessage = emptyMessage,
            itemKey = { it.id },
            onRefresh = viewModel::refresh,
            refreshNonce = state.refreshNonce,
            canSwipeDelete = { !SeedData.isProtectedMovimientoCategoria(it) },
            onSwipeDelete = { pendingDelete = it },
            modifier = Modifier.weight(1f),
        ) { item ->
            CategoriaMovimientoRow(
                item = item,
                canDelete = !SeedData.isProtectedMovimientoCategoria(item),
                onClick = { viewModel.startEdit(item) },
                onDelete = { pendingDelete = item },
            )
        }
    }

    if (state.showEditor && state.editing != null) {
        CategoriaMovimientoEditorDialog(
            initial = state.editing!!,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::save,
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar categoría") },
            text = { Text("¿Eliminar \"${item.nombre}\"?") },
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
private fun CategoriaMovimientoRow(
    item: MovimientoCategoria,
    canDelete: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val direccionLabel = when {
        item.esTransferencia -> "Entre cuentas"
        item.direccion == 1 -> "Entrada"
        else -> "Salida"
    }
    val marcoColor = when {
        item.esTransferencia -> null
        item.direccion == 1 -> LimaSenal
        else -> Coral
    }

    val haptic = LocalHapticFeedback.current
    OsnovaPressableCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        borderColor = marcoColor,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(parseCategoriaColor(item.color)),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(item.nombre, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                Text(
                    text = buildString {
                        append(direccionLabel)
                        append(" · ")
                        append(item.clave)
                        if (!item.descripcion.isNullOrBlank()) {
                            append(" · ")
                            append(item.descripcion)
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (canDelete) {
                IconButton(onClick = {
                    haptic.osnovaPress()
                    onDelete()
                }) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Eliminar")
                }
            }
        }
    }
}

@Composable
private fun CategoriaMovimientoEditorDialog(
    initial: MovimientoCategoria,
    onDismiss: () -> Unit,
    onSave: (clave: String, nombre: String, descripcion: String, direccion: Int, color: String) -> Unit,
) {
    var clave by remember(initial.id) { mutableStateOf(initial.clave) }
    var nombre by remember(initial.id) { mutableStateOf(initial.nombre) }
    var descripcion by remember(initial.id) { mutableStateOf(initial.descripcion.orEmpty()) }
    var direccion by remember(initial.id) { mutableIntStateOf(initial.direccion) }
    var color by remember(initial.id) {
        mutableStateOf(normalizeCategoriaColor(initial.color))
    }

    OsnovaFormSheet(
        title = if (initial.id == 0L) "Nueva categoría" else "Editar categoría",
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = clave,
            onValueChange = { clave = it },
            label = { Text("Clave") },
            singleLine = true,
            enabled = !initial.esTransferencia,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            label = { Text("Descripción") },
            modifier = Modifier.fillMaxWidth(),
        )
        if (initial.esTransferencia) {
            Text(
                text = "Sirve solo para transferencias entre cuentas. No cuenta como ingreso ni egreso.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text("Dirección", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OsnovaFilterChip(
                    label = "Entrada",
                    selected = direccion == 1,
                    onClick = { direccion = 1 },
                )
                OsnovaFilterChip(
                    label = "Salida",
                    selected = direccion == -1,
                    onClick = { direccion = -1 },
                )
            }
        }
        Text("Color en gráficas", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            CategoriaColorPalette.forEach { hex ->
                val selected = color.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(parseCategoriaColor(hex))
                        .then(
                            if (selected) {
                                Modifier.border(2.dp, AzulOsnova, CircleShape)
                            } else {
                                Modifier.border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    CircleShape,
                                )
                            },
                        )
                        .clickable { color = normalizeCategoriaColor(hex) },
                )
            }
        }
        OsnovaButton(
            text = "Guardar",
            onClick = { onSave(clave, nombre, descripcion, direccion, color) },
            enabled = clave.isNotBlank() && nombre.isNotBlank(),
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
