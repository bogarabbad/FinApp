package com.bogarabbad.finapp.ui.presupuestos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.Presupuesto
import com.bogarabbad.finapp.data.local.model.ocurrencias
import com.bogarabbad.finapp.data.local.repository.PlaneadosRepository
import com.bogarabbad.finapp.data.local.repository.PresupuestosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PresupuestoEditorState(
    val id: Long = 0L,
    /** Vacío en altas: se asigna PR consecutivos al guardar. */
    val clave: String = "",
    val nombre: String = "",
    val descripcion: String = "",
) {
    val isNew: Boolean get() = id == 0L
}

data class PresupuestoListItem(
    val presupuesto: Presupuesto,
    val planeados: Int,
    val totalSalidas: Double,
    val totalEntradas: Double,
)

data class PresupuestosUiState(
    val items: List<PresupuestoListItem> = emptyList(),
    val editing: PresupuestoEditorState? = null,
    val showEditor: Boolean = false,
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val refreshNonce: Int = 0,
)

class PresupuestosViewModel(
    private val presupuestosRepository: PresupuestosRepository,
    private val planeadosRepository: PlaneadosRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PresupuestosUiState())
    val uiState: StateFlow<PresupuestosUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val presupuestos = presupuestosRepository.list()
                val planeados = planeadosRepository.list()
                presupuestos.map { presupuesto ->
                    val delPresupuesto = planeados.filter { it.presupuestoId == presupuesto.id }
                    val ocurrencias = delPresupuesto.ocurrencias()
                    PresupuestoListItem(
                        presupuesto = presupuesto,
                        planeados = delPresupuesto.size,
                        totalSalidas = ocurrencias
                            .filter { it.direccion == -1 }
                            .sumOf { it.monto },
                        totalEntradas = ocurrencias
                            .filter { it.direccion == 1 }
                            .sumOf { it.monto },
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

    fun startCreate() {
        _uiState.update {
            it.copy(
                showEditor = true,
                editing = PresupuestoEditorState(),
                errorMessage = null,
            )
        }
    }

    fun startEdit(item: Presupuesto) {
        _uiState.update {
            it.copy(
                showEditor = true,
                editing = PresupuestoEditorState(
                    id = item.id,
                    clave = item.clave,
                    nombre = item.nombre,
                    descripcion = item.descripcion.orEmpty(),
                ),
                errorMessage = null,
            )
        }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(showEditor = false, editing = null) }
    }

    fun save(editor: PresupuestoEditorState) {
        viewModelScope.launch {
            runCatching {
                presupuestosRepository.save(
                    Presupuesto(
                        id = editor.id,
                        clave = editor.clave.ifBlank { "PR" },
                        nombre = editor.nombre,
                        descripcion = editor.descripcion,
                    ),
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

    fun delete(item: Presupuesto) {
        viewModelScope.launch {
            runCatching { presupuestosRepository.delete(item.id) }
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
