package com.bogarabbad.finapp.ui.presupuestos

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
import com.bogarabbad.finapp.ui.movimientos.PlaneadosScreen
import com.bogarabbad.finapp.ui.movimientos.PlaneadosViewModel

private enum class PresupuestosTab(val label: String) {
    Presupuestos("Presupuestos"),
    Planeados("Planeados"),
}

@Composable
fun PresupuestosModuleScreen(
    viewModelFactory: AppViewModelFactory,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = PresupuestosTab.entries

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
            label = "presupuestosModule",
        ) { tab ->
            when (tab) {
                PresupuestosTab.Presupuestos -> {
                    val viewModel: PresupuestosViewModel = viewModel(factory = viewModelFactory)
                    PresupuestosScreen(viewModel = viewModel)
                }
                PresupuestosTab.Planeados -> {
                    val viewModel: PlaneadosViewModel = viewModel(factory = viewModelFactory)
                    PlaneadosScreen(viewModel = viewModel)
                }
            }
        }
    }
}
