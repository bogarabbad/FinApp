package com.bogarabbad.finapp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.db.SeedData
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.NuevoMovimiento
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val cuentas: List<Cuenta> = emptyList(),
    val categorias: List<MovimientoCategoria> = emptyList(),
    val cuentaId: Long? = null,
    val categoriaId: Long? = null,
    val descripcion: String = "",
    val monto: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
) {
    val cuentaSeleccionada: Cuenta?
        get() = cuentas.firstOrNull { it.id == cuentaId }

    val categoriaSeleccionada: MovimientoCategoria?
        get() = categorias.firstOrNull { it.id == categoriaId }

    /** 1 = entrada, -1 = salida. Por defecto salida (seed). */
    val direccion: Int
        get() = categoriaSeleccionada?.direccion ?: -1

    fun categoriasPorDireccion(direccion: Int): List<MovimientoCategoria> =
        categorias.filter { it.direccion == direccion }

    val canSubmit: Boolean
        get() = cuentaId != null &&
            categoriaId != null &&
            (monto.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0 &&
            !isSaving
}

class HomeViewModel(
    private val cuentasRepository: CuentasRepository,
    private val movimientosRepository: MovimientosRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val hadData = _uiState.value.cuentas.isNotEmpty()
            _uiState.update {
                it.copy(
                    isLoading = !hadData,
                    errorMessage = null,
                )
            }
            runCatching {
                cuentasRepository.listCuentas() to movimientosRepository.listCategorias()
            }.onSuccess { (cuentas, categorias) ->
                val current = _uiState.value
                val cuentaId = when {
                    current.cuentaId != null && cuentas.any { it.id == current.cuentaId } ->
                        current.cuentaId
                    else ->
                        cuentas.firstOrNull { it.esPrincipal }?.id
                            ?: cuentas.firstOrNull()?.id
                }
                val direccionActual = current.categoriaId
                    ?.let { id -> categorias.firstOrNull { it.id == id }?.direccion }
                    ?: current.direccion
                val categoriaId = resolveCategoriaId(
                    categorias = categorias,
                    preferredId = current.categoriaId,
                    direccion = direccionActual,
                )
                _uiState.update {
                    it.copy(
                        cuentas = cuentas,
                        categorias = categorias,
                        cuentaId = cuentaId,
                        categoriaId = categoriaId,
                        isLoading = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "No se pudo cargar el inicio",
                    )
                }
            }
        }
    }

    fun setCuentaId(id: Long) {
        _uiState.update { it.copy(cuentaId = id) }
    }

    fun setDireccion(direccion: Int) {
        val state = _uiState.value
        if (state.direccion == direccion && state.categoriaId != null) return
        _uiState.update {
            it.copy(
                categoriaId = resolveCategoriaId(
                    categorias = it.categorias,
                    preferredId = null,
                    direccion = direccion,
                ),
            )
        }
    }

    fun setCategoriaId(id: Long) {
        _uiState.update { it.copy(categoriaId = id) }
    }

    private fun resolveCategoriaId(
        categorias: List<MovimientoCategoria>,
        preferredId: Long?,
        direccion: Int,
    ): Long? {
        val delSentido = categorias.filter { it.direccion == direccion }
        if (preferredId != null && delSentido.any { it.id == preferredId }) {
            return preferredId
        }
        val seedId = when (direccion) {
            1 -> SeedData.MOVIMIENTO_CATEGORIA_ENTRADA_ID
            else -> SeedData.MOVIMIENTO_CATEGORIA_SALIDA_ID
        }
        return delSentido.firstOrNull { it.id == seedId }?.id
            ?: delSentido.firstOrNull()?.id
    }

    fun setDescripcion(value: String) {
        _uiState.update { it.copy(descripcion = value) }
    }

    fun setMonto(value: String) {
        val filtered = value.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update { it.copy(monto = filtered) }
    }

    fun crearMovimiento() {
        val state = _uiState.value
        val cuentaId = state.cuentaId ?: return
        val categoria = state.categoriaSeleccionada ?: return
        val monto = state.monto.replace(',', '.').toDoubleOrNull() ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            runCatching {
                val nuevo = when (categoria.direccion) {
                    1 -> NuevoMovimiento(
                        cuentaOrigenId = null,
                        cuentaDestinoId = cuentaId,
                        categoriaId = categoria.id,
                        descripcion = state.descripcion,
                        monto = monto,
                    )
                    else -> NuevoMovimiento(
                        cuentaOrigenId = cuentaId,
                        cuentaDestinoId = null,
                        categoriaId = categoria.id,
                        descripcion = state.descripcion,
                        monto = monto,
                    )
                }
                movimientosRepository.crearMovimiento(nuevo)
                cuentasRepository.listCuentas()
            }.onSuccess { cuentas ->
                _uiState.update {
                    it.copy(
                        cuentas = cuentas,
                        descripcion = "",
                        monto = "",
                        isSaving = false,
                        successMessage = "Movimiento registrado",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "No se pudo crear el movimiento",
                    )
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
