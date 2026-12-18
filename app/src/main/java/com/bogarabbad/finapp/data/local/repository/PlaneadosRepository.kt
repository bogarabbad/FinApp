package com.bogarabbad.finapp.data.local.repository

import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.dao.MovimientoCategoriaDao
import com.bogarabbad.finapp.data.local.dao.MovimientoPlaneadoDao
import com.bogarabbad.finapp.data.local.dao.PresupuestoDao
import com.bogarabbad.finapp.data.local.db.FinAppDatabase
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.MovimientoPlaneado
import com.bogarabbad.finapp.data.local.model.PeriodoPlaneado
import com.bogarabbad.finapp.data.local.model.Presupuesto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PlaneadosRepository(
    private val database: FinAppDatabase,
) {
    private val db get() = database.writableDatabase
    private val planeadoDao get() = MovimientoPlaneadoDao(db)
    private val categoriaDao get() = MovimientoCategoriaDao(db)
    private val presupuestoDao get() = PresupuestoDao(db)

    suspend fun list(): List<MovimientoPlaneado> = withContext(Dispatchers.IO) {
        planeadoDao.getAll()
    }

    suspend fun listByPresupuesto(presupuestoId: Long): List<MovimientoPlaneado> =
        withContext(Dispatchers.IO) {
            planeadoDao.listByPresupuesto(presupuestoId)
        }

    suspend fun listCategorias(): List<MovimientoCategoria> = withContext(Dispatchers.IO) {
        categoriaDao.getAll().filter { !it.esTransferencia }
    }

    suspend fun listPresupuestos(): List<Presupuesto> = withContext(Dispatchers.IO) {
        presupuestoDao.getAll()
    }

    suspend fun save(item: MovimientoPlaneado) = withContext(Dispatchers.IO) {
        val descripcion = item.descripcion.trim()
        val fecha = item.fechaEstimada.trim()
        require(descripcion.isNotEmpty()) { "La descripción es obligatoria" }
        require(fecha.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
            "La fecha estimada no es válida"
        }
        require(item.monto >= 0.0) { "El monto no puede ser negativo" }
        require(item.direccion == 1 || item.direccion == -1) {
            "La dirección debe ser entrada o salida"
        }

        val presupuestoId = item.presupuestoId?.takeIf { it > 0L }
            ?: error("Elige un presupuesto")
        presupuestoDao.getById(presupuestoId)
            ?: error("El presupuesto no existe")

        val categoriaId = item.categoriaId?.takeIf { it > 0L }
        if (categoriaId != null) {
            val categoria = categoriaDao.getAll()
                .firstOrNull { it.id == categoriaId && !it.esTransferencia }
                ?: error("La categoría no es válida")
            require(categoria.direccion == item.direccion) {
                "La categoría no coincide con la dirección del planeado"
            }
        }

        val periodo: PeriodoPlaneado?
        val diasPeriodo: Int?
        val cantidad: Int?
        if (item.esRecurrente) {
            cantidad = item.cantidadPagos
            require(cantidad != null && cantidad >= 1) {
                "Indica la cantidad de pagos"
            }
            val dias = item.diasPeriodo
            if (dias != null) {
                require(dias >= 1) { "El periodo en días debe ser al menos 1" }
                require(item.periodo == null) {
                    "No combines periodo fijo con días manuales"
                }
                periodo = null
                diasPeriodo = dias
            } else {
                periodo = item.periodo
                    ?: error("Elige la frecuencia o indica los días")
                diasPeriodo = null
            }
        } else {
            periodo = null
            diasPeriodo = null
            cantidad = null
        }

        val normalized = item.copy(
            usuarioId = LocalUsuario.ID,
            presupuestoId = presupuestoId,
            categoriaId = categoriaId,
            direccion = item.direccion,
            fechaEstimada = fecha,
            descripcion = descripcion,
            periodo = periodo,
            diasPeriodo = diasPeriodo,
            cantidadPagos = cantidad,
        )

        if (normalized.id == 0L) {
            planeadoDao.insert(normalized)
        } else {
            val updated = planeadoDao.update(normalized)
            require(updated > 0) { "No se pudo actualizar el movimiento planeado" }
        }
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        val deleted = planeadoDao.delete(id)
        require(deleted > 0) { "No se pudo eliminar el movimiento planeado" }
    }
}
