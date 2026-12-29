package com.bogarabbad.finapp.ui.cuentas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CuentasUiState(
    val items: List<Cuenta> = emptyList(),
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val refreshNonce: Int = 0,
) {
    val saldoNeto: Double get() = items.sumOf { it.monto }
    val saldoDisponible: Double
        get() = items.filter { it.esSaldoDisponible }.sumOf { it.saldoDisponibleNeto }
    val cuentasDisponibles: Int
        get() = items.count { it.esSaldoDisponible }
}

class CuentasViewModel(
    private val repository: CuentasRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CuentasUiState())
    val uiState: StateFlow<CuentasUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                repository.listCuentas()
            }.onSuccess { cuentas ->
                _uiState.update {
                    it.copy(items = cuentas, isLoading = false, refreshNonce = it.refreshNonce + 1)
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                        errorMessage = error.message ?: "Error al cargar",
                    )
                }
            }
        }
    }

    fun delete(item: Cuenta) {
        viewModelScope.launch {
            runCatching { repository.deleteCuenta(item.id) }
                .onSuccess { refresh() }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.message ?: "No se pudo eliminar")
                    }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
