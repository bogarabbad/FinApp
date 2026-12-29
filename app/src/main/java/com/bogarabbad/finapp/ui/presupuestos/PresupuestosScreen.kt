package com.bogarabbad.finapp.ui.presupuestos

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.ui.components.CrudListScaffold
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaFormSheet
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.amountTone
import com.bogarabbad.finapp.ui.components.osnovaPress
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PresupuestosScreen(
    viewModel: PresupuestosViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<PresupuestoListItem?>(null) }
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }
    val context = LocalContext.current
    val detalleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) viewModel.refresh()
    }

    CrudListScaffold(
        items = state.items,
        isLoading = state.isLoading,
        errorMessage = state.errorMessage,
        onClearError = viewModel::clearError,
        onAddClick = viewModel::startCreate,
        emptyTitle = "Sin presupuestos",
        emptyMessage = "Crea un presupuesto para agrupar movimientos planeados.",
        itemKey = { it.presupuesto.id },
        onRefresh = viewModel::refresh,
        refreshNonce = state.refreshNonce,
        canSwipeDelete = { true },
        onSwipeDelete = { pendingDelete = it },
    ) { item ->
        PresupuestoRow(
            item = item,
            currency = currency,
            onClick = {
                detalleLauncher.launch(
                    PresupuestoDetalleActivity.intent(context, item.presupuesto.id),
                )
            },
            onDelete = { pendingDelete = item },
        )
    }

    if (state.showEditor && state.editing != null) {
        PresupuestoEditorSheet(
            initial = state.editing!!,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::save,
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar presupuesto") },
            text = {
                Text(
                    "¿Eliminar \"${item.presupuesto.nombre}\"? " +
                        "Los planeados asociados quedarán sin presupuesto.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(item.presupuesto)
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
private fun PresupuestoRow(
    item: PresupuestoListItem,
    currency: NumberFormat,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val presupuesto = item.presupuesto
    OsnovaPressableCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = presupuesto.nombre,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
                Text(
                    text = buildString {
                        append(presupuesto.clave)
                        append(" · ")
                        append(
                            when (item.planeados) {
                                0 -> "Sin planeados"
                                1 -> "1 planeado"
                                else -> "${item.planeados} planeados"
                            },
                        )
                        if (!presupuesto.descripcion.isNullOrBlank()) {
                            append(" · ")
                            append(presupuesto.descripcion)
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OsnovaAmount(
                        text = "+${currency.format(item.totalEntradas)}",
                        tone = amountTone(1),
                    )
                    OsnovaAmount(
                        text = "−${currency.format(item.totalSalidas)}",
                        tone = amountTone(-1),
                    )
                }
            }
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
internal fun PresupuestoEditorSheet(
    initial: PresupuestoEditorState,
    onDismiss: () -> Unit,
    onSave: (PresupuestoEditorState) -> Unit,
) {
    var editor by remember(initial.id) { mutableStateOf(initial) }
    val canSave = editor.nombre.isNotBlank()

    OsnovaFormSheet(
        title = if (initial.isNew) "Nuevo presupuesto" else "Editar presupuesto",
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (initial.isNew) {
                Text(
                    text = "La clave se asignará automáticamente (PR1, PR2, …).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                OutlinedTextField(
                    value = editor.clave,
                    onValueChange = {},
                    label = { Text("Clave") },
                    singleLine = true,
                    readOnly = true,
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = editor.nombre,
                onValueChange = { editor = editor.copy(nombre = it) },
                label = { Text("Nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = editor.descripcion,
                onValueChange = { editor = editor.copy(descripcion = it) },
                label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth(),
            )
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
