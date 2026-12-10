package com.bogarabbad.finapp.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.bogarabbad.finapp.FinApp
import com.bogarabbad.finapp.data.local.model.BitacoraEntrada
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.DiarioEntrada
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaCard
import com.bogarabbad.finapp.ui.components.OsnovaEmptyState
import com.bogarabbad.finapp.ui.components.OsnovaFilterChip
import com.bogarabbad.finapp.ui.components.OsnovaMessageEffect
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.OsnovaShimmerList
import com.bogarabbad.finapp.ui.components.OsnovaSwipeRow
import com.bogarabbad.finapp.ui.components.amountToneForSaldo
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.components.osnovaThreshold
import com.bogarabbad.finapp.ui.theme.AzulOsnova
import com.bogarabbad.finapp.ui.theme.Coral
import com.bogarabbad.finapp.ui.theme.Grafito
import com.bogarabbad.finapp.ui.theme.LimaSenal
import com.bogarabbad.finapp.ui.theme.Niebla
import com.bogarabbad.finapp.ui.theme.OsnovaType
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenCuentas: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }
    val app = LocalContext.current.applicationContext as FinApp
    val bitacoraRevision by app.bitacoraPendientesRevision.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    var refreshing by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.refresh()
        }
    }
    LaunchedEffect(bitacoraRevision) {
        if (bitacoraRevision > 0L) {
            viewModel.refresh()
        }
    }
    LaunchedEffect(state.refreshNonce) {
        refreshing = false
    }
    LaunchedEffect(Unit) {
        entered = true
    }
    OsnovaMessageEffect(
        errorMessage = state.errorMessage,
        successMessage = state.successMessage,
    )

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            haptic.osnovaThreshold()
            refreshing = true
            viewModel.refresh()
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.isLoading && state.cuentas.isEmpty() -> OsnovaShimmerList()
            state.cuentas.isEmpty() -> {
                OsnovaEmptyState(
                    title = "Aún no hay cuentas",
                    message = "Crea la primera para registrar entradas y salidas.",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    actionLabel = "Ir a cuentas",
                    onAction = onOpenCuentas,
                )
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AnimatedVisibility(
                        visible = entered,
                        enter = fadeIn(tween(280)) + slideInVertically { it / 6 },
                    ) {
                        BalanceHero(
                            nombre = state.cuentaSeleccionada?.nombre ?: "Cuenta",
                            saldoLabel = state.cuentaSeleccionada?.let { currency.format(it.monto) },
                            saldo = state.cuentaSeleccionada?.monto,
                        )
                    }
                    AnimatedVisibility(
                        visible = state.bitacoraIdEnCurso != null,
                        enter = fadeIn(tween(220)) + slideInVertically { it / 5 },
                    ) {
                        OsnovaCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Clasificando una previa",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = {
                                    haptic.osnovaPress()
                                    viewModel.clearBitacoraEnCurso()
                                }) {
                                    Text("Limpiar")
                                }
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = entered,
                        enter = fadeIn(tween(320, delayMillis = 60)) + slideInVertically { it / 6 },
                    ) {
                        OsnovaCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Registro rápido",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Captura sobre la cuenta seleccionada.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                CuentaSelector(
                                    cuentas = state.cuentas,
                                    selectedId = state.cuentaId,
                                    onSelect = viewModel::setCuentaId,
                                )
                                CategoriaSelector(
                                    direccion = state.direccion,
                                    categorias = state.categoriasPorDireccion(state.direccion),
                                    selectedId = state.categoriaId,
                                    onDireccionSelect = viewModel::setDireccion,
                                    onCategoriaSelect = viewModel::setCategoriaId,
                                )
                                OutlinedTextField(
                                    value = state.descripcion,
                                    onValueChange = viewModel::setDescripcion,
                                    label = { Text("Descripción") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = state.monto,
                                    onValueChange = viewModel::setMonto,
                                    label = { Text("Monto") },
                                    singleLine = true,
                                    textStyle = OsnovaType.figure.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = MaterialTheme.typography.titleLarge.fontSize,
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OsnovaButton(
                                    text = "Crear movimiento",
                                    onClick = viewModel::crearMovimiento,
                                    enabled = state.canSubmit,
                                    loading = state.isSaving,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = entered,
                        enter = fadeIn(tween(320, delayMillis = 90)) + slideInVertically { it / 6 },
                    ) {
                        OsnovaCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Diario",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Cómo te sientes. Solo texto y la hora del registro.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = state.diarioTexto,
                                    onValueChange = viewModel::setDiarioTexto,
                                    label = { Text("Hoy me siento…") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OsnovaButton(
                                    text = "Registrar",
                                    onClick = viewModel::registrarDiario,
                                    enabled = state.canSubmitDiario,
                                    loading = state.isSavingDiario,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    if (state.diarioEntradas.isNotEmpty()) {
                        Text(
                            text = "Diario reciente",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Desliza para eliminar.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        state.diarioEntradas.forEach { entrada ->
                            OsnovaSwipeRow(
                                enabled = !state.isSavingDiario,
                                onSwipe = { viewModel.deleteDiario(entrada) },
                            ) {
                                DiarioEntradaRow(entrada = entrada)
                            }
                        }
                    }
                    if (state.pendientes.isNotEmpty()) {
                        Text(
                            text = "Bitácora pendiente",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Toca una previa para cargarla. Deslízala para eliminarla.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        state.pendientes.forEach { entrada ->
                            OsnovaSwipeRow(
                                enabled = !state.isSaving,
                                onSwipe = { viewModel.deletePendiente(entrada) },
                            ) {
                                BitacoraPendienteRow(
                                    item = entrada,
                                    montoLabel = currency.format(entrada.monto),
                                    selected = state.bitacoraIdEnCurso == entrada.id,
                                    busy = state.isSaving,
                                    onSelect = { viewModel.cargarBitacoraEnFormulario(entrada) },
                                    onDelete = { viewModel.deletePendiente(entrada) },
                                )
                            }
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
private fun BalanceHero(
    nombre: String,
    saldoLabel: String?,
    saldo: Double?,
) {
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        color = Grafito,
        contentColor = Niebla,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.labelMedium,
                    color = AzulOsnova,
                )
                Text(
                    text = "Saldo",
                    style = MaterialTheme.typography.labelSmall,
                    color = Niebla,
                )
            }
            Text(
                text = saldoLabel ?: "—",
                style = OsnovaType.figure,
                color = when {
                    saldo == null -> Niebla
                    saldo < 0.0 -> Coral
                    saldo > 0.0 -> LimaSenal
                    else -> Niebla
                },
            )
        }
    }
}

@Composable
private fun DiarioEntradaRow(
    entrada: DiarioEntrada,
) {
    OsnovaCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = entrada.creadoEn.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = entrada.texto,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun BitacoraPendienteRow(
    item: BitacoraEntrada,
    montoLabel: String,
    selected: Boolean,
    busy: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    OsnovaPressableCard(
        onClick = onSelect,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.descripcion?.takeIf { it.isNotBlank() } ?: "Sin descripción",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                )
                Text(
                    text = if (selected) "En el formulario" else item.creadoEn.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) AzulOsnova else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            OsnovaAmount(text = montoLabel, tone = amountToneForSaldo(item.monto))
            IconButton(
                onClick = {
                    haptic.osnovaPress()
                    onDelete()
                },
                enabled = !busy,
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = "Eliminar")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CuentaSelector(
    cuentas: List<Cuenta>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = cuentas.firstOrNull { it.id == selectedId }
    val label = when {
        selected == null -> "Selecciona una cuenta"
        selected.esPrincipal -> "${selected.nombre} · Principal"
        else -> selected.nombre
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Cuenta") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            cuentas.forEach { cuenta ->
                DropdownMenuItem(
                    text = {
                        Text(
                            if (cuenta.esPrincipal) "${cuenta.nombre} · Principal"
                            else cuenta.nombre,
                        )
                    },
                    onClick = {
                        onSelect(cuenta.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoriaSelector(
    direccion: Int,
    categorias: List<MovimientoCategoria>,
    selectedId: Long?,
    onDireccionSelect: (Int) -> Unit,
    onCategoriaSelect: (Long) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = categorias.firstOrNull { it.id == selectedId }
    val label = selected?.nombre ?: "Selecciona categoría"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OsnovaFilterChip(
                label = "Entrada",
                selected = direccion == 1,
                onClick = { onDireccionSelect(1) },
            )
            OsnovaFilterChip(
                label = "Salida",
                selected = direccion == -1,
                onClick = { onDireccionSelect(-1) },
            )
        }
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
        ) {
            OutlinedTextField(
                value = label,
                onValueChange = {},
                readOnly = true,
                enabled = categorias.isNotEmpty(),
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
                categorias.forEach { categoria ->
                    DropdownMenuItem(
                        text = { Text(categoria.nombre) },
                        onClick = {
                            onCategoriaSelect(categoria.id)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
