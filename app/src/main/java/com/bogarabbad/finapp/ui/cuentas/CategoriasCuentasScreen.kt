package com.bogarabbad.finapp.ui.cuentas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.db.SeedData
import com.bogarabbad.finapp.data.local.model.CategoriaCuenta
import com.bogarabbad.finapp.ui.components.CrudListScaffold
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaFormSheet
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.osnovaPress
import androidx.compose.ui.platform.LocalHapticFeedback

@Composable
fun CategoriasCuentasScreen(
    viewModel: CategoriasCuentasViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<CategoriaCuenta?>(null) }

    CrudListScaffold(
        items = state.items,
        isLoading = state.isLoading,
        errorMessage = state.errorMessage,
        onClearError = viewModel::clearError,
        onAddClick = viewModel::startCreate,
        emptyTitle = "Sin tipos de cuenta",
        emptyMessage = "Agrupan las cuentas entre sí.",
        itemKey = { it.id },
        onRefresh = viewModel::refresh,
        refreshNonce = state.refreshNonce,
        canSwipeDelete = { !SeedData.isProtectedCategoria(it.id) },
        onSwipeDelete = { pendingDelete = it },
    ) { item ->
        CategoriaRow(
            item = item,
            canDelete = !SeedData.isProtectedCategoria(item.id),
            onClick = { viewModel.startEdit(item) },
            onDelete = { pendingDelete = item },
        )
    }

    if (state.showEditor && state.editing != null) {
        CategoriaEditorDialog(
            initial = state.editing!!,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::save,
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar tipo de cuenta") },
            text = { Text("¿Eliminar \"${item.clave}\"?") },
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
private fun CategoriaRow(
    item: CategoriaCuenta,
    canDelete: Boolean,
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
                Text(item.clave, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                if (!item.descripcion.isNullOrBlank()) {
                    Text(
                        item.descripcion,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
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
private fun CategoriaEditorDialog(
    initial: CategoriaCuenta,
    onDismiss: () -> Unit,
    onSave: (clave: String, descripcion: String) -> Unit,
) {
    var clave by remember(initial.id) { mutableStateOf(initial.clave) }
    var descripcion by remember(initial.id) { mutableStateOf(initial.descripcion.orEmpty()) }

    OsnovaFormSheet(
        title = if (initial.id == 0L) "Nuevo tipo de cuenta" else "Editar tipo de cuenta",
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = clave,
            onValueChange = { clave = it },
            label = { Text("Clave") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            label = { Text("Descripción") },
            modifier = Modifier.fillMaxWidth(),
        )
        OsnovaButton(
            text = "Guardar",
            onClick = { onSave(clave, descripcion) },
            enabled = clave.isNotBlank(),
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
