package com.bogarabbad.finapp.ui.configuracion

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.settings.UiMode
import com.bogarabbad.finapp.ui.components.OsnovaCard
import com.bogarabbad.finapp.ui.components.OsnovaMessageEffect
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.components.osnovaTick

@Composable
fun ConfiguracionScreen(
    viewModel: ConfiguracionViewModel,
    onOpenNotas: () -> Unit,
) {
    val uiMode by viewModel.uiMode.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) viewModel.exportTo(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.prepareImport(uri)
    }

    OsnovaMessageEffect(
        errorMessage = uiState.errorMessage,
        successMessage = uiState.successMessage,
    )

    LaunchedEffect(uiState.importCompleted) {
        if (uiState.importCompleted) {
            (context as? Activity)?.recreate()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Opciones",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = "Accesos y preferencias de FinApp.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OsnovaPressableCard(
            onClick = {
                haptic.osnovaPress()
                onOpenNotas()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Notas",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Registros y recordatorios útiles para más adelante.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = "Datos",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = "Guarda un ZIP con todo lo de la app. Sirve para recargarlo después y para analizarlo en la computadora.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OsnovaPressableCard(
            onClick = {
                if (!uiState.busy) {
                    haptic.osnovaPress()
                    exportLauncher.launch(viewModel.suggestedExportName())
                }
            },
            enabled = !uiState.busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Exportar datos",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Crea un ZIP con el respaldo y archivos CSV para Excel o Python.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OsnovaPressableCard(
            onClick = {
                if (!uiState.busy) {
                    haptic.osnovaPress()
                    importLauncher.launch(
                        arrayOf(
                            "application/zip",
                            "application/x-zip-compressed",
                            "application/json",
                            "*/*",
                        ),
                    )
                }
            },
            enabled = !uiState.busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Cargar respaldo",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Reemplaza los datos de este dispositivo con un ZIP o JSON exportado antes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = uiState.busy,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Text(
                text = "Trabajando con tus datos…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = !uiState.successMessage.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Text(
                text = uiState.successMessage.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = "Apariencia",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = "Elige cómo se ve FinApp en este dispositivo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Crossfade(targetState = uiMode, label = "uiModePreview") { mode ->
            OsnovaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (mode == UiMode.DARK) "Oscuro" else "Claro",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = if (mode == UiMode.DARK) {
                        "Grafito de fondo, Azul Osnova en los acentos."
                    } else {
                        "Niebla de fondo, Azul Osnova profundo en los botones."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        UiModeOption(
            label = "Claro",
            detail = "Fondos en Niebla y texto en Carbón.",
            selected = uiMode == UiMode.LIGHT,
            onClick = {
                if (uiMode != UiMode.LIGHT) {
                    haptic.osnovaTick()
                    viewModel.setUiMode(UiMode.LIGHT)
                }
            },
        )
        UiModeOption(
            label = "Oscuro",
            detail = "Fondos en Grafito y texto en blanco.",
            selected = uiMode == UiMode.DARK,
            onClick = {
                if (uiMode != UiMode.DARK) {
                    haptic.osnovaTick()
                    viewModel.setUiMode(UiMode.DARK)
                }
            },
        )
    }

    val preview = uiState.pendingPreview
    if (preview != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text("Cargar respaldo") },
            text = {
                Text(
                    "Este archivo tiene ${preview.cuentas} cuentas, " +
                        "${preview.movimientos} movimientos, " +
                        "${preview.planeados} planeados y ${preview.notas} notas. " +
                        "Al cargarlo se reemplazan los datos actuales de este dispositivo.",
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmImport) { Text("Cargar") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelImport) { Text("Cancelar") }
            },
        )
    }

    if (uiState.errorMessage != null) {
        AlertDialog(
            onDismissRequest = viewModel::clearMessages,
            title = { Text("Aviso") },
            text = { Text(uiState.errorMessage.orEmpty()) },
            confirmButton = {
                TextButton(onClick = viewModel::clearMessages) { Text("OK") }
            },
        )
    }
}

@Composable
private fun UiModeOption(
    label: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    OsnovaPressableCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Text(
            text = if (selected) "Activo · $detail" else detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
