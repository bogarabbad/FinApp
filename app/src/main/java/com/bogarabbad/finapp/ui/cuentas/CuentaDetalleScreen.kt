package com.bogarabbad.finapp.ui.cuentas

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import com.bogarabbad.finapp.data.local.model.CuentaSaldo
import com.bogarabbad.finapp.data.local.model.CuentaSaldoEstatus
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val ColFecha = 118.dp
private val ColConcepto = 120.dp
private val ColDescripcion = 160.dp
private val ColMonto = 100.dp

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

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    LaunchedEffect(state.dataChanged) {
        if (state.dataChanged) onDataChanged()
    }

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
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            else -> {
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
                            montoLabel = if (!state.isNew) currency.format(state.monto) else null,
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

                    if (!state.isNew) {
                        item {
                            Spacer(Modifier.height(8.dp))
                            SaldosEnProcesoHeader(
                                enabled = !state.isSaldoBusy,
                                onAdd = viewModel::startCreateSaldo,
                            )
                        }

                        if (state.saldos.isEmpty()) {
                            item {
                                Text(
                                    text = "No hay saldos en proceso para esta cuenta.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    text = "Sin movimientos en el kardex.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            item {
                                KardexTable(
                                    lineas = state.kardex,
                                    currency = currency,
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
                style = MaterialTheme.typography.headlineSmall,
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
            OutlinedButton(
                onClick = onAjustarSaldo,
                enabled = state.canAjustarSaldo,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.isAdjusting) "Ajustando…" else "Ajustar saldo")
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

        Button(
            onClick = onSave,
            enabled = state.canSave,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.isSaving) "Guardando…" else "Guardar")
        }
        TextButton(
            onClick = onCancel,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Cancelar")
        }
    }
}

@Composable
private fun KardexTable(
    lineas: List<CuentaKardexLinea>,
    currency: NumberFormat,
) {
    val scroll = rememberScrollState()
    Surface(
        tonalElevation = 1.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.medium,
            ),
    ) {
        Column(
            modifier = Modifier
                .horizontalScroll(scroll)
                .padding(vertical = 4.dp),
        ) {
            KardexHeaderRow()
            HorizontalDivider()
            lineas.forEachIndexed { index, linea ->
                KardexDataRow(linea = linea, currency = currency)
                if (index < lineas.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun KardexHeaderRow() {
    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KardexHeaderCell("Fecha", ColFecha)
        KardexHeaderCell("Concepto", ColConcepto)
        KardexHeaderCell("Descripción", ColDescripcion)
        KardexHeaderCell("Entrada", ColMonto, TextAlign.End)
        KardexHeaderCell("Salida", ColMonto, TextAlign.End)
        KardexHeaderCell("Saldo", ColMonto, TextAlign.End)
    }
}

@Composable
private fun KardexDataRow(
    linea: CuentaKardexLinea,
    currency: NumberFormat,
) {
    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KardexCell(linea.fecha.orEmpty(), ColFecha)
        KardexCell(linea.concepto, ColConcepto)
        KardexCell(linea.descripcion.orEmpty().ifBlank { "—" }, ColDescripcion)
        KardexCell(
            text = if (linea.entrada > 0.0) currency.format(linea.entrada) else "—",
            width = ColMonto,
            align = TextAlign.End,
            color = if (linea.entrada > 0.0) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        KardexCell(
            text = if (linea.salida > 0.0) currency.format(linea.salida) else "—",
            width = ColMonto,
            align = TextAlign.End,
            color = if (linea.salida > 0.0) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        KardexCell(
            text = currency.format(linea.saldo),
            width = ColMonto,
            align = TextAlign.End,
            fontWeight = FontWeight.SemiBold,
            color = if (linea.saldo < 0.0) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun KardexHeaderCell(
    text: String,
    width: Dp,
    align: TextAlign = TextAlign.Start,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width),
    )
}

@Composable
private fun KardexCell(
    text: String,
    width: Dp,
    align: TextAlign = TextAlign.Start,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight? = null,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = fontWeight,
        color = color,
        textAlign = align,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width),
    )
}
