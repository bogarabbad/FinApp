package com.bogarabbad.finapp.ui.configuracion

import androidx.lifecycle.ViewModel
import com.bogarabbad.finapp.data.settings.AppSettings
import com.bogarabbad.finapp.data.settings.UiMode
import kotlinx.coroutines.flow.StateFlow

class ConfiguracionViewModel(
    private val appSettings: AppSettings,
) : ViewModel() {
    val uiMode: StateFlow<UiMode> = appSettings.uiMode

    fun setUiMode(mode: UiMode) {
        appSettings.setUiMode(mode)
    }
}
