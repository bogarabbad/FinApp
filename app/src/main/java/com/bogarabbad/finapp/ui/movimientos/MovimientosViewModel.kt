package com.bogarabbad.finapp.ui.movimientos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.MovimientoFiltro
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MovimientosUiState(
    val items: List<Movimiento> = emptyList(),
    val categorias: List<MovimientoCategoria> = emptyList(),
    val fechaDesde: String = "",
    val fechaHasta: String = "",
    val categoriaId: Long? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val refreshNonce: Int = 0,
)

class MovimientosViewModel(
    private val repository: MovimientosRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(defaultState())
    val uiState: StateFlow<MovimientosUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun setFechaDesde(value: String) {
        _uiState.update { it.copy(fechaDesde = value) }
        refresh()
    }

    fun setFechaHasta(value: String) {
        _uiState.update { it.copy(fechaHasta = value) }
        refresh()
    }

    fun setCategoriaId(value: Long?) {
        _uiState.update { it.copy(categoriaId = value) }
        refresh()
    }

    fun clearFilters() {
        _uiState.update {
            defaultState().copy(categorias = it.categorias)
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val current = _uiState.value
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val categorias = repository.listCategorias()
                val items = repository.listMovimientos(
                    MovimientoFiltro(
                        fechaDesde = current.fechaDesde.ifBlank { null },
                        fechaHasta = current.fechaHasta.ifBlank { null },
                        categoriaId = current.categoriaId,
                    ),
                )
                categorias to items
            }.onSuccess { (categorias, items) ->
                _uiState.update {
                    it.copy(
                        categorias = categorias,
                        items = items,
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                        errorMessage = error.message ?: "Error al cargar movimientos",
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun defaultState(): MovimientosUiState {
        val calendar = Calendar.getInstance()
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val hasta = format.format(calendar.time)
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        val desde = format.format(calendar.time)
        return MovimientosUiState(fechaDesde = desde, fechaHasta = hasta)
    }
}
