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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.ui.components.CrudListScaffold
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.amountTone
import com.bogarabbad.finapp.ui.theme.Coral
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ApartadosScreen(
    viewModel: ApartadosViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }
    val detalleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) viewModel.refresh()
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!(state.isLoading && state.items.isEmpty())) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Reservado en apartados",
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = currency.format(state.totalReservado),
                    style = MaterialTheme.typography.titleLarge,
                    color = Coral,
                )
                Text(
                    text = "Toca un apartado para editarlo en el detalle de su cuenta.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        CrudListScaffold(
            modifier = Modifier.weight(1f),
            items = state.items,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onClearError = viewModel::clearError,
            onAddClick = null,
            emptyTitle = "Sin apartados",
            emptyMessage = "Abre una cuenta y aparta una cantidad para un pago futuro.",
            emptyIcon = Icons.Outlined.Savings,
            itemKey = { it.saldo.id },
            onRefresh = viewModel::refresh,
            refreshNonce = state.refreshNonce,
        ) { item ->
            ApartadoRow(
                item = item,
                montoLabel = currency.format(item.saldo.monto),
                onClick = {
                    detalleLauncher.launch(
                        CuentaDetalleActivity.intent(context, item.cuentaId),
                    )
                },
            )
        }
    }
}

@Composable
private fun ApartadoRow(
    item: ApartadoListItem,
    montoLabel: String,
    onClick: () -> Unit,
) {
    val saldo = item.saldo
    OsnovaPressableCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (saldo.reservaSaldo) Coral else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = saldo.descripcion?.takeIf { it.isNotBlank() }
                        ?: saldo.estatusNombre
                        ?: "Apartado",
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
                Text(
                    text = buildString {
                        append(item.cuentaNombre)
                        if (item.cuentaClave.isNotBlank()) {
                            append(" · ")
                            append(item.cuentaClave)
                        }
                        saldo.estatusNombre?.let {
                            append(" · ")
                            append(it)
                        }
                        append(
                            if (saldo.estatusDireccion == 1) " · Entrada" else " · Salida",
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
            OsnovaAmount(
                text = montoLabel,
                tone = amountTone(saldo.estatusDireccion),
            )
        }
    }
}
