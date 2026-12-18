package com.bogarabbad.finapp.ui.diario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.DiarioEntrada
import com.bogarabbad.finapp.data.local.model.NuevaDiarioEntrada
import com.bogarabbad.finapp.data.local.repository.DiarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiarioUiState(
    val entradas: List<DiarioEntrada> = emptyList(),
    val texto: String = "",
    /** Si > 0, el formulario edita esa nota; si no, crea una nueva. */
    val editingId: Long = 0L,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val refreshNonce: Int = 0,
) {
    val isEditing: Boolean
        get() = editingId > 0L

    val canSubmit: Boolean
        get() = texto.isNotBlank() && !isSaving
}

class DiarioViewModel(
    private val diarioRepository: DiarioRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DiarioUiState())
    val uiState: StateFlow<DiarioUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val hadData = _uiState.value.entradas.isNotEmpty()
            _uiState.update {
                it.copy(isLoading = !hadData, errorMessage = null)
            }
            runCatching {
                diarioRepository.listRecientes()
            }.onSuccess { entradas ->
                _uiState.update {
                    it.copy(
                        entradas = entradas,
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                        errorMessage = error.message ?: "No se pudieron cargar las notas",
                    )
                }
            }
        }
    }

    fun setTexto(value: String) {
        _uiState.update { it.copy(texto = value) }
    }

    fun startEdit(entrada: DiarioEntrada) {
        _uiState.update {
            it.copy(
                editingId = entrada.id,
                texto = entrada.texto,
                errorMessage = null,
                successMessage = null,
            )
        }
    }

    fun cancelEdit() {
        _uiState.update {
            it.copy(editingId = 0L, texto = "")
        }
    }

    fun registrar() {
        val state = _uiState.value
        val texto = state.texto
        if (texto.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSaving = true, errorMessage = null, successMessage = null)
            }
            runCatching {
                if (state.isEditing) {
                    diarioRepository.actualizar(state.editingId, texto)
                } else {
                    diarioRepository.registrar(NuevaDiarioEntrada(texto = texto))
                }
                diarioRepository.listRecientes()
            }.onSuccess { entradas ->
                _uiState.update {
                    it.copy(
                        entradas = entradas,
                        texto = "",
                        editingId = 0L,
                        isSaving = false,
                        successMessage = if (state.isEditing) {
                            "Nota actualizada"
                        } else {
                            "Nota guardada"
                        },
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "No se pudo guardar la nota",
                    )
                }
            }
        }
    }

    fun delete(entrada: DiarioEntrada) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            runCatching {
                diarioRepository.delete(entrada.id)
                diarioRepository.listRecientes()
            }.onSuccess { entradas ->
                _uiState.update { current ->
                    current.copy(
                        entradas = entradas,
                        successMessage = "Nota eliminada",
                        editingId = if (current.editingId == entrada.id) 0L else current.editingId,
                        texto = if (current.editingId == entrada.id) "" else current.texto,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "No se pudo eliminar la nota")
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
}
