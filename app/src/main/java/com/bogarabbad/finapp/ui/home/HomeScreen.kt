package com.bogarabbad.finapp.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }

    // El ViewModel sobrevive al navegar; recargar categorías/cuentas al volver a Inicio.
    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    if (state.isLoading && state.cuentas.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Registro rápido",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "Captura un movimiento sobre la cuenta seleccionada.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        CuentaSelector(
            cuentas = state.cuentas,
            selectedId = state.cuentaId,
            saldo = state.cuentaSeleccionada?.monto,
            saldoLabel = state.cuentaSeleccionada?.let { currency.format(it.monto) },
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
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = viewModel::crearMovimiento,
            enabled = state.canSubmit,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.isSaving) "Guardando…" else "Crear movimiento")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CuentaSelector(
    cuentas: List<Cuenta>,
    selectedId: Long?,
    saldo: Double?,
    saldoLabel: String?,
    onSelect: (Long) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = cuentas.firstOrNull { it.id == selectedId }
    val label = when {
        selected == null -> "Selecciona una cuenta"
        selected.esPrincipal -> "${selected.nombre} · Principal"
        else -> selected.nombre
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Cuenta", style = MaterialTheme.typography.labelLarge)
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
        if (saldoLabel != null && saldo != null) {
            Text(
                text = "Saldo contable: $saldoLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = if (saldo < 0.0) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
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
        Text("Tipo de movimiento", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            FilterChip(
                selected = direccion == 1,
                onClick = { onDireccionSelect(1) },
                label = { Text("Entrada") },
            )
            FilterChip(
                selected = direccion == -1,
                onClick = { onDireccionSelect(-1) },
                label = { Text("Salida") },
            )
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it },
                modifier = Modifier.weight(1f),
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
}
