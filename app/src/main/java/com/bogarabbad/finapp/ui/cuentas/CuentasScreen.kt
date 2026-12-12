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
                saldoLabel = currency.format(state.saldoNeto),
                saldo = state.saldoNeto,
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
                montoLabel = currency.format(item.monto),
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
    saldoLabel: String,
    saldo: Double,
    cuentas: Int,
    modifier: Modifier = Modifier,
) {
    val detalle = when (cuentas) {
        1 -> "1 cuenta"
        else -> "$cuentas cuentas"
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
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
                    text = "Saldo neto",
                    style = MaterialTheme.typography.labelMedium,
                    color = AzulOsnova,
                )
                Text(
                    text = detalle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Niebla,
                )
            }
            Text(
                text = saldoLabel,
                style = OsnovaType.figure,
                color = when {
                    saldo < 0.0 -> Coral
                    saldo > 0.0 -> LimaSenal
                    else -> Niebla
                },
            )
        }
    }
}

@Composable
private fun CuentaRow(
    item: Cuenta,
    montoLabel: String,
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
                    text = if (item.esPrincipal) "${item.nombre} · Principal" else item.nombre,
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
            OsnovaAmount(text = montoLabel, tone = amountToneForSaldo(item.monto))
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
