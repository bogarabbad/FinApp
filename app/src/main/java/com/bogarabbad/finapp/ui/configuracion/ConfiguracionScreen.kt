package com.bogarabbad.finapp.ui.configuracion

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.settings.UiMode
import com.bogarabbad.finapp.ui.components.OsnovaCard
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.components.osnovaTick

@Composable
fun ConfiguracionScreen(
    viewModel: ConfiguracionViewModel,
    onOpenDiario: () -> Unit,
) {
    val uiMode by viewModel.uiMode.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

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
                onOpenDiario()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Diario",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Cómo te sientes. Solo texto y la hora del registro.",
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
