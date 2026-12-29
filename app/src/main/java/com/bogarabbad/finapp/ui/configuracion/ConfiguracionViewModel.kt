package com.bogarabbad.finapp.ui.configuracion

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.backup.BackupException
import com.bogarabbad.finapp.data.backup.BackupPreview
import com.bogarabbad.finapp.data.backup.BackupRepository
import com.bogarabbad.finapp.data.settings.AppSettings
import com.bogarabbad.finapp.data.settings.UiMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConfiguracionUiState(
    val busy: Boolean = false,
    val pendingImportUri: Uri? = null,
    val pendingPreview: BackupPreview? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val importCompleted: Boolean = false,
)

class ConfiguracionViewModel(
    private val appSettings: AppSettings,
    private val backupRepository: BackupRepository,
) : ViewModel() {
    val uiMode: StateFlow<UiMode> = appSettings.uiMode

    private val _uiState = MutableStateFlow(ConfiguracionUiState())
    val uiState: StateFlow<ConfiguracionUiState> = _uiState.asStateFlow()

    fun setUiMode(mode: UiMode) {
        appSettings.setUiMode(mode)
    }

    fun suggestedExportName(): String = backupRepository.suggestedExportName()

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, errorMessage = null, successMessage = null) }
            runCatching { backupRepository.exportTo(uri) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            busy = false,
                            successMessage = "Respaldo guardado. Puedes recargarlo aquí o abrir los CSV en la computadora.",
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(busy = false, errorMessage = userMessage(error))
                    }
                }
        }
    }

    fun prepareImport(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, errorMessage = null, successMessage = null) }
            runCatching { backupRepository.preview(uri) }
                .onSuccess { preview ->
                    _uiState.update {
                        it.copy(
                            busy = false,
                            pendingImportUri = uri,
                            pendingPreview = preview,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(busy = false, errorMessage = userMessage(error))
                    }
                }
        }
    }

    fun confirmImport() {
        val uri = _uiState.value.pendingImportUri ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    pendingImportUri = null,
                    pendingPreview = null,
                    errorMessage = null,
                    successMessage = null,
                )
            }
            runCatching { backupRepository.importFrom(uri) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            busy = false,
                            importCompleted = true,
                            successMessage = "Respaldo cargado.",
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(busy = false, errorMessage = userMessage(error))
                    }
                }
        }
    }

    fun cancelImport() {
        _uiState.update { it.copy(pendingImportUri = null, pendingPreview = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    private fun userMessage(error: Throwable): String {
        return (error as? BackupException)?.message
            ?: error.message
            ?: "No se pudo completar la operación."
    }
}
