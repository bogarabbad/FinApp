package com.bogarabbad.finapp.ui.cuentas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.db.SeedData
import com.bogarabbad.finapp.data.local.model.ActualizarMovimiento
import com.bogarabbad.finapp.data.local.model.CategoriaCuenta
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import com.bogarabbad.finapp.data.local.model.CuentaMetricasConcepto
import com.bogarabbad.finapp.data.local.model.CuentaMetricasDia
import com.bogarabbad.finapp.data.local.model.CuentaSaldo
import com.bogarabbad.finapp.data.local.model.CuentaSaldoEstatus
import com.bogarabbad.finapp.data.local.model.GuardarTransferencia
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.NuevoMovimiento
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import com.bogarabbad.finapp.ui.movimientos.ResumenBucketFiltro
import com.bogarabbad.finapp.ui.movimientos.ResumenCategoriaFiltro
import com.bogarabbad.finapp.ui.movimientos.ResumenCategoriaGrafica
import com.bogarabbad.finapp.ui.movimientos.ResumenDireccion
import com.bogarabbad.finapp.ui.movimientos.ResumenPeriodo
import com.bogarabbad.finapp.ui.movimientos.filtrarKardex
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CuentaDetalleUiState(
    val cuentaId: Long = 0L,
    val clave: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val categoriaId: Long? = null,
    val esPrincipal: Boolean = false,
    val permiteNegativos: Boolean = true,
    val monto: Double = 0.0,
    val categorias: List<CategoriaCuenta> = emptyList(),
    val cuentas: List<Cuenta> = emptyList(),
    val movimientoCategorias: List<MovimientoCategoria> = emptyList(),
    val saldosEstatus: List<CuentaSaldoEstatus> = emptyList(),
    val saldos: List<CuentaSaldo> = emptyList(),
    val kardex: List<CuentaKardexLinea> = emptyList(),
    val kardexFechaDesde: String = "",
    val kardexFechaHasta: String = "",
    val resumenPeriodo: ResumenPeriodo = ResumenPeriodo.DIA,
    val resumenDireccion: ResumenDireccion = ResumenDireccion.TODAS,
    /** Solo ENTRADA o SALIDA para la gráfica de categorías. */
    val resumenCategoriaDireccion: ResumenDireccion = ResumenDireccion.SALIDA,
    val resumenCategoriaGrafica: ResumenCategoriaGrafica = ResumenCategoriaGrafica.BARRAS,
    val resumenCategoria: ResumenCategoriaFiltro? = null,
    val resumenBucket: ResumenBucketFiltro? = null,
    val editingSaldo: CuentaSaldo? = null,
    val showSaldoEditor: Boolean = false,
    val editingMovimiento: Movimiento? = null,
    val ajusteSaldo: String = "",
    val ajusteDescripcion: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isAdjusting: Boolean = false,
    val isSaldoBusy: Boolean = false,
    val isSavingMovimiento: Boolean = false,
    val saved: Boolean = false,
    val dataChanged: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
) {
    val kardexFiltrado: List<CuentaKardexLinea>
        get() = kardex.filtrarKardex(
            direccion = resumenDireccion,
            categoria = resumenCategoria,
            periodo = resumenPeriodo,
            bucket = resumenBucket,
        )
    val isNew: Boolean get() = cuentaId == 0L

    val canSave: Boolean
        get() = clave.isNotBlank() &&
            nombre.isNotBlank() &&
            !isSaving &&
            !isLoading &&
            !isAdjusting &&
            !isSaldoBusy

    val canAjustarSaldo: Boolean
        get() = !isNew &&
            !isLoading &&
            !isSaving &&
            !isAdjusting &&
            !isSaldoBusy &&
            (ajusteSaldo.replace(',', '.').toDoubleOrNull() != null)

    /** Kardex sin traspasos: no deben inflar ingresos ni egresos. */
    private val kardexOperativo: List<CuentaKardexLinea>
        get() = kardex.filter { !it.esTransferencia }

    val totalIngresos: Double
        get() = kardexOperativo.sumOf { it.entrada }

    val totalEgresos: Double
        get() = kardexOperativo.sumOf { it.salida }

    /** Ingresos y egresos agrupados por día (más reciente primero). */
    val metricasPorDia: List<CuentaMetricasDia>
        get() = kardexOperativo
            .groupBy { it.fecha?.take(10).orEmpty().ifBlank { "Sin fecha" } }
            .map { (fecha, lineas) ->
                CuentaMetricasDia(
                    fecha = fecha,
                    ingresos = lineas.sumOf { it.entrada },
                    egresos = lineas.sumOf { it.salida },
                )
            }
            .sortedByDescending { it.fecha }

    /** Gasto (salidas) desglosado por concepto de movimiento. */
    val gastosPorConcepto: List<CuentaMetricasConcepto>
        get() = kardexOperativo
            .filter { it.salida > 0.0 }
            .groupBy { it.concepto.ifBlank { "Sin concepto" } }
            .map { (concepto, lineas) ->
                CuentaMetricasConcepto(
                    concepto = concepto,
                    monto = lineas.sumOf { it.salida },
                    movimientos = lineas.size,
                )
            }
            .sortedByDescending { it.monto }

    /** Ingresos (entradas) desglosados por concepto. */
    val ingresosPorConcepto: List<CuentaMetricasConcepto>
        get() = kardexOperativo
            .filter { it.entrada > 0.0 }
            .groupBy { it.concepto.ifBlank { "Sin concepto" } }
            .map { (concepto, lineas) ->
                CuentaMetricasConcepto(
                    concepto = concepto,
                    monto = lineas.sumOf { it.entrada },
                    movimientos = lineas.size,
                )
            }
            .sortedByDescending { it.monto }
}

