package com.bogarabbad.finapp.ui.movimientos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.ActualizarMovimiento
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.GuardarTransferencia
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.MovimientoFiltro
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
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
    val cuentas: List<Cuenta> = emptyList(),
    val fechaDesde: String = "",
    val fechaHasta: String = "",
    val categoriaId: Long? = null,
    val editing: Movimiento? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val refreshNonce: Int = 0,
)

class MovimientosViewModel(
    private val repository: MovimientosRepository,
    private val cuentasRepository: CuentasRepository,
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
            defaultState().copy(categorias = it.categorias, cuentas = it.cuentas)
        }
        refresh()
    }

    fun startEdit(item: Movimiento) {
        _uiState.update {
            it.copy(editing = item, errorMessage = null, successMessage = null)
        }
    }

    fun dismissEdit() {
        _uiState.update { it.copy(editing = null) }
    }

    fun saveEdit(cambio: ActualizarMovimiento) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSaving = true, errorMessage = null, successMessage = null)
            }
            runCatching {
                repository.actualizarMovimiento(cambio)
                loadSnapshot(_uiState.value)
            }.onSuccess { snapshot ->
                _uiState.update {
                    it.copy(
                        categorias = snapshot.categorias,
                        cuentas = snapshot.cuentas,
                        items = snapshot.items,
                        editing = null,
                        isSaving = false,
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                        successMessage = "Movimiento actualizado",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "No se pudo actualizar el movimiento",
                    )
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val current = _uiState.value
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                loadSnapshot(current)
            }.onSuccess { snapshot ->
                _uiState.update {
                    it.copy(
                        categorias = snapshot.categorias,
                        cuentas = snapshot.cuentas,
                        items = snapshot.items,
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

    fun saveTransferencia(datos: GuardarTransferencia) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSaving = true, errorMessage = null, successMessage = null)
            }
            runCatching {
                repository.guardarTransferencia(datos)
                loadSnapshot(_uiState.value)
            }.onSuccess { snapshot ->
                _uiState.update {
                    it.copy(
                        categorias = snapshot.categorias,
                        cuentas = snapshot.cuentas,
                        items = snapshot.items,
                        editing = null,
                        isSaving = false,
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                        successMessage = "Transferencia actualizada",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "No se pudo actualizar la transferencia",
                    )
                }
            }
        }
    }

    fun deleteTransferencia(id: Long) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSaving = true, errorMessage = null, successMessage = null)
            }
            runCatching {
                repository.eliminarTransferencia(id)
                loadSnapshot(_uiState.value)
            }.onSuccess { snapshot ->
                _uiState.update {
                    it.copy(
                        categorias = snapshot.categorias,
                        cuentas = snapshot.cuentas,
                        items = snapshot.items,
                        editing = null,
                        isSaving = false,
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                        successMessage = "Transferencia eliminada",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "No se pudo eliminar la transferencia",
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearSuccess() {
        _uiState.update { it.copy(successMessage = null) }
    }

    private suspend fun loadSnapshot(current: MovimientosUiState): MovimientosSnapshot {
        val categorias = repository.listCategorias()
        val cuentas = cuentasRepository.listCuentas()
        val items = repository.listMovimientos(
            MovimientoFiltro(
                fechaDesde = current.fechaDesde.ifBlank { null },
                fechaHasta = current.fechaHasta.ifBlank { null },
                categoriaId = current.categoriaId,
            ),
        )
        return MovimientosSnapshot(
            categorias = categorias,
            cuentas = cuentas,
            items = items,
        )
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

private data class MovimientosSnapshot(
    val categorias: List<MovimientoCategoria>,
    val cuentas: List<Cuenta>,
    val items: List<Movimiento>,
)
