package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bogarabbad.finapp.ui.AppViewModelFactory

private enum class MovimientosTab(val label: String) {
    Movimientos("Movimientos"),
    Categorias("Categorías"),
}

@Composable
fun MovimientosModuleScreen(
    viewModelFactory: AppViewModelFactory,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = MovimientosTab.entries

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, tab ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(tab.label) },
                )
            }
        }

        when (tabs[selectedTab]) {
            MovimientosTab.Movimientos -> {
                val viewModel: MovimientosViewModel = viewModel(factory = viewModelFactory)
                MovimientosScreen(viewModel = viewModel)
            }
            MovimientosTab.Categorias -> {
                val viewModel: CategoriasMovimientosViewModel = viewModel(factory = viewModelFactory)
                CategoriasMovimientosScreen(viewModel = viewModel)
            }
        }
    }
}
