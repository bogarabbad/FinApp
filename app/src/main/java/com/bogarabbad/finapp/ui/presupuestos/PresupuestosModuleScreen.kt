package com.bogarabbad.finapp.ui.presupuestos

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bogarabbad.finapp.ui.AppViewModelFactory

@Composable
fun PresupuestosModuleScreen(
    viewModelFactory: AppViewModelFactory,
) {
    val viewModel: PresupuestosViewModel = viewModel(factory = viewModelFactory)
    PresupuestosScreen(viewModel = viewModel)
}
