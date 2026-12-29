package com.bogarabbad.finapp.ui.cuentas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.CuentaAgrupacionDetalle
import com.bogarabbad.finapp.ui.components.CrudListScaffold
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaCard
import com.bogarabbad.finapp.ui.components.OsnovaFormSheet
import com.bogarabbad.finapp.ui.components.amountToneForSaldo
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.theme.AzulOsnova
import com.bogarabbad.finapp.ui.theme.Coral
import com.bogarabbad.finapp.ui.theme.Grafito
import com.bogarabbad.finapp.ui.theme.LimaSenal
import com.bogarabbad.finapp.ui.theme.Niebla
import com.bogarabbad.finapp.ui.theme.OsnovaType
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AgrupacionesCuentasScreen(
    viewModel: AgrupacionesCuentasViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<CuentaAgrupacionDetalle?>(null) }
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!(state.isLoading && state.agrupaciones.isEmpty() && state.cuentas.isEmpty())) {
            TotalesAgrupaciones(
                disponibleLabel = currency.format(state.saldoDisponible),
                disponible = state.saldoDisponible,
                gruposLabel = currency.format(state.totalAgrupaciones),
                grupos = state.totalAgrupaciones,
                gruposCount = state.agrupaciones.size,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        CrudListScaffold(
            modifier = Modifier.weight(1f),
            items = state.agrupaciones,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onClearError = viewModel::clearError,
            onAddClick = viewModel::startCreate,
            emptyTitle = "Sin agrupaciones",
            emptyMessage = "Crea grupos de cuentas para sumar sus saldos.",
            itemKey = { it.agrupacion.id },
            onRefresh = viewModel::refresh,
            refreshNonce = state.refreshNonce,
            canSwipeDelete = { true },
            onSwipeDelete = { pendingDelete = it },
        ) { item ->
            AgrupacionRow(
                item = item,
                currency = currency,
                onEdit = { viewModel.startEdit(item) },
                onDelete = { pendingDelete = item },
            )
        }
    }

    if (state.showEditor && state.editing != null) {
        AgrupacionEditorSheet(
            initial = state.editing!!,
            cuentas = state.cuentas,
            currency = currency,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::save,
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar agrupación") },
            text = { Text("¿Eliminar \"${item.agrupacion.nombre}\"?") },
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
private fun TotalesAgrupaciones(
    disponibleLabel: String,
    disponible: Double,
    gruposLabel: String,
    grupos: Double,
    gruposCount: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Grafito,
        contentColor = Niebla,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Saldo disponible",
                        style = MaterialTheme.typography.labelMedium,
                        color = AzulOsnova,
                    )
                    Text(
                        text = "Cuentas disponibles, menos apartados pendientes",
                        style = MaterialTheme.typography.labelSmall,
                        color = Niebla,
                    )
                }
                Text(
                    text = disponibleLabel,
                    style = OsnovaType.figure,
                    color = when {
                        disponible < 0.0 -> Coral
                        disponible > 0.0 -> LimaSenal
                        else -> Niebla
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when (gruposCount) {
                        0 -> "Suma de grupos"
                        1 -> "1 grupo"
                        else -> "$gruposCount grupos"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Niebla,
                )
                Text(
                    text = gruposLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        grupos < 0.0 -> Coral
                        grupos > 0.0 -> LimaSenal
                        else -> Niebla
                    },
                )
            }
        }
    }
}

@Composable
private fun AgrupacionRow(
    item: CuentaAgrupacionDetalle,
    currency: NumberFormat,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var expanded by rememberSaveable(item.agrupacion.id) { mutableStateOf(false) }
    OsnovaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    haptic.osnovaPress()
                    expanded = !expanded
                },
        ) {
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Contraer" else "Desplegar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.agrupacion.nombre,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
                Text(
                    text = buildString {
                        append(item.agrupacion.clave)
                        append(" · ")
                        append(
                            when (item.cuentas.size) {
                                0 -> "Sin cuentas"
                                1 -> "1 cuenta"
                                else -> "${item.cuentas.size} cuentas"
                            },
                        )
                        if (!item.agrupacion.descripcion.isNullOrBlank()) {
                            append(" · ")
                            append(item.agrupacion.descripcion)
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            OsnovaAmount(
                text = currency.format(item.total),
                tone = amountToneForSaldo(item.total),
            )
            IconButton(onClick = {
                haptic.osnovaPress()
                onEdit()
            }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Editar")
            }
            IconButton(onClick = {
                haptic.osnovaPress()
                onDelete()
            }) {
                Icon(Icons.Outlined.Delete, contentDescription = "Eliminar")
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (item.cuentas.isEmpty()) {
                    Text(
                        text = "Sin cuentas en este grupo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 30.dp, top = 2.dp, bottom = 2.dp),
                    )
                } else {
                    item.cuentas.forEach { cuenta ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 30.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cuenta.nombre,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                )
                                Text(
                                    text = cuenta.clave,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            OsnovaAmount(
                                text = currency.format(cuenta.monto),
                                tone = amountToneForSaldo(cuenta.monto),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgrupacionEditorSheet(
    initial: AgrupacionEditorState,
    cuentas: List<Cuenta>,
    currency: NumberFormat,
    onDismiss: () -> Unit,
    onSave: (clave: String, nombre: String, descripcion: String, cuentaIds: Set<Long>) -> Unit,
) {
    var clave by remember(initial.id) { mutableStateOf(initial.clave) }
    var nombre by remember(initial.id) { mutableStateOf(initial.nombre) }
    var descripcion by remember(initial.id) { mutableStateOf(initial.descripcion) }
    var cuentaIds by remember(initial.id) { mutableStateOf(initial.cuentaIds) }
    val totalSeleccionado = remember(cuentaIds, cuentas) {
        cuentas.filter { it.id in cuentaIds }.sumOf { it.monto }
    }

    OsnovaFormSheet(
        title = if (initial.id == 0L) "Nueva agrupación" else "Editar agrupación",
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
            Text("Cuentas del grupo", style = MaterialTheme.typography.labelLarge)
            Text(
                text = "Total seleccionado: ${currency.format(totalSeleccionado)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (cuentas.isEmpty()) {
                Text(
                    text = "No hay cuentas para incluir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                cuentas.forEach { cuenta ->
                    val selected = cuenta.id in cuentaIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                cuentaIds = if (selected) {
                                    cuentaIds - cuenta.id
                                } else {
                                    cuentaIds + cuenta.id
                                }
                            },
                    ) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { checked ->
                                cuentaIds = if (checked) {
                                    cuentaIds + cuenta.id
                                } else {
                                    cuentaIds - cuenta.id
                                }
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cuenta.nombre, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = currency.format(cuenta.monto),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            OsnovaButton(
                text = "Guardar",
                onClick = { onSave(clave, nombre, descripcion, cuentaIds) },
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
}
