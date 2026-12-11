package com.bogarabbad.finapp.ui.movimientos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.GuardarTransferencia
import com.bogarabbad.finapp.data.local.model.Movimiento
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

data class TransferenciasUiState(
    val items: List<Movimiento> = emptyList(),
    val cuentas: List<Cuenta> = emptyList(),
    val fechaDesde: String = "",
    val fechaHasta: String = "",
    val showEditor: Boolean = false,
    val editing: Movimiento? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val refreshNonce: Int = 0,
) {
    val puedeCrear: Boolean
        get() = cuentas.size >= 2 && !isSaving
}

class TransferenciasViewModel(
    private val repository: MovimientosRepository,
    private val cuentasRepository: CuentasRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(defaultState())
    val uiState: StateFlow<TransferenciasUiState> = _uiState.asStateFlow()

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

    fun clearFilters() {
        _uiState.update { defaultState().copy(cuentas = it.cuentas) }
        refresh()
    }

    fun startCreate() {
        if (_uiState.value.cuentas.size < 2) {
            _uiState.update {
                it.copy(errorMessage = "Necesitas al menos dos cuentas para transferir")
            }
            return
        }
        _uiState.update {
            it.copy(showEditor = true, editing = null, errorMessage = null, successMessage = null)
        }
    }

    fun startEdit(item: Movimiento) {
        _uiState.update {
            it.copy(showEditor = true, editing = item, errorMessage = null, successMessage = null)
        }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(showEditor = false, editing = null) }
    }

    fun save(datos: GuardarTransferencia) {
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
                        cuentas = snapshot.cuentas,
                        items = snapshot.items,
                        showEditor = false,
                        editing = null,
                        isSaving = false,
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                        successMessage = if (datos.id == null) {
                            "Transferencia registrada"
                        } else {
                            "Transferencia actualizada"
                        },
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "No se pudo guardar la transferencia",
                    )
                }
            }
        }
    }

    fun delete(id: Long) {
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
                        cuentas = snapshot.cuentas,
                        items = snapshot.items,
                        showEditor = false,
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

    fun refresh() {
        viewModelScope.launch {
            val current = _uiState.value
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { loadSnapshot(current) }
                .onSuccess { snapshot ->
                    _uiState.update {
                        it.copy(
                            cuentas = snapshot.cuentas,
                            items = snapshot.items,
                            isLoading = false,
                            refreshNonce = it.refreshNonce + 1,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            refreshNonce = it.refreshNonce + 1,
                            errorMessage = error.message ?: "Error al cargar transferencias",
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

    private suspend fun loadSnapshot(current: TransferenciasUiState): TransferenciasSnapshot {
        val cuentas = cuentasRepository.listCuentas()
        val items = repository.listMovimientos(
            MovimientoFiltro(
                fechaDesde = current.fechaDesde.ifBlank { null },
                fechaHasta = current.fechaHasta.ifBlank { null },
                soloTransferencias = true,
            ),
        )
        return TransferenciasSnapshot(cuentas = cuentas, items = items)
    }

    private fun defaultState(): TransferenciasUiState {
        val calendar = Calendar.getInstance()
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val hasta = format.format(calendar.time)
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        val desde = format.format(calendar.time)
        return TransferenciasUiState(fechaDesde = desde, fechaHasta = hasta)
    }
}

private data class TransferenciasSnapshot(
    val cuentas: List<Cuenta>,
    val items: List<Movimiento>,
)
