package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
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
import com.bogarabbad.finapp.ui.components.DateField
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaAmountTone
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaEmptyState
import com.bogarabbad.finapp.ui.components.OsnovaFormSheet
import com.bogarabbad.finapp.ui.components.OsnovaMessageEffect
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.OsnovaShimmerList
import com.bogarabbad.finapp.ui.components.OsnovaSwipeRow
import com.bogarabbad.finapp.ui.components.osnovaThreshold
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferenciasScreen(
    viewModel: TransferenciasViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }
    val haptic = LocalHapticFeedback.current
    var refreshing by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Movimiento?>(null) }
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
                text = "Nueva",
                onClick = viewModel::startCreate,
                enabled = state.puedeCrear,
            )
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
                        title = "Sin transferencias",
                        message = if (state.cuentas.size < 2) {
                            "Crea al menos dos cuentas. Después podrás pasar dinero de una a otra."
                        } else {
                            "Pasa dinero de una cuenta a otra. El saldo se actualiza en las dos."
                        },
                        icon = Icons.Outlined.SwapHoriz,
                        actionLabel = if (state.puedeCrear) "Nueva transferencia" else null,
                        onAction = if (state.puedeCrear) viewModel::startCreate else null,
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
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
                            OsnovaSwipeRow(
                                onSwipe = { pendingDelete = item },
                                enabled = !state.isSaving,
                                modifier = Modifier.graphicsLayer {
                                    alpha = progress.value
                                    translationY = (1f - progress.value) * 18.dp.toPx()
                                },
                            ) {
                                TransferenciaRow(
                                    item = item,
                                    montoLabel = currency.format(item.monto),
                                    currency = currency,
                                    onClick = { viewModel.startEdit(item) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showEditor) {
        TransferenciaEditorSheet(
            cuentas = state.cuentas,
            movimiento = state.editing,
            saving = state.isSaving,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::save,
            onDelete = state.editing?.let { item -> { viewModel.delete(item.id) } },
        )
    }

    if (showFilters) {
        TransferenciasFiltersSheet(
            fechaDesde = state.fechaDesde,
            fechaHasta = state.fechaHasta,
            onFechaDesdeChange = viewModel::setFechaDesde,
            onFechaHastaChange = viewModel::setFechaHasta,
            onClear = viewModel::clearFilters,
            onDismiss = { showFilters = false },
        )
    }

    pendingDelete?.let { item ->
        ConfirmarEliminarTransferenciaDialog(
            onConfirm = {
                viewModel.delete(item.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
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

@Composable
private fun TransferenciaRow(
    item: Movimiento,
    montoLabel: String,
    currency: NumberFormat,
    onClick: () -> Unit,
) {
    val ruta = buildString {
        append(item.cuentaOrigenNombre ?: "Origen")
        append(" → ")
        append(item.cuentaDestinoNombre ?: "Destino")
    }
    val saldos = buildString {
        if (item.saldoOrigenDespues != null) {
            append("Origen ")
            append(currency.format(item.saldoOrigenDespues))
        }
        if (item.saldoDestinoDespues != null) {
            if (isNotEmpty()) append(" · ")
            append("Destino ")
            append(currency.format(item.saldoDestinoDespues))
        }
    }
    OsnovaPressableCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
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
                    text = ruta,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                )
                if (!item.descripcion.isNullOrBlank()) {
                    Text(
                        text = item.descripcion,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (saldos.isNotBlank()) {
                    Text(
                        text = saldos,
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
                tone = OsnovaAmountTone.Neutral,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferenciasFiltersSheet(
    fechaDesde: String,
    fechaHasta: String,
    onFechaDesdeChange: (String) -> Unit,
    onFechaHastaChange: (String) -> Unit,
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
