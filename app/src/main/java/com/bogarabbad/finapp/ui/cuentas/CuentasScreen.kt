package com.bogarabbad.finapp.ui.cuentas

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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

    val detalleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.refresh()
        }
    }

    CrudListScaffold(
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
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (item.esPrincipal) "${item.nombre} · Principal" else item.nombre,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    buildString {
                        append(item.clave)
                        item.categoriaClave?.let { append(" · "); append(it) }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!item.descripcion.isNullOrBlank()) {
                    Text(
                        item.descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
