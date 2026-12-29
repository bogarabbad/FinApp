package com.bogarabbad.finapp.ui.cuentas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.CuentaAgrupacion
import com.bogarabbad.finapp.data.local.model.CuentaAgrupacionDetalle
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AgrupacionEditorState(
    val id: Long = 0L,
    val clave: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val cuentaIds: Set<Long> = emptySet(),
)

data class AgrupacionesCuentasUiState(
    val cuentas: List<Cuenta> = emptyList(),
    val agrupaciones: List<CuentaAgrupacionDetalle> = emptyList(),
    val editing: AgrupacionEditorState? = null,
    val showEditor: Boolean = false,
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val refreshNonce: Int = 0,
) {
    val saldoDisponible: Double
        get() = cuentas.filter { it.esSaldoDisponible }.sumOf { it.saldoDisponibleNeto }

    val totalAgrupaciones: Double
        get() = agrupaciones.sumOf { it.total }
}

class AgrupacionesCuentasViewModel(
    private val repository: CuentasRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AgrupacionesCuentasUiState())
    val uiState: StateFlow<AgrupacionesCuentasUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                repository.listCuentas() to repository.listAgrupacionesDetalle()
            }.onSuccess { (cuentas, agrupaciones) ->
                _uiState.update {
                    it.copy(
                        cuentas = cuentas,
                        agrupaciones = agrupaciones,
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

    fun startCreate() {
        _uiState.update {
            it.copy(
                showEditor = true,
                editing = AgrupacionEditorState(),
                errorMessage = null,
            )
        }
    }

    fun startEdit(detalle: CuentaAgrupacionDetalle) {
        _uiState.update {
            it.copy(
                showEditor = true,
                editing = AgrupacionEditorState(
                    id = detalle.agrupacion.id,
                    clave = detalle.agrupacion.clave,
                    nombre = detalle.agrupacion.nombre,
                    descripcion = detalle.agrupacion.descripcion.orEmpty(),
                    cuentaIds = detalle.cuentas.map { cuenta -> cuenta.id }.toSet(),
                ),
                errorMessage = null,
            )
        }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(showEditor = false, editing = null) }
    }

    fun save(
        clave: String,
        nombre: String,
        descripcion: String,
        cuentaIds: Set<Long>,
    ) {
        val current = _uiState.value.editing ?: return
        viewModelScope.launch {
            runCatching {
                repository.saveAgrupacion(
                    CuentaAgrupacion(
                        id = current.id,
                        clave = clave,
                        nombre = nombre,
                        descripcion = descripcion,
                    ),
                    cuentaIds = cuentaIds,
                )
            }.onSuccess {
                dismissEditor()
                refresh()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "No se pudo guardar")
                }
            }
        }
    }

    fun delete(detalle: CuentaAgrupacionDetalle) {
        viewModelScope.launch {
            runCatching { repository.deleteAgrupacion(detalle.agrupacion.id) }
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
