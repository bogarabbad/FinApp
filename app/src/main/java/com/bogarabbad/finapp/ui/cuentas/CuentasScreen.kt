package com.bogarabbad.finapp.ui.cuentas

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
        emptyMessage = "No hay cuentas. Agrega la primera.",
        itemKey = { it.id },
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
    Surface(
        tonalElevation = 1.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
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
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = montoLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (item.monto < 0.0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                    }
                }
            }
        }
    }
}
