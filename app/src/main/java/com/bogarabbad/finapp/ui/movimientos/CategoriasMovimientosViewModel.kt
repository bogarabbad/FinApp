package com.bogarabbad.finapp.ui.movimientos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoriasMovimientosUiState(
    val items: List<MovimientoCategoria> = emptyList(),
    /** Filtro de listado: TODAS / ENTRADA / SALIDA (transferencias solo en TODAS). */
    val filtroDireccion: ResumenDireccion = ResumenDireccion.TODAS,
    val editing: MovimientoCategoria? = null,
    val showEditor: Boolean = false,
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val refreshNonce: Int = 0,
) {
    val itemsVisibles: List<MovimientoCategoria>
        get() = when (filtroDireccion) {
            ResumenDireccion.TODAS -> items
            ResumenDireccion.ENTRADA -> items.filter { !it.esTransferencia && it.direccion == 1 }
            ResumenDireccion.SALIDA -> items.filter { !it.esTransferencia && it.direccion == -1 }
        }
}

class CategoriasMovimientosViewModel(
    private val repository: MovimientosRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CategoriasMovimientosUiState())
    val uiState: StateFlow<CategoriasMovimientosUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.listCategorias() }
                .onSuccess { items ->
                    _uiState.update {
                        it.copy(items = items, isLoading = false, refreshNonce = it.refreshNonce + 1)
                    }
                }
                .onFailure { error ->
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
                editing = MovimientoCategoria(
                    clave = "",
                    nombre = "",
                    descripcion = "",
                    direccion = -1,
                    color = CATEGORIA_COLOR_DEFAULT,
                ),
                errorMessage = null,
            )
        }
    }

    fun startEdit(item: MovimientoCategoria) {
        _uiState.update { it.copy(showEditor = true, editing = item, errorMessage = null) }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(showEditor = false, editing = null) }
    }

    fun save(
        clave: String,
        nombre: String,
        descripcion: String,
        direccion: Int,
        color: String,
    ) {
        val current = _uiState.value.editing ?: return
        viewModelScope.launch {
            runCatching {
                repository.saveCategoria(
                    current.copy(
                        clave = clave,
                        nombre = nombre,
                        descripcion = descripcion,
                        direccion = direccion,
                        color = normalizeCategoriaColor(color),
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

    fun delete(item: MovimientoCategoria) {
        viewModelScope.launch {
            runCatching { repository.deleteCategoria(item.id) }
                .onSuccess { refresh() }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.message ?: "No se pudo eliminar")
                    }
                }
        }
    }

    fun setFiltroDireccion(value: ResumenDireccion) {
        _uiState.update { it.copy(filtroDireccion = value) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
