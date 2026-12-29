package com.bogarabbad.finapp.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Preferencias de la app (fuera de SQLite).
 * Modo UI y categorías excluidas del dashboard de movimientos.
 */
class AppSettings(
    context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _uiMode = MutableStateFlow(loadUiMode())
    val uiMode: StateFlow<UiMode> = _uiMode.asStateFlow()

    private val _dashboardCategoriasExcluidasIds =
        MutableStateFlow(loadDashboardCategoriasExcluidasIds())
    /**
     * IDs de [MOVIMIENTOS_CATEGORIAS] omitidos en totales y gráficas del dashboard.
     * Si el usuario aún no personalizó, el flujo parte vacío y el ViewModel aplica
     * el default (excluir transferencias).
     */
    val dashboardCategoriasExcluidasIds: StateFlow<Set<Long>> =
        _dashboardCategoriasExcluidasIds.asStateFlow()

    val dashboardCategoriasExcluidasPersonalizado: Boolean
        get() = prefs.getBoolean(KEY_DASHBOARD_CATS_EXCLUIDAS_CUSTOM, false)

    fun snapshot(): AppSettingsSnapshot {
        return AppSettingsSnapshot(
            uiMode = _uiMode.value,
            dashboardCategoriasExcluidasPersonalizado = dashboardCategoriasExcluidasPersonalizado,
            dashboardCategoriasExcluidasIds = _dashboardCategoriasExcluidasIds.value,
        )
    }

    fun restore(snapshot: AppSettingsSnapshot) {
        prefs.edit()
            .putString(KEY_UI_MODE, snapshot.uiMode.name)
            .putBoolean(
                KEY_DASHBOARD_CATS_EXCLUIDAS_CUSTOM,
                snapshot.dashboardCategoriasExcluidasPersonalizado,
            )
            .putString(
                KEY_DASHBOARD_CATS_EXCLUIDAS,
                snapshot.dashboardCategoriasExcluidasIds.sorted().joinToString(","),
            )
            .apply()
        _uiMode.value = snapshot.uiMode
        _dashboardCategoriasExcluidasIds.value = snapshot.dashboardCategoriasExcluidasIds
    }

    fun setUiMode(mode: UiMode) {
        prefs.edit().putString(KEY_UI_MODE, mode.name).apply()
        _uiMode.value = mode
    }

    fun setDashboardCategoriasExcluidasIds(ids: Set<Long>) {
        prefs.edit()
            .putBoolean(KEY_DASHBOARD_CATS_EXCLUIDAS_CUSTOM, true)
            .putString(KEY_DASHBOARD_CATS_EXCLUIDAS, ids.sorted().joinToString(","))
            .apply()
        _dashboardCategoriasExcluidasIds.value = ids
    }

    fun toggleDashboardCategoriaExcluida(categoriaId: Long, excluir: Boolean) {
        _dashboardCategoriasExcluidasIds.update { actual ->
            val siguiente = if (excluir) actual + categoriaId else actual - categoriaId
            prefs.edit()
                .putBoolean(KEY_DASHBOARD_CATS_EXCLUIDAS_CUSTOM, true)
                .putString(KEY_DASHBOARD_CATS_EXCLUIDAS, siguiente.sorted().joinToString(","))
                .apply()
            siguiente
        }
    }

    /** Primera vez: guarda el default (p. ej. transferencias) como preferencia. */
    fun ensureDashboardCategoriasExcluidasDefault(defaultIds: Set<Long>) {
        if (dashboardCategoriasExcluidasPersonalizado) return
        prefs.edit()
            .putBoolean(KEY_DASHBOARD_CATS_EXCLUIDAS_CUSTOM, true)
            .putString(KEY_DASHBOARD_CATS_EXCLUIDAS, defaultIds.sorted().joinToString(","))
            .apply()
        _dashboardCategoriasExcluidasIds.value = defaultIds
    }

    private fun loadUiMode(): UiMode {
        return UiMode.fromStorage(prefs.getString(KEY_UI_MODE, UiMode.LIGHT.name))
    }

    private fun loadDashboardCategoriasExcluidasIds(): Set<Long> {
        if (!prefs.getBoolean(KEY_DASHBOARD_CATS_EXCLUIDAS_CUSTOM, false)) {
            return emptySet()
        }
        return prefs.getString(KEY_DASHBOARD_CATS_EXCLUIDAS, "")
            .orEmpty()
            .split(',')
            .mapNotNull { it.trim().toLongOrNull() }
            .toSet()
    }

    companion object {
        private const val PREFS_NAME = "finapp_settings"
        private const val KEY_UI_MODE = "ui_mode"
        private const val KEY_DASHBOARD_CATS_EXCLUIDAS = "dashboard_chart_categorias_excluidas"
        private const val KEY_DASHBOARD_CATS_EXCLUIDAS_CUSTOM =
            "dashboard_chart_categorias_excluidas_custom"
    }
}

data class AppSettingsSnapshot(
    val uiMode: UiMode,
    val dashboardCategoriasExcluidasPersonalizado: Boolean,
    val dashboardCategoriasExcluidasIds: Set<Long>,
)
