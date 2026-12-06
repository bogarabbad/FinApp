package com.bogarabbad.finapp.data.local.repository

import android.database.sqlite.SQLiteConstraintException
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.dao.CuentaDao
import com.bogarabbad.finapp.data.local.dao.MovimientoCategoriaDao
import com.bogarabbad.finapp.data.local.dao.MovimientoDao
import com.bogarabbad.finapp.data.local.db.FinAppDatabase
import com.bogarabbad.finapp.data.local.db.SeedData
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.MovimientoFiltro
import com.bogarabbad.finapp.data.local.model.NuevoMovimiento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MovimientosRepository(
    private val database: FinAppDatabase,
) {
    private val db get() = database.writableDatabase
    private val categoriaDao get() = MovimientoCategoriaDao(db)
    private val movimientoDao get() = MovimientoDao(db)
    private val cuentaDao get() = CuentaDao(db)

    suspend fun listCategorias(): List<MovimientoCategoria> = withContext(Dispatchers.IO) {
        categoriaDao.getAll()
    }

    suspend fun saveCategoria(categoria: MovimientoCategoria) = withContext(Dispatchers.IO) {
        val normalized = categoria.copy(
            usuarioId = LocalUsuario.ID,
            clave = categoria.clave.trim(),
            nombre = categoria.nombre.trim(),
            descripcion = categoria.descripcion?.trim()?.ifBlank { null },
        )
        require(normalized.clave.isNotEmpty()) { "La clave es obligatoria" }
        require(normalized.nombre.isNotEmpty()) { "El nombre es obligatorio" }
        require(normalized.direccion == 1 || normalized.direccion == -1) {
            "La dirección debe ser Entrada (1) o Salida (-1)"
        }
        try {
            if (normalized.id == 0L) {
                categoriaDao.insert(normalized)
            } else {
                categoriaDao.update(normalized)
            }
        } catch (error: SQLiteConstraintException) {
            throw IllegalArgumentException("Ya existe una categoría con esa clave", error)
        }
    }

    suspend fun deleteCategoria(id: Long) = withContext(Dispatchers.IO) {
        require(!SeedData.isProtectedMovimientoCategoria(id)) {
            "La categoría seed del sistema no se puede eliminar"
        }
        try {
            val deleted = categoriaDao.delete(id)
            require(deleted > 0) { "No se encontró la categoría" }
        } catch (error: SQLiteConstraintException) {
            throw IllegalArgumentException(
                "No se puede eliminar: hay movimientos que usan esta categoría",
                error,
            )
        }
    }

    suspend fun listMovimientos(filtro: MovimientoFiltro): List<Movimiento> =
        withContext(Dispatchers.IO) {
            movimientoDao.list(filtro)
        }

    suspend fun listKardex(cuentaId: Long): List<CuentaKardexLinea> =
        withContext(Dispatchers.IO) {
            movimientoDao.listKardex(cuentaId)
        }

    /**
     * Crea un movimiento del kardex.
     * Debe tener al menos cuenta origen o destino; el monto debe ser > 0.
     * Los triggers actualizan [CUENTAS.MONTO] automáticamente.
     * Si una cuenta afectada no permite negativos, se rechaza cuando el saldo
     * resultante sería < 0.
     */
    suspend fun crearMovimiento(nuevo: NuevoMovimiento): Long = withContext(Dispatchers.IO) {
        require(nuevo.cuentaOrigenId != null || nuevo.cuentaDestinoId != null) {
            "El movimiento debe tener cuenta origen y/o destino"
        }
        require(nuevo.categoriaId > 0L) { "La categoría es obligatoria" }
        require(nuevo.monto > 0.0) { "El monto debe ser mayor a cero" }

        nuevo.cuentaOrigenId?.let { id ->
            val cuenta = cuentaDao.getById(id) ?: error("Cuenta origen no encontrada")
            validateSaldoNoNegativo(cuenta, cuenta.monto - nuevo.monto)
        }
        nuevo.cuentaDestinoId?.let { id ->
            if (id != nuevo.cuentaOrigenId) {
                val cuenta = cuentaDao.getById(id) ?: error("Cuenta destino no encontrada")
                validateSaldoNoNegativo(cuenta, cuenta.monto + nuevo.monto)
            }
        }

        movimientoDao.insert(
            nuevo.copy(descripcion = nuevo.descripcion?.trim()?.ifBlank { null }),
        )
    }

    private fun validateSaldoNoNegativo(cuenta: Cuenta, saldoResultante: Double) {
        if (!cuenta.permiteNegativos && saldoResultante < -0.000_000_1) {
            error(
                "La cuenta \"${cuenta.nombre}\" no permite saldo negativo " +
                    "(saldo actual: ${cuenta.monto})",
            )
        }
    }
}
