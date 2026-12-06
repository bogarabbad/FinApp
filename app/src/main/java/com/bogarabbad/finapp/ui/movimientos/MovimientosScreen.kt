package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.ui.components.DateField
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MovimientosScreen(
    viewModel: MovimientosViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        MovimientosFilters(
            fechaDesde = state.fechaDesde,
            fechaHasta = state.fechaHasta,
            categoriaId = state.categoriaId,
            categorias = state.categorias,
            onFechaDesdeChange = viewModel::setFechaDesde,
            onFechaHastaChange = viewModel::setFechaHasta,
            onCategoriaChange = viewModel::setCategoriaId,
            onClear = viewModel::clearFilters,
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading && state.items.isEmpty() -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                state.items.isEmpty() -> {
                    Text(
                        text = "No hay movimientos con estos filtros.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            MovimientoRow(
                                item = item,
                                montoLabel = formatSignedMonto(item, currency),
                            )
                        }
                    }
                }
            }
        }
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
}

@Composable
private fun MovimientosFilters(
    fechaDesde: String,
    fechaHasta: String,
    categoriaId: Long?,
    categorias: List<MovimientoCategoria>,
    onFechaDesdeChange: (String) -> Unit,
    onFechaHastaChange: (String) -> Unit,
    onCategoriaChange: (Long?) -> Unit,
    onClear: () -> Unit,
) {
    Surface(tonalElevation = 1.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Filtros", style = MaterialTheme.typography.titleSmall)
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
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onClear) { Text("Limpiar filtros") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = categoriaId == null,
                    onClick = { onCategoriaChange(null) },
                    label = { Text("Todas") },
                )
                categorias.forEach { categoria ->
                    FilterChip(
                        selected = categoriaId == categoria.id,
                        onClick = { onCategoriaChange(categoria.id) },
                        label = { Text(categoria.nombre) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MovimientoRow(
    item: Movimiento,
    montoLabel: String,
) {
    val cuentasLabel = buildString {
        item.cuentaOrigenNombre?.let { append("De: "); append(it) }
        if (item.cuentaOrigenNombre != null && item.cuentaDestinoNombre != null) append(" · ")
        item.cuentaDestinoNombre?.let { append("A: "); append(it) }
    }

    Surface(
        tonalElevation = 1.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.categoriaNombre ?: item.categoriaClave.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (cuentasLabel.isNotBlank()) {
                    Text(
                        text = cuentasLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!item.descripcion.isNullOrBlank()) {
                    Text(
                        text = item.descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = item.creadoEn.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = montoLabel,
                style = MaterialTheme.typography.titleSmall,
                color = when (item.categoriaDireccion) {
                    1 -> MaterialTheme.colorScheme.primary
                    -1 -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

private fun formatSignedMonto(item: Movimiento, currency: NumberFormat): String {
    val formatted = currency.format(item.monto)
    return when (item.categoriaDireccion) {
        -1 -> "-$formatted"
        else -> formatted
    }
}
