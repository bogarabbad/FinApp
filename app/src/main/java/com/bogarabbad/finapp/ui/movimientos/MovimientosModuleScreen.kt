package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bogarabbad.finapp.ui.AppViewModelFactory
import com.bogarabbad.finapp.ui.components.OsnovaTabRow

private enum class MovimientosTab(val label: String) {
    Movimientos("Movimientos"),
    Dashboard("Dashboard"),
    Transferencias("Transferencias"),
    Categorias("Categorías"),
}

@Composable
fun MovimientosModuleScreen(
    viewModelFactory: AppViewModelFactory,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = MovimientosTab.entries

    Column(modifier = Modifier.fillMaxSize()) {
        OsnovaTabRow(
            tabs = tabs.map { it.label },
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
        )
        AnimatedContent(
            targetState = tabs[selectedTab],
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "movimientosModule",
        ) { tab ->
            when (tab) {
                MovimientosTab.Movimientos -> {
                    val viewModel: MovimientosViewModel = viewModel(factory = viewModelFactory)
                    MovimientosScreen(viewModel = viewModel)
                }
                MovimientosTab.Dashboard -> {
                    val viewModel: MovimientosDashboardViewModel = viewModel(factory = viewModelFactory)
                    MovimientosDashboardScreen(viewModel = viewModel)
                }
                MovimientosTab.Transferencias -> {
                    val viewModel: TransferenciasViewModel = viewModel(factory = viewModelFactory)
                    TransferenciasScreen(viewModel = viewModel)
                }
                MovimientosTab.Categorias -> {
                    val viewModel: CategoriasMovimientosViewModel = viewModel(factory = viewModelFactory)
                    CategoriasMovimientosScreen(viewModel = viewModel)
                }
            }
        }
    }
}
