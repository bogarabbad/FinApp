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
import com.bogarabbad.finapp.data.local.model.GuardarTransferencia
import com.bogarabbad.finapp.data.local.model.Movimiento
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.data.local.model.MovimientoFiltro
import com.bogarabbad.finapp.data.local.model.NuevaBitacoraEntrada
import com.bogarabbad.finapp.data.local.model.NuevoMovimiento
import com.bogarabbad.finapp.data.local.model.TransferenciaRules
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
        val claveReservada = normalized.clave.equals(TransferenciaRules.CLAVE_CATEGORIA, ignoreCase = true)
        val actual = if (normalized.id == 0L) {
            null
        } else {
            categoriaDao.getAll().firstOrNull { it.id == normalized.id }
        }
        val paraGuardar = if (actual?.esTransferencia == true) {
            normalized.copy(
                clave = TransferenciaRules.CLAVE_CATEGORIA,
                esTransferencia = true,
                direccion = actual.direccion,
            )
        } else {
            require(!claveReservada) { "La clave TRANSFERENCIA está reservada" }
            normalized.copy(esTransferencia = false)
        }
        try {
            if (paraGuardar.id == 0L) {
                categoriaDao.insert(paraGuardar)
            } else {
                categoriaDao.update(paraGuardar)
            }
        } catch (error: SQLiteConstraintException) {
            throw IllegalArgumentException("Ya existe una categoría con esa clave", error)
        }
    }

    suspend fun deleteCategoria(id: Long) = withContext(Dispatchers.IO) {
        val existente = categoriaDao.getAll().firstOrNull { it.id == id }
            ?: error("No se encontró la categoría")
        require(!SeedData.isProtectedMovimientoCategoria(existente)) {
            if (existente.esTransferencia) {
                "La categoría de transferencia no se puede eliminar"
            } else {
                "La categoría seed del sistema no se puede eliminar"
            }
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

    /** Kardex de varias cuentas, en el mismo rango. Cada movimiento no-traspaso aparece una vez. */
    suspend fun listKardexCuentas(
        cuentaIds: List<Long>,
        fechaDesde: String? = null,
        fechaHasta: String? = null,
    ): List<CuentaKardexLinea> = withContext(Dispatchers.IO) {
        if (cuentaIds.isEmpty()) {
            emptyList()
        } else {
            cuentaIds.flatMap { cuentaId ->
                movimientoDao.listKardex(
                    cuentaId = cuentaId,
                    fechaDesde = fechaDesde,
                    fechaHasta = fechaHasta,
                )
            }
        }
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
        require(!TransferenciaRules.esMovimientoTransferencia(cambio.cuentaOrigenId, cambio.cuentaDestinoId)) {
            "Usa Transferencias para mover dinero entre cuentas"
        }
        val creadoEn = normalizeCreadoEn(cambio.creadoEn)

        inTransaction {
            val actual = movimientoDao.getById(cambio.id)
                ?: error("No se encontró el movimiento")
            require(!actual.esTransferencia) {
                "Edita la transferencia en Transferencias"
            }
            validarSaldosProyectados(
                cuentas = listOf(
                    actual.cuentaOrigenId,
                    actual.cuentaDestinoId,
                    cambio.cuentaOrigenId,
                    cambio.cuentaDestinoId,
                ),
                origenAntes = actual.cuentaOrigenId,
                destinoAntes = actual.cuentaDestinoId,
                montoAntes = actual.monto,
                origenDespues = cambio.cuentaOrigenId,
                destinoDespues = cambio.cuentaDestinoId,
                montoDespues = cambio.monto,
            )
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
    }

    /**
     * Crea o actualiza una transferencia: un solo movimiento con origen y destino.
     * Los triggers recalculan el saldo de las dos cuentas en la misma transacción.
     */
    suspend fun guardarTransferencia(datos: GuardarTransferencia): Long = withContext(Dispatchers.IO) {
        TransferenciaRules.validarCuentasYMonto(
            origenId = datos.cuentaOrigenId,
            destinoId = datos.cuentaDestinoId,
            monto = datos.monto,
        )
        val creadoEn = normalizeCreadoEn(datos.creadoEn)
        val descripcion = datos.descripcion?.trim()?.ifBlank { null }
        inTransaction {
            val categoriaId = idCategoriaTransferencia()
            if (datos.id == null || datos.id == 0L) {
                insertMovimientoValidado(
                    NuevoMovimiento(
                        cuentaOrigenId = datos.cuentaOrigenId,
                        cuentaDestinoId = datos.cuentaDestinoId,
                        categoriaId = categoriaId,
                        descripcion = descripcion,
                        monto = datos.monto,
                        creadoEn = creadoEn,
                    ),
                )
            } else {
                val actual = movimientoDao.getById(datos.id)
                    ?: error("No se encontró la transferencia")
                require(actual.esTransferencia) {
                    "Este movimiento no es una transferencia"
                }
                validarSaldosProyectados(
                    cuentas = listOf(
                        actual.cuentaOrigenId,
                        actual.cuentaDestinoId,
                        datos.cuentaOrigenId,
                        datos.cuentaDestinoId,
                    ),
                    origenAntes = actual.cuentaOrigenId,
                    destinoAntes = actual.cuentaDestinoId,
                    montoAntes = actual.monto,
                    origenDespues = datos.cuentaOrigenId,
                    destinoDespues = datos.cuentaDestinoId,
                    montoDespues = datos.monto,
                )
                val updated = movimientoDao.update(
                    id = datos.id,
                    cuentaOrigenId = datos.cuentaOrigenId,
                    cuentaDestinoId = datos.cuentaDestinoId,
                    categoriaId = categoriaId,
                    descripcion = descripcion,
                    monto = datos.monto,
                    creadoEn = creadoEn,
                )
                require(updated > 0) { "No se pudo actualizar la transferencia" }
                datos.id
            }
        }
    }

    /**
     * Borra la transferencia y revierte el saldo de origen y destino.
     * El trigger AFTER DELETE corre dentro de la misma transacción.
     */
    suspend fun eliminarTransferencia(id: Long) = withContext(Dispatchers.IO) {
        require(id > 0L) { "Transferencia inválida" }
        inTransaction {
            val actual = movimientoDao.getById(id)
                ?: error("No se encontró la transferencia")
            require(actual.esTransferencia) {
                "Solo puedes eliminar transferencias entre cuentas"
            }
            val deleted = movimientoDao.delete(id)
            require(deleted > 0) { "No se pudo eliminar la transferencia" }
        }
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
        if (nuevo.cuentaOrigenId != null && nuevo.cuentaOrigenId == nuevo.cuentaDestinoId) {
            error("La cuenta de origen y la de destino deben ser distintas")
        }

        validarSaldosProyectados(
            cuentas = listOf(nuevo.cuentaOrigenId, nuevo.cuentaDestinoId),
            origenAntes = null,
            destinoAntes = null,
            montoAntes = 0.0,
            origenDespues = nuevo.cuentaOrigenId,
            destinoDespues = nuevo.cuentaDestinoId,
            montoDespues = nuevo.monto,
        )

        return movimientoDao.insert(
            nuevo.copy(descripcion = nuevo.descripcion?.trim()?.ifBlank { null }),
        )
    }

    private fun validarSaldosProyectados(
        cuentas: List<Long?>,
        origenAntes: Long?,
        destinoAntes: Long?,
        montoAntes: Double,
        origenDespues: Long?,
        destinoDespues: Long?,
        montoDespues: Double,
    ) {
        for (cuentaId in cuentas.filterNotNull().distinct()) {
            val cuenta = cuentaDao.getById(cuentaId) ?: error(
                when (cuentaId) {
                    origenDespues -> "Cuenta origen no encontrada"
                    destinoDespues -> "Cuenta destino no encontrada"
                    origenAntes -> "Cuenta origen no encontrada"
                    else -> "Cuenta destino no encontrada"
                },
            )
            val proyectado = TransferenciaRules.saldoTrasCambio(
                saldoActual = cuenta.monto,
                cuentaId = cuentaId,
                origenAntes = origenAntes,
                destinoAntes = destinoAntes,
                montoAntes = montoAntes,
                origenDespues = origenDespues,
                destinoDespues = destinoDespues,
                montoDespues = montoDespues,
            )
            validateSaldoNoNegativo(cuenta, proyectado)
        }
    }

    private fun idCategoriaTransferencia(): Long {
        return categoriaDao.getAll().firstOrNull { it.esTransferencia }?.id
            ?: error("No está la categoría de transferencia")
    }

    private fun <T> inTransaction(block: () -> T): T {
        db.beginTransaction()
        try {
            return block().also { db.setTransactionSuccessful() }
        } finally {
            db.endTransaction()
        }
    }

    private fun validateSaldoNoNegativo(cuenta: Cuenta, saldoResultante: Double) {
        if (!cuenta.permiteNegativos && saldoResultante < -0.000_000_1) {
            error(
                "La cuenta \"${cuenta.nombre}\" no permite saldo negativo " +
                    "(saldo actual: ${cuenta.monto})",
            )
        }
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
