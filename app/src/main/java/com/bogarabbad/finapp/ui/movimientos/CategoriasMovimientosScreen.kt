package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.db.SeedData
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.ui.components.CrudListScaffold

@Composable
fun CategoriasMovimientosScreen(
    viewModel: CategoriasMovimientosViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<MovimientoCategoria?>(null) }

    CrudListScaffold(
        items = state.items,
        isLoading = state.isLoading,
        errorMessage = state.errorMessage,
        onClearError = viewModel::clearError,
        onAddClick = viewModel::startCreate,
        emptyMessage = "No hay categorías de movimiento. Agrega la primera.",
        itemKey = { it.id },
    ) { item ->
        CategoriaMovimientoRow(
            item = item,
            canDelete = !SeedData.isProtectedMovimientoCategoria(item.id),
            onClick = { viewModel.startEdit(item) },
            onDelete = { pendingDelete = item },
        )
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
    val direccionLabel = if (item.direccion == 1) "Entrada" else "Salida"

    Surface(
        tonalElevation = 1.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.nombre, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$direccionLabel · ${item.clave}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!item.descripcion.isNullOrBlank()) {
                    Text(
                        item.descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (canDelete) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                }
            }
        }
    }
}

@Composable
private fun CategoriaMovimientoEditorDialog(
    initial: MovimientoCategoria,
    onDismiss: () -> Unit,
    onSave: (clave: String, nombre: String, descripcion: String, direccion: Int) -> Unit,
) {
    var clave by remember(initial.id) { mutableStateOf(initial.clave) }
    var nombre by remember(initial.id) { mutableStateOf(initial.nombre) }
    var descripcion by remember(initial.id) { mutableStateOf(initial.descripcion.orEmpty()) }
    var direccion by remember(initial.id) { mutableIntStateOf(initial.direccion) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial.id == 0L) "Nueva categoría" else "Editar categoría")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = clave,
                    onValueChange = { clave = it },
                    label = { Text("Clave") },
                    singleLine = true,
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
                Text("Dirección", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = direccion == 1,
                        onClick = { direccion = 1 },
                        label = { Text("Entrada") },
                    )
                    FilterChip(
                        selected = direccion == -1,
                        onClick = { direccion = -1 },
                        label = { Text("Salida") },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(clave, nombre, descripcion, direccion) },
                enabled = clave.isNotBlank() && nombre.isNotBlank(),
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
