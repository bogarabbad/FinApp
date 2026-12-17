package com.bogarabbad.finapp.ui.cuentas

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
import com.bogarabbad.finapp.ui.components.OsnovaEmptyState
import com.bogarabbad.finapp.ui.components.OsnovaTabRow

private enum class CuentasTab(val label: String) {
    Cuentas("Cuentas"),
    Agrupaciones("Agrupaciones"),
    Categorias("Tipos"),
    Apartados("Apartados"),
}

@Composable
fun CuentasModuleScreen(
    viewModelFactory: AppViewModelFactory,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = CuentasTab.entries

    Column(modifier = Modifier.fillMaxSize()) {
        OsnovaTabRow(
            tabs = tabs.map { it.label },
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            tabEnabled = { index -> tabs[index] != CuentasTab.Apartados },
        )
        AnimatedContent(
            targetState = tabs[selectedTab],
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "cuentasModule",
        ) { tab ->
            when (tab) {
                CuentasTab.Cuentas -> {
                    val viewModel: CuentasViewModel = viewModel(factory = viewModelFactory)
                    CuentasScreen(viewModel = viewModel)
                }
                CuentasTab.Agrupaciones -> {
                    val viewModel: AgrupacionesCuentasViewModel = viewModel(factory = viewModelFactory)
                    AgrupacionesCuentasScreen(viewModel = viewModel)
                }
                CuentasTab.Categorias -> {
                    val viewModel: CategoriasCuentasViewModel = viewModel(factory = viewModelFactory)
                    CategoriasCuentasScreen(viewModel = viewModel)
                }
                CuentasTab.Apartados -> {
                    OsnovaEmptyState(
                        title = "Apartados",
                        message = "Los saldos en proceso viven en el detalle de cada cuenta.",
                    )
                }
            }
        }
    }
}
