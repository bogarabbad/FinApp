package com.bogarabbad.finapp.ui.diario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.bogarabbad.finapp.data.local.model.DiarioEntrada
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaCard
import com.bogarabbad.finapp.ui.components.OsnovaEmptyState
import com.bogarabbad.finapp.ui.components.OsnovaMessageEffect
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.OsnovaShimmerList
import com.bogarabbad.finapp.ui.components.OsnovaSwipeRow
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.components.osnovaThreshold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiarioScreen(
    viewModel: DiarioViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.refresh()
        }
    }
    LaunchedEffect(state.refreshNonce) {
        refreshing = false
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
            state.isLoading && state.entradas.isEmpty() -> OsnovaShimmerList()
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OsnovaCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (state.isEditing) "Editar nota" else "Nueva nota",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (state.isEditing) {
                                    "Modifica el texto y guarda los cambios."
                                } else {
                                    "Registros o recordatorios útiles para más adelante."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = state.texto,
                                onValueChange = viewModel::setTexto,
                                label = { Text("Escribe tu nota…") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OsnovaButton(
                                text = if (state.isEditing) "Actualizar" else "Guardar",
                                onClick = viewModel::registrar,
                                enabled = state.canSubmit,
                                loading = state.isSaving,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (state.isEditing) {
                                OsnovaButton(
                                    text = "Cancelar edición",
                                    onClick = viewModel::cancelEdit,
                                    enabled = !state.isSaving,
                                    style = OsnovaButtonStyle.Text,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    if (state.entradas.isEmpty()) {
                        OsnovaEmptyState(
                            title = "Sin notas",
                            message = "Cuando guardes una nota o recordatorio, aparece aquí.",
                        )
                    } else {
                        Text(
                            text = "Recientes",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Toca para editar · desliza para eliminar.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        state.entradas.forEach { entrada ->
                            OsnovaSwipeRow(
                                enabled = !state.isSaving,
                                onSwipe = { viewModel.delete(entrada) },
                            ) {
                                DiarioEntradaRow(
                                    entrada = entrada,
                                    selected = state.editingId == entrada.id,
                                    onClick = {
                                        haptic.osnovaPress()
                                        viewModel.startEdit(entrada)
                                    },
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
private fun DiarioEntradaRow(
    entrada: DiarioEntrada,
    selected: Boolean,
    onClick: () -> Unit,
) {
    OsnovaPressableCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = entrada.creadoEn.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (selected) {
                Text(
                    text = "Editando",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Text(
            text = entrada.texto,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
