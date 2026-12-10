package com.bogarabbad.finapp.data.local.repository

import android.database.sqlite.SQLiteConstraintException
import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.dao.BitacoraDao
import com.bogarabbad.finapp.data.local.dao.CuentaDao
import com.bogarabbad.finapp.data.local.dao.MovimientoCategoriaDao
import com.bogarabbad.finapp.data.local.dao.MovimientoDao
import com.bogarabbad.finapp.data.local.db.FinAppDatabase
import com.bogarabbad.finapp.data.local.db.SeedData
import com.bogarabbad.finapp.data.local.model.ActualizarMovimiento
import com.bogarabbad.finapp.data.local.model.BitacoraEntrada
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.MovimientoFiltro
import com.bogarabbad.finapp.data.local.model.NuevaBitacoraEntrada
import com.bogarabbad.finapp.data.local.model.NuevoMovimiento
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MovimientosRepository(
    private val database: FinAppDatabase,
) {
    private val db get() = database.writableDatabase
    private val categoriaDao get() = MovimientoCategoriaDao(db)
    private val movimientoDao get() = MovimientoDao(db)
    private val cuentaDao get() = CuentaDao(db)
    private val bitacoraDao get() = BitacoraDao(db)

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

    suspend fun listKardex(
        cuentaId: Long,
        fechaDesde: String? = null,
        fechaHasta: String? = null,
    ): List<CuentaKardexLinea> =
        withContext(Dispatchers.IO) {
            movimientoDao.listKardex(
                cuentaId = cuentaId,
                fechaDesde = fechaDesde,
                fechaHasta = fechaHasta,
            )
        }

    suspend fun getMovimiento(id: Long): Movimiento? = withContext(Dispatchers.IO) {
        movimientoDao.getById(id)
    }

    /**
     * Crea un movimiento del kardex.
     * Debe tener al menos cuenta origen o destino; el monto debe ser > 0.
     * Los triggers actualizan [CUENTAS.MONTO] automáticamente.
     * Si una cuenta afectada no permite negativos, se rechaza cuando el saldo
     * resultante sería < 0.
     */
    suspend fun crearMovimiento(nuevo: NuevoMovimiento): Long = withContext(Dispatchers.IO) {
        insertMovimientoValidado(nuevo)
    }

    /**
     * Actualiza un movimiento (monto, cuentas, categoría, descripción, [CREADO_EN]).
     * Los triggers `trg_movimiento_au_*` recalculan [CUENTAS.MONTO] de las cuentas
     * afectadas (viejas y nuevas).
     */
    suspend fun actualizarMovimiento(cambio: ActualizarMovimiento) = withContext(Dispatchers.IO) {
        require(cambio.id > 0L) { "Movimiento inválido" }
        require(cambio.cuentaOrigenId != null || cambio.cuentaDestinoId != null) {
            "El movimiento debe tener cuenta origen y/o destino"
        }
        require(cambio.categoriaId > 0L) { "La categoría es obligatoria" }
        require(cambio.monto > 0.0) { "El monto debe ser mayor a cero" }
        val creadoEn = normalizeCreadoEn(cambio.creadoEn)

        val actual = movimientoDao.getById(cambio.id)
            ?: error("No se encontró el movimiento")

        val affectedIds = linkedSetOf(
            actual.cuentaOrigenId,
            actual.cuentaDestinoId,
            cambio.cuentaOrigenId,
            cambio.cuentaDestinoId,
        ).filterNotNull()

        for (cuentaId in affectedIds) {
            val cuenta = cuentaDao.getById(cuentaId)
                ?: error("Cuenta no encontrada")
            val proyectado = cuenta.monto -
                efectoEnCuenta(
                    cuentaId = cuentaId,
                    origenId = actual.cuentaOrigenId,
                    destinoId = actual.cuentaDestinoId,
                    monto = actual.monto,
                ) +
                efectoEnCuenta(
                    cuentaId = cuentaId,
                    origenId = cambio.cuentaOrigenId,
                    destinoId = cambio.cuentaDestinoId,
                    monto = cambio.monto,
                )
            validateSaldoNoNegativo(cuenta, proyectado)
        }

        val updated = movimientoDao.update(
            id = cambio.id,
            cuentaOrigenId = cambio.cuentaOrigenId,
            cuentaDestinoId = cambio.cuentaDestinoId,
            categoriaId = cambio.categoriaId,
            descripcion = cambio.descripcion?.trim()?.ifBlank { null },
            monto = cambio.monto,
            creadoEn = creadoEn,
        )
        require(updated > 0) { "No se pudo actualizar el movimiento" }
    }

    suspend fun listBitacoraPendientes(): List<BitacoraEntrada> = withContext(Dispatchers.IO) {
        bitacoraDao.listPendientes()
    }

    /** Registra una previa (monto + descripción) sin impactar el kardex. */
    suspend fun registrarBitacora(nueva: NuevaBitacoraEntrada): Long = withContext(Dispatchers.IO) {
        require(nueva.monto > 0.0) { "El monto debe ser mayor a cero" }
        require(nueva.direccion == 1 || nueva.direccion == -1) {
            "La dirección debe ser Entrada (1) o Salida (-1)"
        }
        bitacoraDao.insert(
            BitacoraEntrada(
                usuarioId = LocalUsuario.ID,
                monto = nueva.monto,
                descripcion = nueva.descripcion?.trim()?.ifBlank { null },
                direccion = nueva.direccion,
            ),
        )
    }

    suspend fun deleteBitacoraPendiente(id: Long) = withContext(Dispatchers.IO) {
        val existing = bitacoraDao.getById(id) ?: error("No se encontró la entrada")
        require(!existing.afectada) { "No se puede eliminar una bitácora ya afectada" }
        val deleted = bitacoraDao.deletePendiente(id)
        require(deleted > 0) { "No se pudo eliminar la entrada" }
    }

    /**
     * Afecta una previa de bitácora: crea el movimiento contable y la marca
     * como afectada. Hasta este momento no altera [CUENTAS.MONTO].
     */
    suspend fun afectarBitacora(
        bitacoraId: Long,
        cuentaId: Long,
        categoriaId: Long,
        descripcion: String?,
        monto: Double? = null,
    ): Long = withContext(Dispatchers.IO) {
        val entrada = bitacoraDao.getById(bitacoraId)
            ?: error("No se encontró la entrada de bitácora")
        require(!entrada.afectada) { "La bitácora ya está afectada" }
        val categoria = categoriaDao.getAll().firstOrNull { it.id == categoriaId }
            ?: error("No se encontró la categoría")
        require(categoria.direccion == 1 || categoria.direccion == -1) {
            "Categoría con dirección inválida"
        }
        val montoFinal = monto ?: entrada.monto
        require(montoFinal > 0.0) { "El monto debe ser mayor a cero" }

        val nuevo = when (categoria.direccion) {
            1 -> NuevoMovimiento(
                cuentaOrigenId = null,
                cuentaDestinoId = cuentaId,
                categoriaId = categoriaId,
                descripcion = descripcion,
                monto = montoFinal,
            )
            else -> NuevoMovimiento(
                cuentaOrigenId = cuentaId,
                cuentaDestinoId = null,
                categoriaId = categoriaId,
                descripcion = descripcion,
                monto = montoFinal,
            )
        }

        db.beginTransaction()
        try {
            val movimientoId = insertMovimientoValidado(nuevo)
            val linked = bitacoraDao.marcarAfectada(
                id = bitacoraId,
                movimientoId = movimientoId,
                cuentaId = cuentaId,
                categoriaId = categoriaId,
                direccion = categoria.direccion,
                descripcion = descripcion,
            )
            require(linked > 0) { "No se pudo marcar la bitácora como afectada" }
            db.setTransactionSuccessful()
            movimientoId
        } finally {
            db.endTransaction()
        }
    }

    private fun insertMovimientoValidado(nuevo: NuevoMovimiento): Long {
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

        return movimientoDao.insert(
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

    private fun efectoEnCuenta(
        cuentaId: Long,
        origenId: Long?,
        destinoId: Long?,
        monto: Double,
    ): Double {
        var efecto = 0.0
        if (origenId == cuentaId) efecto -= monto
        if (destinoId == cuentaId) efecto += monto
        return efecto
    }

    /**
     * Normaliza a `yyyy-MM-dd HH:mm:ss` (fecha de registro = CREADO_EN).
     * Acepta también `yyyy-MM-dd` y `yyyy-MM-dd HH:mm`.
     */
    private fun normalizeCreadoEn(raw: String): String {
        val value = raw.trim()
        require(value.isNotEmpty()) { "La fecha de registro es obligatoria" }
        val patterns = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd",
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(value)
            }.getOrNull() ?: continue
            return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(parsed)
        }
        throw IllegalArgumentException(
            "Fecha inválida. Usa yyyy-MM-dd HH:mm:ss",
            ParseException(value, 0),
        )
    }
}