class CuentaDetalleViewModel(
    private val cuentasRepository: CuentasRepository,
    private val movimientosRepository: MovimientosRepository,
    private val cuentaId: Long,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        CuentaDetalleUiState(
            cuentaId = cuentaId,
            kardexFechaDesde = defaultKardexDesde(),
            kardexFechaHasta = defaultKardexHasta(),
        ),
    )
    val uiState: StateFlow<CuentaDetalleUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun setKardexFechaDesde(value: String) {
        _uiState.update { it.copy(kardexFechaDesde = value) }
        reloadKardex()
    }

    fun setKardexFechaHasta(value: String) {
        _uiState.update { it.copy(kardexFechaHasta = value) }
        reloadKardex()
    }

    fun clearKardexFechas() {
        _uiState.update {
            it.copy(
                kardexFechaDesde = defaultKardexDesde(),
                kardexFechaHasta = defaultKardexHasta(),
                resumenCategoria = null,
                resumenBucket = null,
            )
        }
        reloadKardex()
    }

    fun setResumenPeriodo(value: ResumenPeriodo) {
        _uiState.update {
            it.copy(
                resumenPeriodo = value,
                resumenBucket = null,
            )
        }
    }

    fun setResumenDireccion(value: ResumenDireccion) {
        _uiState.update { it.copy(resumenDireccion = value) }
    }

    fun setResumenCategoriaDireccion(value: ResumenDireccion) {
        val segura = when (value) {
            ResumenDireccion.ENTRADA -> ResumenDireccion.ENTRADA
            ResumenDireccion.SALIDA, ResumenDireccion.TODAS -> ResumenDireccion.SALIDA
        }
        _uiState.update { state ->
            val categoria = state.resumenCategoria?.takeIf {
                (segura == ResumenDireccion.ENTRADA && it.direccion == 1) ||
                    (segura == ResumenDireccion.SALIDA && it.direccion == -1)
            }
            state.copy(
                resumenCategoriaDireccion = segura,
                resumenCategoria = categoria,
            )
        }
    }

    fun setResumenCategoriaGrafica(value: ResumenCategoriaGrafica) {
        _uiState.update { it.copy(resumenCategoriaGrafica = value) }
    }

    fun toggleResumenCategoria(nombre: String, direccion: Int) {
        _uiState.update { state ->
            val actual = state.resumenCategoria
            val siguiente = if (
                actual?.nombre == nombre && actual.direccion == direccion
            ) {
                null
            } else {
                ResumenCategoriaFiltro(nombre = nombre, direccion = direccion)
            }
            state.copy(resumenCategoria = siguiente)
        }
    }

    fun clearResumenCategoria() {
        _uiState.update { it.copy(resumenCategoria = null) }
    }

    fun toggleResumenBucket(clave: String, etiqueta: String) {
        _uiState.update { state ->
            val actual = state.resumenBucket
            val siguiente = if (actual?.clave == clave) {
                null
            } else {
                ResumenBucketFiltro(clave = clave, etiqueta = etiqueta)
            }
            state.copy(resumenBucket = siguiente)
        }
    }

    fun clearResumenBucket() {
        _uiState.update { it.copy(resumenBucket = null) }
    }

    fun startEditMovimiento(movimientoId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, successMessage = null) }
            runCatching {
                movimientosRepository.getMovimiento(movimientoId)
                    ?: error("No se encontró el movimiento")
            }.onSuccess { movimiento ->
                _uiState.update { it.copy(editingMovimiento = movimiento) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "No se pudo abrir el movimiento")
                }
            }
        }
    }

    fun dismissEditMovimiento() {
        _uiState.update { it.copy(editingMovimiento = null) }
    }

    fun saveEditMovimiento(cambio: ActualizarMovimiento) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSavingMovimiento = true, errorMessage = null, successMessage = null)
            }
            runCatching {
                movimientosRepository.actualizarMovimiento(cambio)
                val cuenta = cuentasRepository.getCuenta(_uiState.value.cuentaId)
                    ?: error("No se encontró la cuenta")
                val kardex = fetchKardex(cuenta.id)
                val cuentas = cuentasRepository.listCuentas()
                Triple(cuenta, kardex, cuentas)
            }.onSuccess { (cuenta, kardex, cuentas) ->
                _uiState.update {
                    it.copy(
                        monto = cuenta.monto,
                        ajusteSaldo = formatMontoInput(cuenta.monto),
                        kardex = kardex,
                        cuentas = cuentas,
                        editingMovimiento = null,
                        isSavingMovimiento = false,
                        dataChanged = true,
                        successMessage = "Movimiento actualizado",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSavingMovimiento = false,
                        errorMessage = error.message ?: "No se pudo actualizar el movimiento",
                    )
                }
            }
        }
    }

    fun saveTransferencia(datos: GuardarTransferencia) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSavingMovimiento = true, errorMessage = null, successMessage = null)
            }
            runCatching {
                movimientosRepository.guardarTransferencia(datos)
                val cuenta = cuentasRepository.getCuenta(_uiState.value.cuentaId)
                    ?: error("No se encontró la cuenta")
                val kardex = fetchKardex(cuenta.id)
                val cuentas = cuentasRepository.listCuentas()
                Triple(cuenta, kardex, cuentas)
            }.onSuccess { (cuenta, kardex, cuentas) ->
                _uiState.update {
                    it.copy(
                        monto = cuenta.monto,
                        ajusteSaldo = formatMontoInput(cuenta.monto),
                        kardex = kardex,
                        cuentas = cuentas,
                        editingMovimiento = null,
                        isSavingMovimiento = false,
                        dataChanged = true,
                        successMessage = if (datos.id == null) {
                            "Transferencia registrada"
                        } else {
                            "Transferencia actualizada"
                        },
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSavingMovimiento = false,
                        errorMessage = error.message ?: "No se pudo guardar la transferencia",
                    )
                }
            }
        }
    }

    fun deleteTransferencia(id: Long) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSavingMovimiento = true, errorMessage = null, successMessage = null)
            }
            runCatching {
                movimientosRepository.eliminarTransferencia(id)
                val cuenta = cuentasRepository.getCuenta(_uiState.value.cuentaId)
                    ?: error("No se encontró la cuenta")
                val kardex = fetchKardex(cuenta.id)
                val cuentas = cuentasRepository.listCuentas()
                Triple(cuenta, kardex, cuentas)
            }.onSuccess { (cuenta, kardex, cuentas) ->
                _uiState.update {
                    it.copy(
                        monto = cuenta.monto,
                        ajusteSaldo = formatMontoInput(cuenta.monto),
                        kardex = kardex,
                        cuentas = cuentas,
                        editingMovimiento = null,
                        isSavingMovimiento = false,
                        dataChanged = true,
                        successMessage = "Transferencia eliminada",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSavingMovimiento = false,
                        errorMessage = error.message ?: "No se pudo eliminar la transferencia",
                    )
                }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val categorias = cuentasRepository.listCategorias()
                val estatus = cuentasRepository.listSaldosEstatus()
                val cuentas = cuentasRepository.listCuentas()
                val movimientoCategorias = movimientosRepository.listCategorias()
                if (cuentaId > 0L) {
                    val cuenta = cuentasRepository.getCuenta(cuentaId)
                        ?: error("No se encontró la cuenta")
                    val kardex = fetchKardex(cuentaId)
                    val saldos = cuentasRepository.listSaldosByCuenta(cuentaId)
                    CuentaLoad(
                        categorias = categorias,
                        estatus = estatus,
                        cuentas = cuentas,
                        movimientoCategorias = movimientoCategorias,
                        cuenta = cuenta,
                        kardex = kardex,
                        saldos = saldos,
                    )
                } else {
                    CuentaLoad(
                        categorias = categorias,
                        estatus = estatus,
                        cuentas = cuentas,
                        movimientoCategorias = movimientoCategorias,
                        cuenta = Cuenta(
                            clave = "",
                            nombre = "",
                            descripcion = "",
                            permiteNegativos = true,
                        ),
                        kardex = emptyList(),
                        saldos = emptyList(),
                    )
                }
            }.onSuccess { data ->
                _uiState.update {
                    it.copy(
                        cuentaId = data.cuenta.id,
                        clave = data.cuenta.clave,
                        nombre = data.cuenta.nombre,
                        descripcion = data.cuenta.descripcion.orEmpty(),
                        categoriaId = data.cuenta.categoriaId,
                        esPrincipal = data.cuenta.esPrincipal,
                        permiteNegativos = if (data.cuenta.id > 0L) {
                            data.cuenta.permiteNegativos
                        } else {
                            true
                        },
                        monto = data.cuenta.monto,
                        categorias = data.categorias,
                        cuentas = data.cuentas,
                        movimientoCategorias = data.movimientoCategorias,
                        saldosEstatus = data.estatus,
                        saldos = data.saldos,
                        kardex = data.kardex,
                        ajusteSaldo = if (data.cuenta.id > 0L) {
                            formatMontoInput(data.cuenta.monto)
                        } else {
                            it.ajusteSaldo
                        },
                        isLoading = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "No se pudo cargar la cuenta",
                    )
                }
            }
        }
    }

    fun setClave(value: String) {
        _uiState.update { it.copy(clave = value) }
    }

    fun setNombre(value: String) {
        _uiState.update { it.copy(nombre = value) }
    }

    fun setDescripcion(value: String) {
        _uiState.update { it.copy(descripcion = value) }
    }

    fun setCategoriaId(value: Long?) {
        _uiState.update { it.copy(categoriaId = value) }
    }

    fun setEsPrincipal(value: Boolean) {
        _uiState.update { it.copy(esPrincipal = value) }
    }

    fun setPermiteNegativos(value: Boolean) {
        _uiState.update { it.copy(permiteNegativos = value) }
    }

    fun setAjusteSaldo(value: String) {
        val filtered = value.filter { it.isDigit() || it == '.' || it == ',' || it == '-' }
        _uiState.update { it.copy(ajusteSaldo = filtered) }
    }

    fun setAjusteDescripcion(value: String) {
        _uiState.update { it.copy(ajusteDescripcion = value) }
    }

    fun startCreateSaldo() {
        val defaultEstatus = _uiState.value.saldosEstatus
            .firstOrNull { it.id == SeedData.SALDO_ESTATUS_APARTADO_ID }
            ?: _uiState.value.saldosEstatus.firstOrNull()
        _uiState.update {
            it.copy(
                showSaldoEditor = true,
                editingSaldo = CuentaSaldo(
                    cuentaId = it.cuentaId,
                    estatusId = defaultEstatus?.id ?: 0L,
                    monto = 0.0,
                    descripcion = "",
                ),
                errorMessage = null,
            )
        }
    }

    fun startEditSaldo(item: CuentaSaldo) {
        if (item.afectado) {
            _uiState.update {
                it.copy(errorMessage = "No se puede editar un saldo ya afectado")
            }
            return
        }
        _uiState.update {
            it.copy(showSaldoEditor = true, editingSaldo = item, errorMessage = null)
        }
    }

    fun dismissSaldoEditor() {
        _uiState.update { it.copy(showSaldoEditor = false, editingSaldo = null) }
    }

    fun saveSaldo(estatusId: Long, montoTexto: String, descripcion: String) {
        val current = _uiState.value.editingSaldo ?: return
        val monto = montoTexto.replace(',', '.').toDoubleOrNull()
        if (monto == null || monto <= 0.0) {
            _uiState.update { it.copy(errorMessage = "Indica un monto mayor a cero") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaldoBusy = true, errorMessage = null) }
            runCatching {
                cuentasRepository.saveSaldo(
                    current.copy(
                        cuentaId = _uiState.value.cuentaId,
                        estatusId = estatusId,
                        monto = monto,
                        descripcion = descripcion,
                    ),
                )
                cuentasRepository.listSaldosByCuenta(_uiState.value.cuentaId)
            }.onSuccess { saldos ->
                _uiState.update {
                    it.copy(
                        saldos = saldos,
                        showSaldoEditor = false,
                        editingSaldo = null,
                        isSaldoBusy = false,
                        dataChanged = true,
                        successMessage = "Saldo en proceso guardado",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaldoBusy = false,
                        errorMessage = error.message ?: "No se pudo guardar el saldo",
                    )
                }
            }
        }
    }

    fun deleteSaldo(item: CuentaSaldo) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaldoBusy = true, errorMessage = null) }
            runCatching {
                cuentasRepository.deleteSaldo(item.id)
                cuentasRepository.listSaldosByCuenta(_uiState.value.cuentaId)
            }.onSuccess { saldos ->
                _uiState.update {
                    it.copy(
                        saldos = saldos,
                        isSaldoBusy = false,
                        dataChanged = true,
                        successMessage = "Saldo eliminado",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaldoBusy = false,
                        errorMessage = error.message ?: "No se pudo eliminar el saldo",
                    )
                }
            }
        }
    }

    fun afectarSaldo(item: CuentaSaldo) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaldoBusy = true, errorMessage = null) }
            runCatching {
                cuentasRepository.afectarSaldo(item.id)
                val cuenta = cuentasRepository.getCuenta(_uiState.value.cuentaId)
                    ?: error("No se encontró la cuenta")
                val kardex = fetchKardex(cuenta.id)
                val saldos = cuentasRepository.listSaldosByCuenta(cuenta.id)
                Triple(cuenta, kardex, saldos)
            }.onSuccess { (cuenta, kardex, saldos) ->
                _uiState.update {
                    it.copy(
                        monto = cuenta.monto,
                        ajusteSaldo = formatMontoInput(cuenta.monto),
                        kardex = kardex,
                        saldos = saldos,
                        isSaldoBusy = false,
                        dataChanged = true,
                        successMessage = "Saldo afectado al kardex",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaldoBusy = false,
                        errorMessage = error.message ?: "No se pudo afectar el saldo",
                    )
                }
            }
        }
    }

    fun ajustarSaldo() {
        val state = _uiState.value
        if (!state.canAjustarSaldo) return

        val objetivo = state.ajusteSaldo.replace(',', '.').toDoubleOrNull() ?: return
        val diferencia = objetivo - state.monto

        if (abs(diferencia) < 0.000_000_1) {
            _uiState.update {
                it.copy(errorMessage = "El saldo ya coincide con el valor indicado")
            }
            return
        }

        val montoAjuste = abs(diferencia)
        val esEntrada = diferencia > 0
        val descripcion = state.ajusteDescripcion.trim().ifBlank { "Ajuste de saldo" }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isAdjusting = true, errorMessage = null, successMessage = null)
            }
            runCatching {
                val nuevo = if (esEntrada) {
                    NuevoMovimiento(
                        cuentaOrigenId = null,
                        cuentaDestinoId = state.cuentaId,
                        categoriaId = SeedData.MOVIMIENTO_CATEGORIA_ENTRADA_ID,
                        descripcion = descripcion,
                        monto = montoAjuste,
                    )
                } else {
                    NuevoMovimiento(
                        cuentaOrigenId = state.cuentaId,
                        cuentaDestinoId = null,
                        categoriaId = SeedData.MOVIMIENTO_CATEGORIA_SALIDA_ID,
                        descripcion = descripcion,
                        monto = montoAjuste,
                    )
                }
                movimientosRepository.crearMovimiento(nuevo)
                val cuenta = cuentasRepository.getCuenta(state.cuentaId)
                    ?: error("No se encontró la cuenta")
                val kardex = fetchKardex(state.cuentaId)
                cuenta to kardex
            }.onSuccess { (cuenta, kardex) ->
                val tipo = if (esEntrada) "entrada" else "salida"
                _uiState.update {
                    it.copy(
                        monto = cuenta.monto,
                        permiteNegativos = cuenta.permiteNegativos,
                        kardex = kardex,
                        ajusteSaldo = formatMontoInput(cuenta.monto),
                        ajusteDescripcion = "",
                        isAdjusting = false,
                        dataChanged = true,
                        successMessage = "Ajuste registrado como $tipo por ${formatMontoInput(montoAjuste)}",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isAdjusting = false,
                        errorMessage = error.message ?: "No se pudo ajustar el saldo",
                    )
                }
            }
        }
    }

    fun save() {
        val state = _uiState.value
        if (!state.canSave) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                cuentasRepository.saveCuenta(
                    Cuenta(
                        id = state.cuentaId,
                        clave = state.clave,
                        nombre = state.nombre,
                        descripcion = state.descripcion,
                        categoriaId = state.categoriaId,
                        esPrincipal = state.esPrincipal,
                        permiteNegativos = state.permiteNegativos,
                        monto = state.monto,
                    ),
                )
            }.onSuccess {
                _uiState.update {
                    it.copy(isSaving = false, saved = true, dataChanged = true)
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "No se pudo guardar",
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

    private fun reloadKardex() {
        val id = _uiState.value.cuentaId
        if (id <= 0L) return
        viewModelScope.launch {
            runCatching { fetchKardex(id) }
                .onSuccess { kardex ->
                    _uiState.update { it.copy(kardex = kardex) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            errorMessage = error.message ?: "No se pudo filtrar el kardex",
                        )
                    }
                }
        }
    }

    private suspend fun fetchKardex(cuentaId: Long): List<CuentaKardexLinea> {
        val state = _uiState.value
        return movimientosRepository.listKardex(
            cuentaId = cuentaId,
            fechaDesde = state.kardexFechaDesde.ifBlank { null },
            fechaHasta = state.kardexFechaHasta.ifBlank { null },
        )
    }

    private fun formatMontoInput(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            value.toString()
        }
    }

    private data class CuentaLoad(
        val categorias: List<CategoriaCuenta>,
        val estatus: List<CuentaSaldoEstatus>,
        val cuentas: List<Cuenta>,
        val movimientoCategorias: List<MovimientoCategoria>,
        val cuenta: Cuenta,
        val kardex: List<CuentaKardexLinea>,
        val saldos: List<CuentaSaldo>,
    )

    companion object {
        fun factory(
            cuentasRepository: CuentasRepository,
            movimientosRepository: MovimientosRepository,
            cuentaId: Long,
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(CuentaDetalleViewModel::class.java)) {
                        "ViewModel desconocido: ${modelClass.name}"
                    }
                    return CuentaDetalleViewModel(
                        cuentasRepository = cuentasRepository,
                        movimientosRepository = movimientosRepository,
                        cuentaId = cuentaId,
                    ) as T
                }
            }
        }

        private fun defaultKardexDesde(): String {
            val calendar = Calendar.getInstance()
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            calendar.set(Calendar.DAY_OF_MONTH, 1)
            return format.format(calendar.time)
        }

        private fun defaultKardexHasta(): String {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return format.format(Calendar.getInstance().time)
        }
    }
}
