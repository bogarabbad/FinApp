package com.bogarabbad.finapp.ui.cuentas

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import com.bogarabbad.finapp.ui.movimientos.MovimientoEditorSheet
import com.bogarabbad.finapp.ui.movimientos.TransferenciaEditorSheet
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
    onOpenDashboard: (cuentaId: Long, fechaDesde: String, fechaHasta: String) -> Unit = { _, _, _ -> },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var pendingAfectar by remember { mutableStateOf<CuentaSaldo?>(null) }
    var pendingAjuste by remember { mutableStateOf(false) }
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
                            onEsSaldoDisponibleChange = viewModel::setEsSaldoDisponible,
                            onAjusteSaldoChange = viewModel::setAjusteSaldo,
                            onAjustarSaldo = {
                                viewModel.setAjusteDescripcion("")
                                pendingAjuste = true
                            },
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
                                    onAfectar = { pendingAfectar = it },
                                    onAjustarSaldo = {
                                        viewModel.setAjusteDescripcion("")
                                        pendingAjuste = true
                                    },
                                )
                            }
                            CuentaDetalleTab.Movimientos -> {
                                MovimientosTabContent(
                                    state = state,
                                    currency = currency,
                                    viewModel = viewModel,
                                    onEditMovimiento = viewModel::startEditMovimiento,
                                    onOpenDashboard = {
                                        onOpenDashboard(
                                            state.cuentaId,
                                            state.kardexFechaDesde,
                                            state.kardexFechaHasta,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    state.editingMovimiento?.let { editing ->
        if (editing.esTransferencia) {
            TransferenciaEditorSheet(
                cuentas = state.cuentas,
                movimiento = editing,
                saving = state.isSavingMovimiento,
                onDismiss = viewModel::dismissEditMovimiento,
                onSave = viewModel::saveTransferencia,
                onDelete = { viewModel.deleteTransferencia(editing.id) },
            )
        } else {
            MovimientoEditorSheet(
                movimiento = editing,
                cuentas = state.cuentas,
                categorias = state.movimientoCategorias,
                saving = state.isSavingMovimiento,
                onDismiss = viewModel::dismissEditMovimiento,
                onSave = viewModel::saveEditMovimiento,
            )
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

    if (pendingAjuste) {
        val objetivo = state.ajusteSaldo.replace(',', '.').toDoubleOrNull()
        val diferencia = objetivo?.let { it - state.monto }
        AlertDialog(
            onDismissRequest = { if (!state.isAdjusting) pendingAjuste = false },
            title = { Text("Ajustar saldo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        if (diferencia != null && abs(diferencia) >= 0.000_000_1) {
                            val sentido = if (diferencia > 0) "entrada" else "salida"
                            "Se registrará una $sentido de ${currency.format(abs(diferencia))} " +
                                "para dejar el saldo contable en ${currency.format(objetivo)}."
                        } else {
                            "El saldo objetivo debe ser distinto al saldo contable actual."
                        },
                    )
                    OutlinedTextField(
                        value = state.ajusteDescripcion,
                        onValueChange = viewModel::setAjusteDescripcion,
                        label = { Text("Concepto del ajuste (opcional)") },
                        singleLine = true,
                        enabled = !state.isAdjusting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.ajustarSaldo()
                        pendingAjuste = false
                    },
                    enabled = state.canAjustarSaldo,
                ) { Text("Ajustar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingAjuste = false },
                    enabled = !state.isAdjusting,
                ) { Text("Cancelar") }
            },
        )
    }

    pendingAfectar?.let { saldo ->
        val sentido = if (saldo.estatusDireccion == 1) "entrada" else "salida"
        AlertDialog(
            onDismissRequest = { pendingAfectar = null },
            title = { Text("Afectar apartado") },
            text = {
                Text(
                    "Se registrará una $sentido de ${currency.format(saldo.monto)} " +
                        "en el kardex de esta cuenta. El saldo contable cambiará.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.afectarSaldo(saldo)
                        pendingAfectar = null
                    },
                    enabled = !state.isSaldoBusy,
                ) { Text("Afectar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingAfectar = null }) { Text("Cancelar") }
            },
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
                text = "Apartados",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Reserva dinero para un pago futuro. Resta del saldo disponible hasta afectarlo al kardex.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onAdd, enabled = enabled) {
            Icon(Icons.Default.Add, contentDescription = "Agregar apartado")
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
        tonalElevation = 0.dp,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.estatusNombre ?: item.estatusClave.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                    )
                    Text(
                        text = buildString {
                            append(if (item.afectado) "Afectado" else "Pendiente")
                            if (direccionLabel.isNotBlank()) {
                                append(" · ")
                                append(direccionLabel)
                            }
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
                Text(
                    text = montoLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when (item.estatusDireccion) {
                        1 -> MaterialTheme.colorScheme.primary
                        -1 -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            if (!item.afectado) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onAfectar,
                        enabled = !busy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text("Afectar", style = MaterialTheme.typography.labelMedium)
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
            Text(if (initial.id == 0L) "Nuevo apartado" else "Editar apartado")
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
    onEsSaldoDisponibleChange: (Boolean) -> Unit,
    onAjusteSaldoChange: (String) -> Unit,
    onAjustarSaldo: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = state.categorias
        .firstOrNull { it.id == state.categoriaId }
        ?.clave
        ?: "Sin tipo"

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (montoLabel != null) {
            Text(
                text = "Saldo disponible",
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = currency.format(state.saldoDisponibleNeto),
                style = OsnovaType.figureLarge,
                color = if (state.saldoDisponibleNeto < 0.0) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = "Saldo contable",
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = currency.format(state.monto),
                style = OsnovaType.figure,
                color = if (state.monto < 0.0) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            if (state.montoApartado > 0.0) {
                Text(
                    text = "Apartado ${currency.format(state.montoApartado)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "El disponible es el saldo contable menos los apartados pendientes. El contable se actualiza con el kardex.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = state.ajusteSaldo,
                    onValueChange = onAjusteSaldoChange,
                    label = { Text("Saldo objetivo") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OsnovaButton(
                    text = "Ajustar",
                    onClick = onAjustarSaldo,
                    enabled = state.canAjustarSaldo,
                    loading = state.isAdjusting,
                    style = OsnovaButtonStyle.Secondary,
                )
            }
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
                label = { Text("Tipo de cuenta") },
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
                    text = { Text("Sin tipo") },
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

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Checkbox(
                checked = state.esSaldoDisponible,
                onCheckedChange = onEsSaldoDisponibleChange,
            )
            Text(
                text = "Incluir en saldo disponible",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.clickable {
                    onEsSaldoDisponibleChange(!state.esSaldoDisponible)
                },
            )
        }
        Text(
            text = "Suma el saldo disponible de esta cuenta (contable menos apartados) al total disponible.",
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
    onAfectar: (CuentaSaldo) -> Unit,
    onAjustarSaldo: () -> Unit,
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
                onEsSaldoDisponibleChange = viewModel::setEsSaldoDisponible,
                onAjusteSaldoChange = viewModel::setAjusteSaldo,
                onAjustarSaldo = onAjustarSaldo,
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
                    message = "Aparta una cantidad para un pago futuro. El saldo disponible bajará en ese monto.",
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
                    onAfectar = { onAfectar(saldo) },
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
    onEditMovimiento: (Long) -> Unit,
    onOpenDashboard: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                text = "Movimientos",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = "Kardex de la cuenta. El dashboard abre las gráficas.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            OsnovaButton(
                text = "Dashboard",
                onClick = onOpenDashboard,
                style = OsnovaButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            KardexDateFilters(
                fechaDesde = state.kardexFechaDesde,
                fechaHasta = state.kardexFechaHasta,
                onFechaDesdeChange = viewModel::setKardexFechaDesde,
                onFechaHastaChange = viewModel::setKardexFechaHasta,
                onClear = viewModel::clearKardexFechas,
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Kardex",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = "Entradas, salidas y saldo.",
                style = MaterialTheme.typography.labelSmall,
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
                KardexRow(
                    linea = linea,
                    currency = currency,
                    onClick = { onEditMovimiento(linea.movimientoId) },
                )
            }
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

@Composable
private fun KardexRow(
    linea: CuentaKardexLinea,
    currency: NumberFormat,
    onClick: () -> Unit,
) {
    val esEntrada = linea.entrada > 0.0
    val monto = if (esEntrada) linea.entrada else linea.salida
    val montoLabel = if (esEntrada) {
        "+${currency.format(monto)}"
    } else {
        "−${currency.format(monto)}"
    }
    val titulo = when {
        linea.esTransferencia && esEntrada -> "Transferencia recibida"
        linea.esTransferencia -> "Transferencia enviada"
        else -> linea.concepto
    }
    val montoColor = when {
        linea.esTransferencia -> MaterialTheme.colorScheme.onSurface
        esEntrada -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }
    val saldoColor = if (linea.saldo < 0.0) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val meta = buildString {
        append(linea.fecha.orEmpty())
        when {
            linea.esTransferencia && !linea.contraparte.isNullOrBlank() -> {
                append(if (esEntrada) " · De " else " · A ")
                append(linea.contraparte)
            }
            linea.esTransferencia -> Unit
            else -> append(if (esEntrada) " · Entrada" else " · Salida")
        }
        if (!linea.descripcion.isNullOrBlank()) {
            append(" · ")
            append(linea.descripcion)
        }
    }

    Surface(
        onClick = onClick,
        tonalElevation = 0.dp,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = montoLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = montoColor,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = currency.format(linea.saldo),
                    style = MaterialTheme.typography.labelSmall,
                    color = saldoColor,
                )
            }
        }
    }
}
