package com.bogarabbad.finapp.ui.cuentas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.CuentaSaldo
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ApartadoListItem(
    val saldo: CuentaSaldo,
    val cuentaId: Long,
    val cuentaNombre: String,
    val cuentaClave: String,
)

data class ApartadosUiState(
    val items: List<ApartadoListItem> = emptyList(),
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val refreshNonce: Int = 0,
) {
    val totalReservado: Double
        get() = items.filter { it.saldo.reservaSaldo }.sumOf { it.saldo.monto }
}

class ApartadosViewModel(
    private val repository: CuentasRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ApartadosUiState())
    val uiState: StateFlow<ApartadosUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val cuentas = repository.listCuentas().associateBy { it.id }
                repository.listSaldosPendientes().map { saldo ->
                    val cuenta = cuentas[saldo.cuentaId]
                    ApartadoListItem(
                        saldo = saldo,
                        cuentaId = saldo.cuentaId,
                        cuentaNombre = cuenta?.nombre ?: "Cuenta",
                        cuentaClave = cuenta?.clave.orEmpty(),
                    )
                }
            }.onSuccess { items ->
                _uiState.update {
                    it.copy(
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
                        errorMessage = error.message ?: "Error al cargar",
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
