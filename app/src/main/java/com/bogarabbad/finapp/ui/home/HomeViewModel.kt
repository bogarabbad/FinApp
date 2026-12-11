package com.bogarabbad.finapp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.db.SeedData
import com.bogarabbad.finapp.data.local.model.BitacoraEntrada
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.NuevoMovimiento
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import java.util.Locale
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val cuentas: List<Cuenta> = emptyList(),
    val categorias: List<MovimientoCategoria> = emptyList(),
    val pendientes: List<BitacoraEntrada> = emptyList(),
    val cuentaId: Long? = null,
    val categoriaId: Long? = null,
    val descripcion: String = "",
    val monto: String = "",
    /** Previa cargada en el formulario; al guardar se marca afectada. */
    val bitacoraIdEnCurso: Long? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val refreshNonce: Int = 0,
) {
    val cuentaSeleccionada: Cuenta?
        get() = cuentas.firstOrNull { it.id == cuentaId }

    val categoriaSeleccionada: MovimientoCategoria?
        get() = categorias.firstOrNull { it.id == categoriaId }

    /** 1 = entrada, -1 = salida. Por defecto salida (seed). */
    val direccion: Int
        get() = categoriaSeleccionada?.direccion ?: -1

    fun categoriasPorDireccion(direccion: Int): List<MovimientoCategoria> =
        categorias.filter { it.direccion == direccion && !it.esTransferencia }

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
                coroutineScope {
                    val cuentasDeferred = async { cuentasRepository.listCuentas() }
                    val categoriasDeferred = async { movimientosRepository.listCategorias() }
                    val pendientesDeferred = async { movimientosRepository.listBitacoraPendientes() }
                    HomeLoaded(
                        cuentas = cuentasDeferred.await(),
                        categorias = categoriasDeferred.await(),
                        pendientes = pendientesDeferred.await(),
                    )
                }
            }.onSuccess { loaded ->
                val cuentas = loaded.cuentas
                val categorias = loaded.categorias
                val pendientes = loaded.pendientes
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
                val bitacoraIdEnCurso = current.bitacoraIdEnCurso
                    ?.takeIf { id -> pendientes.any { it.id == id } }
                _uiState.update {
                    it.copy(
                        cuentas = cuentas,
                        categorias = categorias,
                        pendientes = pendientes,
                        cuentaId = cuentaId,
                        categoriaId = categoriaId,
                        bitacoraIdEnCurso = bitacoraIdEnCurso,
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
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

    fun setDescripcion(value: String) {
        _uiState.update { it.copy(descripcion = value) }
    }

    fun setMonto(value: String) {
        val filtered = value.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update { it.copy(monto = filtered) }
    }

    /** Carga monto y descripción de la previa en el formulario de registro. */
    fun cargarBitacoraEnFormulario(entrada: BitacoraEntrada) {
        val direccion = entrada.direccion.takeIf { it == 1 || it == -1 } ?: -1
        _uiState.update { state ->
            state.copy(
                bitacoraIdEnCurso = entrada.id,
                monto = formatMontoField(entrada.monto),
                descripcion = entrada.descripcion.orEmpty(),
                categoriaId = resolveCategoriaId(
                    categorias = state.categorias,
                    preferredId = null,
                    direccion = direccion,
                ),
                errorMessage = null,
                successMessage = null,
            )
        }
    }

    fun clearBitacoraEnCurso() {
        _uiState.update {
            it.copy(
                bitacoraIdEnCurso = null,
                monto = "",
                descripcion = "",
            )
        }
    }

    fun crearMovimiento() {
        val state = _uiState.value
        val cuentaId = state.cuentaId ?: return
        val categoria = state.categoriaSeleccionada ?: return
        val monto = state.monto.replace(',', '.').toDoubleOrNull() ?: return
        val bitacoraId = state.bitacoraIdEnCurso

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            runCatching {
                if (bitacoraId != null) {
                    movimientosRepository.afectarBitacora(
                        bitacoraId = bitacoraId,
                        cuentaId = cuentaId,
                        categoriaId = categoria.id,
                        descripcion = state.descripcion,
                        monto = monto,
                    )
                } else {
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
                }
                Pair(
                    cuentasRepository.listCuentas(),
                    movimientosRepository.listBitacoraPendientes(),
                )
            }.onSuccess { (cuentas, pendientes) ->
                _uiState.update {
                    it.copy(
                        cuentas = cuentas,
                        pendientes = pendientes,
                        descripcion = "",
                        monto = "",
                        bitacoraIdEnCurso = null,
                        isSaving = false,
                        successMessage = if (bitacoraId != null) {
                            "Bitácora afectada al kardex"
                        } else {
                            "Movimiento registrado"
                        },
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

    fun deletePendiente(entrada: BitacoraEntrada) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            runCatching {
                movimientosRepository.deleteBitacoraPendiente(entrada.id)
                movimientosRepository.listBitacoraPendientes()
            }.onSuccess { pendientes ->
                _uiState.update { state ->
                    val clearingForm = state.bitacoraIdEnCurso == entrada.id
                    state.copy(
                        pendientes = pendientes,
                        bitacoraIdEnCurso = if (clearingForm) null else state.bitacoraIdEnCurso,
                        monto = if (clearingForm) "" else state.monto,
                        descripcion = if (clearingForm) "" else state.descripcion,
                        successMessage = "Previa eliminada",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "No se pudo eliminar la previa")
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

    private fun resolveCategoriaId(
        categorias: List<MovimientoCategoria>,
        preferredId: Long?,
        direccion: Int,
    ): Long? {
        val delSentido = categorias.filter { it.direccion == direccion && !it.esTransferencia }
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

    private fun formatMontoField(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }
}

private data class HomeLoaded(
    val cuentas: List<Cuenta>,
    val categorias: List<MovimientoCategoria>,
    val pendientes: List<BitacoraEntrada>,
)
