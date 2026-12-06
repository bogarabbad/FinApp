package com.bogarabbad.finapp.ui.cuentas

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import com.bogarabbad.finapp.data.local.model.CuentaMetricasConcepto
import com.bogarabbad.finapp.data.local.model.CuentaMetricasDia
import com.bogarabbad.finapp.data.local.model.CuentaSaldo
import com.bogarabbad.finapp.data.local.model.CuentaSaldoEstatus
import com.bogarabbad.finapp.ui.components.DateField
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaAmountTone
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaEmptyState
import com.bogarabbad.finapp.ui.components.OsnovaMessageEffect
import com.bogarabbad.finapp.ui.components.OsnovaShimmerList
import com.bogarabbad.finapp.ui.components.OsnovaTabRow
import com.bogarabbad.finapp.ui.theme.OsnovaType
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private enum class CuentaDetalleTab(val label: String) {
    Cuenta("Cuenta"),
    Movimientos("Movimientos"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CuentaDetalleScreen(
    viewModel: CuentaDetalleViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onDataChanged: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = CuentaDetalleTab.entries

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    LaunchedEffect(state.dataChanged) {
        if (state.dataChanged) onDataChanged()
    }
    OsnovaMessageEffect(
        errorMessage = state.errorMessage,
        successMessage = state.successMessage,
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (state.isNew) "Nueva cuenta" else "Detalle de cuenta")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Regresar",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    OsnovaShimmerList()
                }
            }
            state.isNew -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = 24.dp,
                        end = 24.dp,
                        top = 16.dp,
                        bottom = 32.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        CuentaDetalleForm(
                            state = state,
                            montoLabel = null,
                            currency = currency,
                            onClaveChange = viewModel::setClave,
                            onNombreChange = viewModel::setNombre,
                            onDescripcionChange = viewModel::setDescripcion,
                            onCategoriaChange = viewModel::setCategoriaId,
                            onEsPrincipalChange = viewModel::setEsPrincipal,
                            onPermiteNegativosChange = viewModel::setPermiteNegativos,
                            onAjusteSaldoChange = viewModel::setAjusteSaldo,
                            onAjusteDescripcionChange = viewModel::setAjusteDescripcion,
                            onAjustarSaldo = viewModel::ajustarSaldo,
                            onSave = viewModel::save,
                            onCancel = onBack,
                        )
                    }
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    OsnovaTabRow(
                        tabs = tabs.map { it.label },
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                    )
                    AnimatedContent(
                        targetState = tabs[selectedTab],
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier.weight(1f),
                        label = "cuentaDetalleTab",
                    ) { tab ->
                        when (tab) {
                            CuentaDetalleTab.Cuenta -> {
                                CuentaTabContent(
                                    state = state,
                                    currency = currency,
                                    viewModel = viewModel,
                                    onBack = onBack,
                                )
                            }
                            CuentaDetalleTab.Movimientos -> {
                                MovimientosTabContent(
                                    state = state,
                                    currency = currency,
                                    viewModel = viewModel,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showSaldoEditor && state.editingSaldo != null) {
        CuentaSaldoEditorDialog(
            initial = state.editingSaldo!!,
            estatus = state.saldosEstatus,
            busy = state.isSaldoBusy,
            onDismiss = viewModel::dismissSaldoEditor,
            onSave = viewModel::saveSaldo,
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
private fun SaldosEnProcesoHeader(
    enabled: Boolean,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Saldos en proceso",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Apartados pendientes. Al afectarlos se registran en el kardex.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onAdd, enabled = enabled) {
            Icon(Icons.Default.Add, contentDescription = "Agregar saldo")
        }
    }
}

@Composable
private fun CuentaSaldoRow(
    item: CuentaSaldo,
    montoLabel: String,
    busy: Boolean,
    onEdit: () -> Unit,
    onAfectar: () -> Unit,
    onDelete: () -> Unit,
) {
    val direccionLabel = when (item.estatusDireccion) {
        1 -> "Entrada"
        -1 -> "Salida"
        else -> ""
    }

    Surface(
        tonalElevation = 1.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!item.afectado) {
                    Modifier.clickable(enabled = !busy, onClick = onEdit)
                } else {
                    Modifier
                },
            ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.estatusNombre ?: item.estatusClave.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = buildString {
                            append(if (item.afectado) "Afectado" else "Pendiente")
                            if (direccionLabel.isNotBlank()) {
                                append(" · ")
                                append(direccionLabel)
                            }
                            item.creadoEn?.let {
                                append(" · ")
                                append(it)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!item.descripcion.isNullOrBlank()) {
                        Text(
                            text = item.descripcion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = montoLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = when (item.estatusDireccion) {
                        1 -> MaterialTheme.colorScheme.primary
                        -1 -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            if (!item.afectado) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onAfectar, enabled = !busy) {
                        Text("Afectar")
                    }
                    IconButton(onClick = onDelete, enabled = !busy) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                    }
                }
            } else {
                Text(
                    text = "Movimiento #${item.movimientoId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CuentaSaldoEditorDialog(
    initial: CuentaSaldo,
    estatus: List<CuentaSaldoEstatus>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (estatusId: Long, monto: String, descripcion: String) -> Unit,
) {
    var estatusId by remember(initial.id) {
        mutableLongStateOf(
            initial.estatusId.takeIf { it > 0L }
                ?: estatus.firstOrNull()?.id
                ?: 0L,
        )
    }
    var monto by remember(initial.id) {
        mutableStateOf(
            if (initial.monto > 0.0) {
                if (initial.monto == initial.monto.toLong().toDouble()) {
                    initial.monto.toLong().toString()
                } else {
                    initial.monto.toString()
                }
            } else {
                ""
            },
        )
    }
    var descripcion by remember(initial.id) {
        mutableStateOf(initial.descripcion.orEmpty())
    }
    var expanded by remember { mutableStateOf(false) }
    val selectedEstatus = estatus.firstOrNull { it.id == estatusId }
    val selectedLabel = selectedEstatus?.let {
        val sentido = if (it.direccion == 1) "Entrada" else "Salida"
        "${it.nombre} · $sentido"
    } ?: "Selecciona estatus"

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(if (initial.id == 0L) "Nuevo saldo en proceso" else "Editar saldo")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { if (!busy) expanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedLabel,
                        onValueChange = {},
                        readOnly = true,
                        enabled = !busy,
                        label = { Text("Estatus") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        estatus.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    val sentido =
                                        if (item.direccion == 1) "Entrada" else "Salida"
                                    Text("${item.nombre} · $sentido")
                                },
                                onClick = {
                                    estatusId = item.id
                                    expanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = monto,
                    onValueChange = {
                        monto = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                    },
                    label = { Text("Monto") },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text("Descripción") },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(estatusId, monto, descripcion) },
                enabled = !busy &&
                    estatusId > 0L &&
                    (monto.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0,
            ) { Text(if (busy) "Guardando…" else "Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancelar") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CuentaDetalleForm(
    state: CuentaDetalleUiState,
    montoLabel: String?,
    currency: NumberFormat,
    onClaveChange: (String) -> Unit,
    onNombreChange: (String) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onCategoriaChange: (Long?) -> Unit,
    onEsPrincipalChange: (Boolean) -> Unit,
    onPermiteNegativosChange: (Boolean) -> Unit,
    onAjusteSaldoChange: (String) -> Unit,
    onAjusteDescripcionChange: (String) -> Unit,
    onAjustarSaldo: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = state.categorias
        .firstOrNull { it.id == state.categoriaId }
        ?.clave
        ?: "Sin categoría"
    val ajusteObjetivo = state.ajusteSaldo.replace(',', '.').toDoubleOrNull()
    val ajusteDiferencia = ajusteObjetivo?.let { it - state.monto }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (montoLabel != null) {
            Text(
                text = "Saldo contable",
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = montoLabel,
                style = OsnovaType.figureLarge,
                color = if (state.monto < 0.0) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = "El saldo no se edita manualmente; se actualiza con los movimientos del kardex.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Ajuste de saldo",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Indica el saldo deseado. Se generará un movimiento de entrada o salida por la diferencia.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = state.ajusteSaldo,
                onValueChange = onAjusteSaldoChange,
                label = { Text("Saldo objetivo") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.ajusteDescripcion,
                onValueChange = onAjusteDescripcionChange,
                label = { Text("Concepto del ajuste (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (ajusteDiferencia != null && abs(ajusteDiferencia) >= 0.000_000_1) {
                val esEntrada = ajusteDiferencia > 0
                Text(
                    text = buildString {
                        append("Se registrará una ")
                        append(if (esEntrada) "entrada" else "salida")
                        append(" de ")
                        append(currency.format(abs(ajusteDiferencia)))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (esEntrada) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
            OsnovaButton(
                text = "Ajustar saldo",
                onClick = onAjustarSaldo,
                enabled = state.canAjustarSaldo,
                loading = state.isAdjusting,
                style = OsnovaButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = state.clave,
            onValueChange = onClaveChange,
            label = { Text("Clave") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.nombre,
            onValueChange = onNombreChange,
            label = { Text("Nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.descripcion,
            onValueChange = onDescripcionChange,
            label = { Text("Descripción") },
            modifier = Modifier.fillMaxWidth(),
        )

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
        ) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                label = { Text("Categoría") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Sin categoría") },
                    onClick = {
                        onCategoriaChange(null)
                        expanded = false
                    },
                )
                state.categorias.forEach { categoria ->
                    DropdownMenuItem(
                        text = { Text(categoria.clave) },
                        onClick = {
                            onCategoriaChange(categoria.id)
                            expanded = false
                        },
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Checkbox(
                checked = state.esPrincipal,
                onCheckedChange = onEsPrincipalChange,
            )
            Text(
                text = "Cuenta principal",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.clickable { onEsPrincipalChange(!state.esPrincipal) },
            )
        }
        Text(
            text = "Solo puede haber una principal; al marcarla se desmarca la anterior.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Checkbox(
                checked = state.permiteNegativos,
                onCheckedChange = onPermiteNegativosChange,
            )
            Text(
                text = "Permitir saldo negativo",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.clickable {
                    onPermiteNegativosChange(!state.permiteNegativos)
                },
            )
        }
        Text(
            text = "Si está desactivado, no se podrán registrar movimientos que dejen el saldo por debajo de cero.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OsnovaButton(
            text = "Guardar",
            onClick = onSave,
            enabled = state.canSave,
            loading = state.isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
        OsnovaButton(
            text = "Cancelar",
            onClick = onCancel,
            enabled = !state.isSaving,
            style = OsnovaButtonStyle.Text,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CuentaTabContent(
    state: CuentaDetalleUiState,
    currency: NumberFormat,
    viewModel: CuentaDetalleViewModel,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 24.dp,
            end = 24.dp,
            top = 16.dp,
            bottom = 32.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            CuentaDetalleForm(
                state = state,
                montoLabel = currency.format(state.monto),
                currency = currency,
                onClaveChange = viewModel::setClave,
                onNombreChange = viewModel::setNombre,
                onDescripcionChange = viewModel::setDescripcion,
                onCategoriaChange = viewModel::setCategoriaId,
                onEsPrincipalChange = viewModel::setEsPrincipal,
                onPermiteNegativosChange = viewModel::setPermiteNegativos,
                onAjusteSaldoChange = viewModel::setAjusteSaldo,
                onAjusteDescripcionChange = viewModel::setAjusteDescripcion,
                onAjustarSaldo = viewModel::ajustarSaldo,
                onSave = viewModel::save,
                onCancel = onBack,
            )
        }
        item {
            Spacer(Modifier.height(8.dp))
            SaldosEnProcesoHeader(
                enabled = !state.isSaldoBusy,
                onAdd = viewModel::startCreateSaldo,
            )
        }
        if (state.saldos.isEmpty()) {
            item {
                OsnovaEmptyState(
                    title = "Sin apartados",
                    message = "No hay saldos en proceso para esta cuenta.",
                )
            }
        } else {
            items(
                count = state.saldos.size,
                key = { index -> "saldo-${state.saldos[index].id}" },
            ) { index ->
                val saldo = state.saldos[index]
                CuentaSaldoRow(
                    item = saldo,
                    montoLabel = currency.format(saldo.monto),
                    busy = state.isSaldoBusy,
                    onEdit = { viewModel.startEditSaldo(saldo) },
                    onAfectar = { viewModel.afectarSaldo(saldo) },
                    onDelete = { viewModel.deleteSaldo(saldo) },
                )
            }
        }
    }
}

@Composable
private fun MovimientosTabContent(
    state: CuentaDetalleUiState,
    currency: NumberFormat,
    viewModel: CuentaDetalleViewModel,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 24.dp,
            end = 24.dp,
            top = 16.dp,
            bottom = 32.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Métricas y kardex",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Filtra por rango de fechas para ver ingresos, egresos y el historial.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            KardexDateFilters(
                fechaDesde = state.kardexFechaDesde,
                fechaHasta = state.kardexFechaHasta,
                onFechaDesdeChange = viewModel::setKardexFechaDesde,
                onFechaHastaChange = viewModel::setKardexFechaHasta,
                onClear = viewModel::clearKardexFechas,
            )
        }

        item {
            MetricasTotalesRow(
                ingresos = state.totalIngresos,
                egresos = state.totalEgresos,
                currency = currency,
            )
        }

        item {
            Text(
                text = "Por día",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (state.metricasPorDia.isEmpty()) {
            item {
                Text(
                    text = "Sin movimientos en el rango seleccionado.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(
                items = state.metricasPorDia,
                key = { "dia-${it.fecha}" },
            ) { dia ->
                MetricasDiaRow(dia = dia, currency = currency)
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Gasto por concepto",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (state.gastosPorConcepto.isEmpty()) {
            item {
                Text(
                    text = "Sin egresos en el rango.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(
                items = state.gastosPorConcepto,
                key = { "gasto-${it.concepto}" },
            ) { item ->
                MetricasConceptoRow(
                    item = item,
                    currency = currency,
                    isGasto = true,
                )
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Ingreso por concepto",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (state.ingresosPorConcepto.isEmpty()) {
            item {
                Text(
                    text = "Sin ingresos en el rango.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(
                items = state.ingresosPorConcepto,
                key = { "ingreso-${it.concepto}" },
            ) { item ->
                MetricasConceptoRow(
                    item = item,
                    currency = currency,
                    isGasto = false,
                )
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Kardex",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Historial de entradas, salidas y saldo acumulado.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.kardex.isEmpty()) {
            item {
                Text(
                    text = "Sin movimientos en el rango seleccionado.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(
                items = state.kardex.asReversed(),
                key = { "kardex-${it.movimientoId}" },
            ) { linea ->
                KardexRow(linea = linea, currency = currency)
            }
        }
    }
}

@Composable
private fun MetricasTotalesRow(
    ingresos: Double,
    egresos: Double,
    currency: NumberFormat,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            tonalElevation = 1.dp,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.weight(1f),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Ingresos",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = currency.format(ingresos),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Surface(
            tonalElevation = 1.dp,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.weight(1f),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Egresos",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = currency.format(egresos),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun MetricasDiaRow(
    dia: CuentaMetricasDia,
    currency: NumberFormat,
) {
    Surface(
        tonalElevation = 1.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = dia.fecha,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Ingresos: ${currency.format(dia.ingresos)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Egresos: ${currency.format(dia.egresos)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun MetricasConceptoRow(
    item: CuentaMetricasConcepto,
    currency: NumberFormat,
    isGasto: Boolean,
) {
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
                    text = item.concepto,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "${item.movimientos} movimiento${if (item.movimientos == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = currency.format(item.monto),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isGasto) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        }
    }
}

@Composable
private fun KardexDateFilters(
    fechaDesde: String,
    fechaHasta: String,
    onFechaDesdeChange: (String) -> Unit,
    onFechaHastaChange: (String) -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
        TextButton(onClick = onClear) {
            Text("Mes actual")
        }
    }
}

@Composable
private fun KardexRow(
    linea: CuentaKardexLinea,
    currency: NumberFormat,
) {
    val esEntrada = linea.entrada > 0.0
    val monto = if (esEntrada) linea.entrada else linea.salida
    val montoLabel = if (esEntrada) {
        "+${currency.format(monto)}"
    } else {
        "−${currency.format(monto)}"
    }
    val montoColor = if (esEntrada) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }
    val saldoColor = if (linea.saldo < 0.0) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        tonalElevation = 1.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = linea.concepto,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!linea.descripcion.isNullOrBlank()) {
                        Text(
                            text = linea.descripcion,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = linea.fecha.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Monto",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = montoLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = montoColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (esEntrada) "Entrada" else "Salida",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Saldo: ${currency.format(linea.saldo)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = saldoColor,
                )
            }
        }
    }
}
