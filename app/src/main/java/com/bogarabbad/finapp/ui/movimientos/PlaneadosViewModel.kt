package com.bogarabbad.finapp.ui.movimientos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.MovimientoPlaneado
import com.bogarabbad.finapp.data.local.model.PeriodoPlaneado
import com.bogarabbad.finapp.data.local.model.Presupuesto
import com.bogarabbad.finapp.data.local.repository.PlaneadosRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlaneadoEditorState(
    val id: Long = 0L,
    val presupuestoId: Long? = null,
    val categoriaId: Long? = null,
    /** 1 = entrada, -1 = salida. */
    val direccion: Int = -1,
    val fechaEstimada: String = "",
    val monto: String = "",
    val esRecurrente: Boolean = false,
    /** true = cada N días (campo [diasPeriodo]); false = [periodo] fijo. */
    val frecuenciaManual: Boolean = false,
    val periodo: PeriodoPlaneado = PeriodoPlaneado.MES,
    val diasPeriodo: String = "7",
    val cantidadPagos: String = "1",
    val descripcion: String = "",
)

data class PlaneadosUiState(
    val items: List<MovimientoPlaneado> = emptyList(),
    val categorias: List<MovimientoCategoria> = emptyList(),
    val presupuestos: List<Presupuesto> = emptyList(),
    val editing: PlaneadoEditorState? = null,
    val showEditor: Boolean = false,
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val refreshNonce: Int = 0,
    /** Se incrementa al guardar o eliminar, para avisar a quien abrió la pantalla. */
    val mutationNonce: Int = 0,
)

class PlaneadosViewModel(
    private val repository: PlaneadosRepository,
    /** Si no es nulo, solo lista y crea planeados de ese presupuesto. */
    private val presupuestoId: Long? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlaneadosUiState())
    val uiState: StateFlow<PlaneadosUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                Triple(
                    presupuestoId?.let { repository.listByPresupuesto(it) } ?: repository.list(),
                    repository.listCategorias(),
                    repository.listPresupuestos(),
                )
            }.onSuccess { (items, categorias, presupuestos) ->
                _uiState.update {
                    it.copy(
                        items = items,
                        categorias = categorias,
                        presupuestos = presupuestos,
                        isLoading = false,
                        refreshNonce = it.refreshNonce + 1,
                    )
                }
            }.onFailure { error ->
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

    fun startCreate(fechaEstimada: String? = null) {
        val presupuestoInicial = presupuestoId
            ?: _uiState.value.presupuestos.firstOrNull()?.id
        _uiState.update {
            it.copy(
                showEditor = true,
                editing = PlaneadoEditorState(
                    fechaEstimada = fechaEstimada?.takeIf { f -> f.isNotBlank() } ?: hoy(),
                    presupuestoId = presupuestoInicial,
                ),
                errorMessage = null,
            )
        }
    }

    fun startEdit(item: MovimientoPlaneado) {
        _uiState.update {
            it.copy(
                showEditor = true,
                editing = PlaneadoEditorState(
                    id = item.id,
                    presupuestoId = item.presupuestoId,
                    categoriaId = item.categoriaId,
                    direccion = item.direccion,
                    fechaEstimada = item.fechaEstimada,
                    monto = formatMonto(item.monto),
                    esRecurrente = item.esRecurrente,
                    frecuenciaManual = item.esRecurrente &&
                        item.diasPeriodo != null &&
                        item.diasPeriodo >= 1,
                    periodo = item.periodo
                        ?.takeIf { it in PeriodoPlaneado.seleccionables }
                        ?: PeriodoPlaneado.MES,
                    diasPeriodo = (item.diasPeriodo ?: 7).toString(),
                    cantidadPagos = (item.cantidadPagos ?: 1).toString(),
                    descripcion = item.descripcion,
                ),
                errorMessage = null,
            )
        }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(showEditor = false, editing = null) }
    }

    fun save(editor: PlaneadoEditorState) {
        viewModelScope.launch {
            runCatching {
                val monto = editor.monto.replace(',', '.').toDoubleOrNull()
                    ?: error("El monto no es válido")
                val cantidad = if (editor.esRecurrente) {
                    editor.cantidadPagos.trim().toIntOrNull()
                        ?: error("La cantidad de pagos no es válida")
                } else {
                    null
                }
                val diasPeriodo = if (editor.esRecurrente && editor.frecuenciaManual) {
                    editor.diasPeriodo.trim().toIntOrNull()
                        ?.takeIf { it >= 1 }
                        ?: error("Indica el periodo en días (mínimo 1)")
                } else {
                    null
                }
                repository.save(
                    MovimientoPlaneado(
                        id = editor.id,
                        presupuestoId = editor.presupuestoId,
                        categoriaId = editor.categoriaId,
                        direccion = editor.direccion,
                        fechaEstimada = editor.fechaEstimada,
                        monto = monto,
                        esRecurrente = editor.esRecurrente,
                        periodo = when {
                            !editor.esRecurrente || editor.frecuenciaManual -> null
                            else -> editor.periodo
                        },
                        diasPeriodo = diasPeriodo,
                        cantidadPagos = cantidad,
                        descripcion = editor.descripcion,
                    ),
                )
            }.onSuccess {
                dismissEditor()
                _uiState.update { it.copy(mutationNonce = it.mutationNonce + 1) }
                refresh()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "No se pudo guardar")
                }
            }
        }
    }

    fun delete(item: MovimientoPlaneado) {
        viewModelScope.launch {
            runCatching { repository.delete(item.id) }
                .onSuccess {
                    _uiState.update { it.copy(mutationNonce = it.mutationNonce + 1) }
                    refresh()
                }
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

    private fun hoy(): String {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return format.format(Calendar.getInstance().time)
    }

    private fun formatMonto(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            value.toString()
        }
    }
}
