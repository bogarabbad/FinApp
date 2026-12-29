package com.bogarabbad.finapp.ui.cuentas

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.db.SeedData
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.ui.components.CrudListScaffold
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.amountToneForSaldo
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.theme.AzulOsnova
import com.bogarabbad.finapp.ui.theme.Coral
import com.bogarabbad.finapp.ui.theme.Grafito
import com.bogarabbad.finapp.ui.theme.LimaSenal
import com.bogarabbad.finapp.ui.theme.Niebla
import com.bogarabbad.finapp.ui.theme.OsnovaType
import androidx.compose.ui.platform.LocalHapticFeedback
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CuentasScreen(
    viewModel: CuentasViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<Cuenta?>(null) }
    val context = LocalContext.current
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    val detalleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.refresh()
        }
    }

    val mostrarSaldo = !(state.isLoading && state.items.isEmpty())
    Column(modifier = Modifier.fillMaxSize()) {
        if (mostrarSaldo) {
            SaldoNetoCuentas(
                disponibleLabel = currency.format(state.saldoDisponible),
                disponible = state.saldoDisponible,
                disponibles = state.cuentasDisponibles,
                netoLabel = currency.format(state.saldoNeto),
                neto = state.saldoNeto,
                cuentas = state.items.size,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        CrudListScaffold(
            modifier = Modifier.weight(1f),
            items = state.items,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onClearError = viewModel::clearError,
            onAddClick = {
                detalleLauncher.launch(CuentaDetalleActivity.intent(context))
            },
            emptyTitle = "Sin cuentas",
            emptyMessage = "Agrega la primera para llevar su saldo.",
            emptyIcon = Icons.Outlined.AccountBalanceWallet,
            itemKey = { it.id },
            onRefresh = viewModel::refresh,
            refreshNonce = state.refreshNonce,
            canSwipeDelete = { !SeedData.isProtectedCuenta(it.id) },
            onSwipeDelete = { pendingDelete = it },
        ) { item ->
            CuentaRow(
                item = item,
                disponibleLabel = currency.format(item.saldoDisponibleNeto),
                contableLabel = currency.format(item.monto),
                apartadoLabel = currency.format(item.montoApartado),
                canDelete = !SeedData.isProtectedCuenta(item.id),
                onClick = {
                    detalleLauncher.launch(CuentaDetalleActivity.intent(context, item.id))
                },
                onDelete = { pendingDelete = item },
            )
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar cuenta") },
            text = { Text("¿Eliminar \"${item.nombre}\"?") },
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
private fun SaldoNetoCuentas(
    disponibleLabel: String,
    disponible: Double,
    disponibles: Int,
    netoLabel: String,
    neto: Double,
    cuentas: Int,
    modifier: Modifier = Modifier,
) {
    val detalleDisponible = when (disponibles) {
        1 -> "1 cuenta · menos apartados"
        else -> "$disponibles cuentas · menos apartados"
    }
    val detalleNeto = when (cuentas) {
        1 -> "Saldo contable · 1 cuenta"
        else -> "Saldo contable · $cuentas cuentas"
    }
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
                        text = detalleDisponible,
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
                    text = detalleNeto,
                    style = MaterialTheme.typography.labelSmall,
                    color = Niebla,
                )
                Text(
                    text = netoLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        neto < 0.0 -> Coral
                        neto > 0.0 -> LimaSenal
                        else -> Niebla
                    },
                )
            }
        }
    }
}

@Composable
private fun CuentaRow(
    item: Cuenta,
    disponibleLabel: String,
    contableLabel: String,
    apartadoLabel: String,
    canDelete: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    OsnovaPressableCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = buildString {
                        append(item.nombre)
                        if (item.esPrincipal) append(" · Principal")
                        if (item.esSaldoDisponible) append(" · Disponible")
                        if (item.montoApartado > 0.0) {
                            append(" · Apartado ")
                            append(apartadoLabel)
                        }
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
                Text(
                    buildString {
                        append(item.clave)
                        item.categoriaClave?.let { append(" · "); append(it) }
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
            Column(horizontalAlignment = Alignment.End) {
                OsnovaAmount(
                    text = disponibleLabel,
                    tone = amountToneForSaldo(item.saldoDisponibleNeto),
                )
                Text(
                    text = "Contable $contableLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (canDelete) {
                IconButton(onClick = {
                    haptic.osnovaPress()
                    onDelete()
                }) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Eliminar")
                }
            }
        }
    }
}
