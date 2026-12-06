package com.bogarabbad.finapp.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Preferencias de la app (fuera de SQLite).
 * Hoy: modo UI Claro / Oscuro.
 */
class AppSettings(
    context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _uiMode = MutableStateFlow(loadUiMode())
    val uiMode: StateFlow<UiMode> = _uiMode.asStateFlow()

    fun setUiMode(mode: UiMode) {
        prefs.edit().putString(KEY_UI_MODE, mode.name).apply()
        _uiMode.value = mode
    }

    private fun loadUiMode(): UiMode {
        return UiMode.fromStorage(prefs.getString(KEY_UI_MODE, UiMode.LIGHT.name))
    }

    companion object {
        private const val PREFS_NAME = "finapp_settings"
        private const val KEY_UI_MODE = "ui_mode"
    }
}
