package com.bogarabbad.finapp.ui.presupuestos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.Presupuesto
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.PresupuestosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PresupuestoDetalleUiState(
    val presupuesto: Presupuesto? = null,
    /** Suma de cuentas marcadas como «Saldo disponible». */
    val disponibleHoy: Double = 0.0,
    val cuentasDisponibles: Int = 0,
    val editing: PresupuestoEditorState? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val mutationNonce: Int = 0,
)

class PresupuestoDetalleViewModel(
    private val presupuestoId: Long,
    private val presupuestosRepository: PresupuestosRepository,
    private val cuentasRepository: CuentasRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PresupuestoDetalleUiState())
    val uiState: StateFlow<PresupuestoDetalleUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val presupuesto = presupuestosRepository.get(presupuestoId)
                    ?: error("No se encontró el presupuesto")
                val disponibles = cuentasRepository.listCuentas().filter { it.esSaldoDisponible }
                Triple(
                    presupuesto,
                    disponibles.sumOf { it.saldoDisponibleNeto },
                    disponibles.size,
                )
            }.onSuccess { (presupuesto, disponibleHoy, cuentas) ->
                _uiState.update {
                    it.copy(
                        presupuesto = presupuesto,
                        disponibleHoy = disponibleHoy,
                        cuentasDisponibles = cuentas,
                        isLoading = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Error al cargar",
                    )
                }
            }
        }
    }

    fun startEdit() {
        val presupuesto = _uiState.value.presupuesto ?: return
        _uiState.update {
            it.copy(
                editing = PresupuestoEditorState(
                    id = presupuesto.id,
                    clave = presupuesto.clave,
                    nombre = presupuesto.nombre,
                    descripcion = presupuesto.descripcion.orEmpty(),
                ),
            )
        }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(editing = null) }
    }

    fun save(editor: PresupuestoEditorState) {
        viewModelScope.launch {
            runCatching {
                presupuestosRepository.save(
                    Presupuesto(
                        id = editor.id,
                        clave = editor.clave,
                        nombre = editor.nombre,
                        descripcion = editor.descripcion,
                    ),
                )
            }.onSuccess {
                _uiState.update {
                    it.copy(editing = null, mutationNonce = it.mutationNonce + 1)
                }
                refresh()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "No se pudo guardar")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
