package com.bogarabbad.finapp.ui.movimientos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MovimientosDashboardUiState(
    val cuentas: List<Cuenta> = emptyList(),
    /** Nulo: todas las cuentas. */
    val cuentaId: Long? = null,
    val lineas: List<CuentaKardexLinea> = emptyList(),
    val fechaDesde: String = "",
    val fechaHasta: String = "",
    val periodo: ResumenPeriodo = ResumenPeriodo.DIA,
    val direccion: ResumenDireccion = ResumenDireccion.TODAS,
    val categoriaDireccion: ResumenDireccion = ResumenDireccion.SALIDA,
    val categoriaGrafica: ResumenCategoriaGrafica = ResumenCategoriaGrafica.BARRAS,
    val categoria: ResumenCategoriaFiltro? = null,
    val bucket: ResumenBucketFiltro? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class MovimientosDashboardViewModel(
    private val cuentasRepository: CuentasRepository,
    private val movimientosRepository: MovimientosRepository,
    cuentaIdInicial: Long? = null,
    fechaDesdeInicial: String? = null,
    fechaHastaInicial: String? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        MovimientosDashboardUiState(
            cuentaId = cuentaIdInicial?.takeIf { it > 0L },
            fechaDesde = fechaDesdeInicial?.takeIf { it.isNotBlank() } ?: defaultDesde(),
            fechaHasta = fechaHastaInicial?.takeIf { it.isNotBlank() } ?: defaultHasta(),
        ),
    )
    val uiState: StateFlow<MovimientosDashboardUiState> = _uiState.asStateFlow()
    private var loadGeneration = 0

    fun refresh() {
        reload()
    }

    /** [cuentaId] nulo muestra todas las cuentas. */
    fun setCuenta(cuentaId: Long?) {
        _uiState.update {
            it.copy(
                cuentaId = cuentaId?.takeIf { id -> id > 0L },
                categoria = null,
                bucket = null,
            )
        }
        reload()
    }

    fun setFechaDesde(value: String) {
        _uiState.update { it.copy(fechaDesde = value) }
        reload()
    }

    fun setFechaHasta(value: String) {
        _uiState.update { it.copy(fechaHasta = value) }
        reload()
    }

    fun clearFechas() {
        _uiState.update {
            it.copy(
                fechaDesde = defaultDesde(),
                fechaHasta = defaultHasta(),
                categoria = null,
                bucket = null,
            )
        }
        reload()
    }

    fun setPeriodo(value: ResumenPeriodo) {
        _uiState.update { it.copy(periodo = value, bucket = null) }
    }

    fun setDireccion(value: ResumenDireccion) {
        _uiState.update { it.copy(direccion = value) }
    }

    fun setCategoriaDireccion(value: ResumenDireccion) {
        val segura = when (value) {
            ResumenDireccion.ENTRADA -> ResumenDireccion.ENTRADA
            ResumenDireccion.SALIDA, ResumenDireccion.TODAS -> ResumenDireccion.SALIDA
        }
        _uiState.update { state ->
            val categoria = state.categoria?.takeIf {
                (segura == ResumenDireccion.ENTRADA && it.direccion == 1) ||
                    (segura == ResumenDireccion.SALIDA && it.direccion == -1)
            }
            state.copy(categoriaDireccion = segura, categoria = categoria)
        }
    }

    fun setCategoriaGrafica(value: ResumenCategoriaGrafica) {
        _uiState.update { it.copy(categoriaGrafica = value) }
    }

    fun toggleCategoria(nombre: String, direccion: Int) {
        _uiState.update { state ->
            val actual = state.categoria
            val siguiente = if (actual?.nombre == nombre && actual.direccion == direccion) {
                null
            } else {
                ResumenCategoriaFiltro(nombre = nombre, direccion = direccion)
            }
            state.copy(categoria = siguiente)
        }
    }

    fun clearCategoria() {
        _uiState.update { it.copy(categoria = null) }
    }

    fun toggleBucket(clave: String, etiqueta: String) {
        _uiState.update { state ->
            val actual = state.bucket
            val siguiente = if (actual?.clave == clave) {
                null
            } else {
                ResumenBucketFiltro(clave = clave, etiqueta = etiqueta)
            }
            state.copy(bucket = siguiente)
        }
    }

    fun clearBucket() {
        _uiState.update { it.copy(bucket = null) }
    }

    private fun reload() {
        val generation = ++loadGeneration
        viewModelScope.launch {
            val firstLoad = _uiState.value.cuentas.isEmpty() && _uiState.value.lineas.isEmpty()
            if (firstLoad) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            } else {
                _uiState.update { it.copy(errorMessage = null) }
            }
            val snapshot = _uiState.value
            runCatching { load(snapshot) }
                .onSuccess { loaded ->
                    if (generation != loadGeneration) return@launch
                    _uiState.update {
                        it.copy(
                            cuentas = loaded.cuentas,
                            cuentaId = loaded.cuentaId,
                            lineas = loaded.lineas,
                            isLoading = false,
                        )
                    }
                }
                .onFailure { error ->
                    if (generation != loadGeneration) return@launch
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "No se pudo cargar el dashboard",
                        )
                    }
                }
        }
    }

    private suspend fun load(snapshot: MovimientosDashboardUiState): DashboardLoad {
        val cuentas = cuentasRepository.listCuentas()
        val cuentaId = snapshot.cuentaId?.takeIf { id -> cuentas.any { it.id == id } }
        val desde = snapshot.fechaDesde.ifBlank { null }
        val hasta = snapshot.fechaHasta.ifBlank { null }
        val lineas = if (cuentaId == null) {
            movimientosRepository.listKardexCuentas(
                cuentaIds = cuentas.map { it.id },
                fechaDesde = desde,
                fechaHasta = hasta,
            )
        } else {
            movimientosRepository.listKardex(
                cuentaId = cuentaId,
                fechaDesde = desde,
                fechaHasta = hasta,
            )
        }
        return DashboardLoad(cuentas = cuentas, cuentaId = cuentaId, lineas = lineas)
    }

    private data class DashboardLoad(
        val cuentas: List<Cuenta>,
        val cuentaId: Long?,
        val lineas: List<CuentaKardexLinea>,
    )

    companion object {
        fun factory(
            cuentasRepository: CuentasRepository,
            movimientosRepository: MovimientosRepository,
            cuentaId: Long? = null,
            fechaDesde: String? = null,
            fechaHasta: String? = null,
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(MovimientosDashboardViewModel::class.java)) {
                        "ViewModel desconocido: ${modelClass.name}"
                    }
                    return MovimientosDashboardViewModel(
                        cuentasRepository = cuentasRepository,
                        movimientosRepository = movimientosRepository,
                        cuentaIdInicial = cuentaId,
                        fechaDesdeInicial = fechaDesde,
                        fechaHastaInicial = fechaHasta,
                    ) as T
                }
            }
        }

        private fun defaultDesde(): String {
            val calendar = Calendar.getInstance()
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            calendar.set(Calendar.DAY_OF_MONTH, 1)
            return format.format(calendar.time)
        }

        private fun defaultHasta(): String {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return format.format(Calendar.getInstance().time)
        }
    }
}
