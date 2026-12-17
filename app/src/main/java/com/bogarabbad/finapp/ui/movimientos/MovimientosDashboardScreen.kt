package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.ui.components.DateField
import com.bogarabbad.finapp.ui.components.OsnovaFilterChip
import com.bogarabbad.finapp.ui.components.OsnovaMessageEffect
import com.bogarabbad.finapp.ui.components.OsnovaShimmerList
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MovimientosDashboardScreen(
    viewModel: MovimientosDashboardViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }
    OsnovaMessageEffect(errorMessage = state.errorMessage)

    if (state.isLoading && state.lineas.isEmpty() && state.cuentas.isEmpty()) {
        OsnovaShimmerList(modifier = modifier.fillMaxSize())
        return
    }

    val resumen = state.lineas.toResumen(
        fechaDesde = state.fechaDesde,
        fechaHasta = state.fechaHasta,
        periodo = state.periodo,
        direccion = state.direccion,
        categoria = state.categoria,
        bucket = state.bucket,
        direccionCategoria = state.categoriaDireccion,
        categoriasExcluidasIds = state.categoriasExcluidasIds,
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "filtros-dashboard") {
            Text(
                text = "Cuenta",
                style = MaterialTheme.typography.labelMedium,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                OsnovaFilterChip(
                    label = "Todas",
                    selected = state.cuentaId == null,
                    onClick = { viewModel.setCuenta(null) },
                )
                state.cuentas.forEach { cuenta ->
                    OsnovaFilterChip(
                        label = cuenta.nombre,
                        selected = state.cuentaId == cuenta.id,
                        onClick = { viewModel.setCuenta(cuenta.id) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            DashboardDateFilters(
                fechaDesde = state.fechaDesde,
                fechaHasta = state.fechaHasta,
                onFechaDesdeChange = viewModel::setFechaDesde,
                onFechaHastaChange = viewModel::setFechaHasta,
                onClear = viewModel::clearFechas,
            )
            state.errorMessage?.let { message ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        item(key = "resumen-dashboard") {
            MovimientosResumenPanel(
                resumen = resumen,
                rango = rangoMovimientos(state.fechaDesde, state.fechaHasta),
                currency = currency,
                periodo = state.periodo,
                direccion = state.direccion,
                categoriaDireccion = state.categoriaDireccion,
                categoriaGrafica = state.categoriaGrafica,
                categoriaSeleccionada = state.categoria,
                bucketSeleccionado = state.bucket,
                categorias = state.categorias,
                categoriasExcluidasIds = state.categoriasExcluidasIds,
                onPeriodoChange = viewModel::setPeriodo,
                onDireccionChange = viewModel::setDireccion,
                onCategoriaDireccionChange = viewModel::setCategoriaDireccion,
                onCategoriaGraficaChange = viewModel::setCategoriaGrafica,
                onCategoriaClick = { categoria ->
                    viewModel.toggleCategoria(
                        nombre = categoria.nombre,
                        direccion = categoria.direccion,
                    )
                },
                onClearCategoria = viewModel::clearCategoria,
                onBucketClick = { bucket ->
                    viewModel.toggleBucket(
                        clave = bucket.fecha,
                        etiqueta = bucket.etiqueta,
                    )
                },
                onClearBucket = viewModel::clearBucket,
                onToggleCategoriaEnGraficas = viewModel::setCategoriaEnGraficas,
                onCategoriaAbsolutoChange = viewModel::setCategoriaAbsoluto,
            )
        }
    }
}

@Composable
private fun DashboardDateFilters(
    fechaDesde: String,
    fechaHasta: String,
    onFechaDesdeChange: (String) -> Unit,
    onFechaHastaChange: (String) -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            DateField(
                value = fechaDesde,
                onValueChange = onFechaDesdeChange,
                label = "Desde",
                allowClear = true,
                modifier = Modifier.weight(1f),
            )
            DateField(
                value = fechaHasta,
                onValueChange = onFechaHastaChange,
                label = "Hasta",
                allowClear = true,
                modifier = Modifier.weight(1f),
            )
        }
        TextButton(
            onClick = onClear,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text("Mes actual", style = MaterialTheme.typography.labelMedium)
        }
    }
}
