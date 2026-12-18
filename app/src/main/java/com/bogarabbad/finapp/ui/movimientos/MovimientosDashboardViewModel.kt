package com.bogarabbad.finapp.ui.movimientos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import com.bogarabbad.finapp.data.settings.AppSettings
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
    val categorias: List<MovimientoCategoria> = emptyList(),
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
    /** Categorías omitidas de totales y gráficas. */
    val categoriasExcluidasIds: Set<Long> = emptySet(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class MovimientosDashboardViewModel(
    private val cuentasRepository: CuentasRepository,
    private val movimientosRepository: MovimientosRepository,
    private val appSettings: AppSettings,
    cuentaIdInicial: Long? = null,
    fechaDesdeInicial: String? = null,
    fechaHastaInicial: String? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        MovimientosDashboardUiState(
            cuentaId = cuentaIdInicial?.takeIf { it > 0L },
            fechaDesde = fechaDesdeInicial?.takeIf { it.isNotBlank() } ?: defaultDesde(),
            fechaHasta = fechaHastaInicial?.takeIf { it.isNotBlank() } ?: defaultHasta(),
            categoriasExcluidasIds = appSettings.dashboardCategoriasExcluidasIds.value,
        ),
    )
    val uiState: StateFlow<MovimientosDashboardUiState> = _uiState.asStateFlow()
    private var loadGeneration = 0

    init {
        viewModelScope.launch {
            appSettings.dashboardCategoriasExcluidasIds.collect { ids ->
                _uiState.update { state ->
                    val categoria = state.categoria?.takeIf { filtro ->
                        val cat = state.categorias.firstOrNull {
                            it.nombre == filtro.nombre &&
                                ((filtro.direccion == 1 && it.direccion == 1) ||
                                    (filtro.direccion == -1 && it.direccion == -1))
                        }
                        cat == null || cat.id !in ids
                    }
                    state.copy(categoriasExcluidasIds = ids, categoria = categoria)
                }
            }
        }
    }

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
        _uiState.update { state ->
            val categoria = state.categoria?.takeIf { filtro ->
                when (value) {
                    ResumenDireccion.TODAS -> true
                    ResumenDireccion.ENTRADA -> filtro.direccion == 1
                    ResumenDireccion.SALIDA -> filtro.direccion == -1
                }
            }
            val categoriaDireccion = when (value) {
                ResumenDireccion.ENTRADA -> ResumenDireccion.ENTRADA
                ResumenDireccion.SALIDA -> ResumenDireccion.SALIDA
                ResumenDireccion.TODAS -> state.categoriaDireccion
            }
            state.copy(
                direccion = value,
                categoria = categoria,
                categoriaDireccion = categoriaDireccion,
            )
        }
    }

    fun setCategoriaDireccion(value: ResumenDireccion) {
        _uiState.update { state ->
            val categoria = state.categoria?.takeIf { filtro ->
                when (value) {
                    ResumenDireccion.TODAS -> true
                    ResumenDireccion.ENTRADA -> filtro.direccion == 1
                    ResumenDireccion.SALIDA -> filtro.direccion == -1
                }
            }
            state.copy(categoriaDireccion = value, categoria = categoria)
        }
    }

    /** Entradas y salidas juntas por valor absoluto, separadas por categoría. */
    fun setCategoriaAbsoluto(enabled: Boolean) {
        setCategoriaDireccion(
            if (enabled) ResumenDireccion.TODAS else ResumenDireccion.SALIDA,
        )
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

    /** Incluye o excluye la categoría de totales y gráficas (persistente). */
    fun setCategoriaEnGraficas(categoriaId: Long, incluida: Boolean) {
        appSettings.toggleDashboardCategoriaExcluida(
            categoriaId = categoriaId,
            excluir = !incluida,
        )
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
                    if (!appSettings.dashboardCategoriasExcluidasPersonalizado) {
                        val transferIds = loaded.categorias
                            .filter { it.esTransferencia }
                            .map { it.id }
                            .toSet()
                        appSettings.ensureDashboardCategoriasExcluidasDefault(transferIds)
                    }
                    _uiState.update {
                        it.copy(
                            cuentas = loaded.cuentas,
                            categorias = loaded.categorias,
                            cuentaId = loaded.cuentaId,
                            lineas = loaded.lineas,
                            categoriasExcluidasIds =
                                appSettings.dashboardCategoriasExcluidasIds.value,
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
        val categorias = movimientosRepository.listCategorias()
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
        return DashboardLoad(
            cuentas = cuentas,
            categorias = categorias,
            cuentaId = cuentaId,
            lineas = lineas,
        )
    }

    private data class DashboardLoad(
        val cuentas: List<Cuenta>,
        val categorias: List<MovimientoCategoria>,
        val cuentaId: Long?,
        val lineas: List<CuentaKardexLinea>,
    )

    companion object {
        fun factory(
            cuentasRepository: CuentasRepository,
            movimientosRepository: MovimientosRepository,
            appSettings: AppSettings,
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
                        appSettings = appSettings,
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
