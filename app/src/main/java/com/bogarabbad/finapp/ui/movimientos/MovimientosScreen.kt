package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.ui.components.DateField
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaAmountTone
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaCard
import com.bogarabbad.finapp.ui.components.OsnovaEmptyState
import com.bogarabbad.finapp.ui.components.OsnovaFilterChip
import com.bogarabbad.finapp.ui.components.OsnovaFormSheet
import com.bogarabbad.finapp.ui.components.OsnovaMessageEffect
import com.bogarabbad.finapp.ui.components.OsnovaShimmerList
import com.bogarabbad.finapp.ui.components.amountTone
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.components.osnovaThreshold
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovimientosScreen(
    viewModel: MovimientosViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }
    val haptic = LocalHapticFeedback.current
    var refreshing by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    val appeared = remember { mutableSetOf<Long>() }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }
    LaunchedEffect(state.refreshNonce) {
        refreshing = false
    }
    OsnovaMessageEffect(errorMessage = state.errorMessage)
    OsnovaMessageEffect(successMessage = state.successMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OsnovaButton(
                text = "Filtros",
                onClick = { showFilters = true },
                style = OsnovaButtonStyle.Secondary,
            )
        }

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                haptic.osnovaThreshold()
                refreshing = true
                viewModel.refresh()
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                state.isLoading && state.items.isEmpty() -> OsnovaShimmerList()
                state.items.isEmpty() -> {
                    OsnovaEmptyState(
                        title = "Sin movimientos",
                        message = "No hay movimientos con estos filtros. Ajusta el rango o registra uno en Inicio.",
                        icon = Icons.Outlined.ReceiptLong,
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 16.dp,
                            vertical = 8.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        itemsIndexed(state.items, key = { _, item -> item.id }) { index, item ->
                            val progress = remember(item.id) {
                                Animatable(if (appeared.contains(item.id)) 1f else 0f)
                            }
                            LaunchedEffect(item.id) {
                                if (!appeared.contains(item.id)) {
                                    delay((index.coerceAtMost(8) * 36).toLong())
                                    progress.animateTo(1f, tween(240))
                                    appeared.add(item.id)
                                }
                            }
                            MovimientoRow(
                                item = item,
                                montoLabel = formatSignedMonto(item, currency),
                                currency = currency,
                                onClick = {
                                    haptic.osnovaPress()
                                    viewModel.startEdit(item)
                                },
                                modifier = Modifier.graphicsLayer {
                                    alpha = progress.value
                                    translationY = (1f - progress.value) * 18.dp.toPx()
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    state.editing?.let { editing ->
        if (editing.esTransferencia) {
            TransferenciaEditorSheet(
                cuentas = state.cuentas,
                movimiento = editing,
                saving = state.isSaving,
                onDismiss = viewModel::dismissEdit,
                onSave = viewModel::saveTransferencia,
                onDelete = { viewModel.deleteTransferencia(editing.id) },
            )
        } else {
            MovimientoEditorSheet(
                movimiento = editing,
                cuentas = state.cuentas,
                categorias = state.categorias,
                saving = state.isSaving,
                onDismiss = viewModel::dismissEdit,
                onSave = viewModel::saveEdit,
            )
        }
    }

    if (showFilters) {
        MovimientosFiltersSheet(
            fechaDesde = state.fechaDesde,
            fechaHasta = state.fechaHasta,
            categoriaId = state.categoriaId,
            categorias = state.categorias,
            onFechaDesdeChange = viewModel::setFechaDesde,
            onFechaHastaChange = viewModel::setFechaHasta,
            onCategoriaChange = viewModel::setCategoriaId,
            onClear = viewModel::clearFilters,
            onDismiss = { showFilters = false },
        )
    }

    if (state.errorMessage != null) {
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            title = { Text("Aviso") },
            text = { Text(state.errorMessage!!) },
            confirmButton = {
                TextButton(onClick = viewModel::clearError) { Text("OK") }
            },
        )
    }

    if (state.successMessage != null) {
        AlertDialog(
            onDismissRequest = viewModel::clearSuccess,
            title = { Text("Listo") },
            text = { Text(state.successMessage!!) },
            confirmButton = {
                TextButton(onClick = viewModel::clearSuccess) { Text("OK") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MovimientosFiltersSheet(
    fechaDesde: String,
    fechaHasta: String,
    categoriaId: Long?,
    categorias: List<MovimientoCategoria>,
    onFechaDesdeChange: (String) -> Unit,
    onFechaHastaChange: (String) -> Unit,
    onCategoriaChange: (Long?) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    OsnovaFormSheet(title = "Filtros", onDismiss = onDismiss) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            DateField(
                value = fechaDesde,
                onValueChange = onFechaDesdeChange,
                label = "Desde",
                modifier = Modifier.weight(1f),
            )
            DateField(
                value = fechaHasta,
                onValueChange = onFechaHastaChange,
                label = "Hasta",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            OsnovaFilterChip(
                label = "Todas",
                selected = categoriaId == null,
                onClick = { onCategoriaChange(null) },
            )
            categorias.filter { !it.esTransferencia }.forEach { categoria ->
                OsnovaFilterChip(
                    label = categoria.nombre,
                    selected = categoriaId == categoria.id,
                    onClick = { onCategoriaChange(categoria.id) },
                )
            }
        }
        OsnovaButton(
            text = "Limpiar filtros",
            onClick = onClear,
            style = OsnovaButtonStyle.Text,
            modifier = Modifier.fillMaxWidth(),
        )
        OsnovaButton(
            text = "Listo",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MovimientoRow(
    item: Movimiento,
    montoLabel: String,
    currency: NumberFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cuentasLabel = buildString {
        item.cuentaOrigenNombre?.let { append("De: "); append(it) }
        if (item.cuentaOrigenNombre != null && item.cuentaDestinoNombre != null) append(" · ")
        item.cuentaDestinoNombre?.let { append("A: "); append(it) }
    }
    val saldosLabel = buildSaldosLabel(item, currency)

    OsnovaCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (item.esTransferencia) {
                        "Transferencia"
                    } else {
                        item.categoriaNombre ?: item.categoriaClave.orEmpty()
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                )
                if (cuentasLabel.isNotBlank()) {
                    Text(
                        text = cuentasLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (!item.descripcion.isNullOrBlank()) {
                    Text(
                        text = item.descripcion,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (saldosLabel.isNotBlank()) {
                    Text(
                        text = saldosLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = item.creadoEn.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            OsnovaAmount(
                text = montoLabel,
                tone = if (item.esTransferencia) {
                    OsnovaAmountTone.Neutral
                } else {
                    amountTone(item.categoriaDireccion)
                },
            )
        }
    }
}

private fun buildSaldosLabel(item: Movimiento, currency: NumberFormat): String {
    val parts = buildList {
        if (item.saldoOrigenDespues != null && !item.cuentaOrigenNombre.isNullOrBlank()) {
            add("Saldo ${item.cuentaOrigenNombre}: ${currency.format(item.saldoOrigenDespues)}")
        } else if (item.saldoOrigenDespues != null) {
            add("Saldo origen: ${currency.format(item.saldoOrigenDespues)}")
        }
        if (item.saldoDestinoDespues != null && !item.cuentaDestinoNombre.isNullOrBlank()) {
            add("Saldo ${item.cuentaDestinoNombre}: ${currency.format(item.saldoDestinoDespues)}")
        } else if (item.saldoDestinoDespues != null) {
            add("Saldo destino: ${currency.format(item.saldoDestinoDespues)}")
        }
    }
    return parts.joinToString(" · ")
}

private fun formatSignedMonto(item: Movimiento, currency: NumberFormat): String {
    val formatted = currency.format(item.monto)
    if (item.esTransferencia) return formatted
    return when (item.categoriaDireccion) {
        -1 -> "−$formatted"
        1 -> "+$formatted"
        else -> formatted
    }
}
