package com.bogarabbad.finapp.ui.cuentas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.CategoriaCuenta
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoriasUiState(
    val items: List<CategoriaCuenta> = emptyList(),
    val editing: CategoriaCuenta? = null,
    val showEditor: Boolean = false,
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
)

class CategoriasCuentasViewModel(
    private val repository: CuentasRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CategoriasUiState())
    val uiState: StateFlow<CategoriasUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.listCategorias() }
                .onSuccess { items ->
                    _uiState.update { it.copy(items = items, isLoading = false) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Error al cargar")
                    }
                }
        }
    }

    fun startCreate() {
        _uiState.update {
            it.copy(
                showEditor = true,
                editing = CategoriaCuenta(clave = "", descripcion = ""),
                errorMessage = null,
            )
        }
    }

    fun startEdit(item: CategoriaCuenta) {
        _uiState.update { it.copy(showEditor = true, editing = item, errorMessage = null) }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(showEditor = false, editing = null) }
    }

    fun save(clave: String, descripcion: String) {
        val current = _uiState.value.editing ?: return
        viewModelScope.launch {
            runCatching {
                repository.saveCategoria(
                    current.copy(clave = clave, descripcion = descripcion),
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

    fun delete(item: CategoriaCuenta) {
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

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
