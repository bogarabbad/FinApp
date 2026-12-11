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
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val refreshNonce: Int = 0,
) {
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
                        errorMessage = error.message ?: "No se pudo cargar el diario",
                    )
                }
            }
        }
    }

    fun setTexto(value: String) {
        _uiState.update { it.copy(texto = value) }
    }

    fun registrar() {
        val texto = _uiState.value.texto
        if (texto.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSaving = true, errorMessage = null, successMessage = null)
            }
            runCatching {
                diarioRepository.registrar(NuevaDiarioEntrada(texto = texto))
                diarioRepository.listRecientes()
            }.onSuccess { entradas ->
                _uiState.update {
                    it.copy(
                        entradas = entradas,
                        texto = "",
                        isSaving = false,
                        successMessage = "Registrado en el diario",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "No se pudo registrar en el diario",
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
                _uiState.update {
                    it.copy(
                        entradas = entradas,
                        successMessage = "Entrada del diario eliminada",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "No se pudo eliminar la entrada")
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
