package com.bogarabbad.finapp.ui.cuentas

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bogarabbad.finapp.ui.AppViewModelFactory

private enum class CuentasTab(val label: String) {
    Cuentas("Cuentas"),
    Categorias("Categorías"),
    Apartados("Apartados"),
}

@Composable
fun CuentasModuleScreen(
    viewModelFactory: AppViewModelFactory,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = CuentasTab.entries

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, tab ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(tab.label) },
                    enabled = tab != CuentasTab.Apartados,
                )
            }
        }

        when (tabs[selectedTab]) {
            CuentasTab.Cuentas -> {
                val viewModel: CuentasViewModel = viewModel(factory = viewModelFactory)
                CuentasScreen(viewModel = viewModel)
            }
            CuentasTab.Categorias -> {
                val viewModel: CategoriasCuentasViewModel = viewModel(factory = viewModelFactory)
                CategoriasCuentasScreen(viewModel = viewModel)
            }
            CuentasTab.Apartados -> {
                Text(
                    text = "Apartados (saldos en proceso) — próximamente",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }
    }
}
