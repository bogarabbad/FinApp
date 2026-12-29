package com.bogarabbad.finapp.data.local.repository

import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.dao.CategoriaCuentaDao
import com.bogarabbad.finapp.data.local.dao.CuentaAgrupacionDao
import com.bogarabbad.finapp.data.local.dao.CuentaDao
import com.bogarabbad.finapp.data.local.dao.CuentaSaldoDao
import com.bogarabbad.finapp.data.local.dao.CuentaSaldoEstatusDao
import com.bogarabbad.finapp.data.local.dao.MovimientoDao
import com.bogarabbad.finapp.data.local.db.FinAppDatabase
import com.bogarabbad.finapp.data.local.db.SeedData
import com.bogarabbad.finapp.data.local.model.CategoriaCuenta
import com.bogarabbad.finapp.data.local.model.Cuenta
import com.bogarabbad.finapp.data.local.model.CuentaAgrupacion
import com.bogarabbad.finapp.data.local.model.CuentaAgrupacionDetalle
import com.bogarabbad.finapp.data.local.model.CuentaSaldo
import com.bogarabbad.finapp.data.local.model.CuentaSaldoEstatus
import com.bogarabbad.finapp.data.local.model.NuevoMovimiento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CuentasRepository(
    private val database: FinAppDatabase,
) {
    private val db get() = database.writableDatabase
    private val categoriaDao get() = CategoriaCuentaDao(db)
    private val cuentaDao get() = CuentaDao(db)
    private val agrupacionDao get() = CuentaAgrupacionDao(db)
    private val saldoEstatusDao get() = CuentaSaldoEstatusDao(db)
    private val saldoDao get() = CuentaSaldoDao(db)
    private val movimientoDao get() = MovimientoDao(db)

    suspend fun listCategorias(): List<CategoriaCuenta> = withContext(Dispatchers.IO) {
        categoriaDao.getAll()
    }

    suspend fun saveCategoria(categoria: CategoriaCuenta) = withContext(Dispatchers.IO) {
        val normalized = categoria.copy(
            usuarioId = LocalUsuario.ID,
            clave = categoria.clave.trim(),
            descripcion = categoria.descripcion?.trim()?.ifBlank { null },
        )
        require(normalized.clave.isNotEmpty()) { "La clave es obligatoria" }
        if (normalized.id == 0L) {
            categoriaDao.insert(normalized)
        } else {
            categoriaDao.update(normalized)
        }
    }

    suspend fun deleteCategoria(id: Long) = withContext(Dispatchers.IO) {
        require(!SeedData.isProtectedCategoria(id)) {
            "El tipo de cuenta del sistema no se puede eliminar"
        }
        categoriaDao.delete(id)
    }

    suspend fun listCuentas(): List<Cuenta> = withContext(Dispatchers.IO) {
        cuentaDao.getAll()
    }

    suspend fun getCuenta(id: Long): Cuenta? = withContext(Dispatchers.IO) {
        cuentaDao.getById(id)
    }

    suspend fun getCuentaPrincipal(): Cuenta? = withContext(Dispatchers.IO) {
        cuentaDao.getPrincipal()
    }

    suspend fun saveCuenta(cuenta: Cuenta) = withContext(Dispatchers.IO) {
        val normalized = cuenta.copy(
            usuarioId = LocalUsuario.ID,
            clave = cuenta.clave.trim(),
            nombre = cuenta.nombre.trim(),
            descripcion = cuenta.descripcion?.trim()?.ifBlank { null },
        )
        require(normalized.clave.isNotEmpty()) { "La clave es obligatoria" }
        require(normalized.nombre.isNotEmpty()) { "El nombre es obligatorio" }

        db.beginTransaction()
        try {
            if (normalized.esPrincipal) {
                cuentaDao.clearPrincipal(normalized.usuarioId)
            }
            if (normalized.id == 0L) {
                // El saldo contable lo gobiernan los movimientos; altas en 0.
                cuentaDao.insert(normalized.copy(monto = 0.0))
            } else {
                cuentaDao.update(normalized)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun deleteCuenta(id: Long) = withContext(Dispatchers.IO) {
        require(!SeedData.isProtectedCuenta(id)) {
            "La cuenta seed del sistema no se puede eliminar"
        }
        cuentaDao.delete(id)
    }

    suspend fun listSaldosEstatus(): List<CuentaSaldoEstatus> = withContext(Dispatchers.IO) {
        saldoEstatusDao.getAll()
    }

    suspend fun listSaldosByCuenta(cuentaId: Long): List<CuentaSaldo> =
        withContext(Dispatchers.IO) {
            saldoDao.listByCuenta(cuentaId)
        }

    suspend fun listSaldosPendientes(): List<CuentaSaldo> = withContext(Dispatchers.IO) {
        saldoDao.listPendientes()
    }

    suspend fun saveSaldo(saldo: CuentaSaldo): Long = withContext(Dispatchers.IO) {
        require(saldo.cuentaId > 0L) { "La cuenta es obligatoria" }
        require(saldo.estatusId > 0L) { "El estatus es obligatorio" }
        require(saldo.monto > 0.0) { "El monto debe ser mayor a cero" }
        saldoEstatusDao.getById(saldo.estatusId)
            ?: error("No se encontró el estatus del saldo")
        cuentaDao.getById(saldo.cuentaId)
            ?: error("No se encontró la cuenta")

        val normalized = saldo.copy(
            usuarioId = LocalUsuario.ID,
            descripcion = saldo.descripcion?.trim()?.ifBlank { null },
            movimientoId = null,
        )
        if (normalized.id == 0L) {
            saldoDao.insert(normalized)
        } else {
            val existing = saldoDao.getById(normalized.id)
                ?: error("No se encontró el saldo")
            require(!existing.afectado) {
                "No se puede editar un saldo ya afectado al kardex"
            }
            val updated = saldoDao.update(normalized)
            require(updated > 0) { "No se pudo actualizar el saldo" }
            normalized.id
        }
    }

    suspend fun deleteSaldo(id: Long) = withContext(Dispatchers.IO) {
        val existing = saldoDao.getById(id) ?: error("No se encontró el saldo")
        require(!existing.afectado) {
            "No se puede eliminar un saldo ya afectado al kardex"
        }
        val deleted = saldoDao.delete(id)
        require(deleted > 0) { "No se pudo eliminar el saldo" }
    }

    /**
     * Afecta un saldo en proceso: crea el movimiento del kardex según la
     * dirección del estatus y marca [CUENTAS_SALDOS.MOVIMIENTO].
     */
    suspend fun afectarSaldo(saldoId: Long): Long = withContext(Dispatchers.IO) {
        val saldo = saldoDao.getById(saldoId) ?: error("No se encontró el saldo")
        require(!saldo.afectado) { "El saldo ya está afectado" }
        val estatus = saldoEstatusDao.getById(saldo.estatusId)
            ?: error("No se encontró el estatus del saldo")
        val cuenta = cuentaDao.getById(saldo.cuentaId)
            ?: error("No se encontró la cuenta")

        val nuevo = when (estatus.direccion) {
            1 -> {
                NuevoMovimiento(
                    cuentaOrigenId = null,
                    cuentaDestinoId = cuenta.id,
                    categoriaId = SeedData.MOVIMIENTO_CATEGORIA_ENTRADA_ID,
                    descripcion = saldo.descripcion
                        ?: "Afectación de saldo: ${estatus.nombre}",
                    monto = saldo.monto,
                )
            }
            else -> {
                val saldoResultante = cuenta.monto - saldo.monto
                if (!cuenta.permiteNegativos && saldoResultante < -0.000_000_1) {
                    error(
                        "La cuenta \"${cuenta.nombre}\" no permite saldo negativo " +
                            "(saldo actual: ${cuenta.monto})",
                    )
                }
                NuevoMovimiento(
                    cuentaOrigenId = cuenta.id,
                    cuentaDestinoId = null,
                    categoriaId = SeedData.MOVIMIENTO_CATEGORIA_SALIDA_ID,
                    descripcion = saldo.descripcion
                        ?: "Afectación de saldo: ${estatus.nombre}",
                    monto = saldo.monto,
                )
            }
        }

        db.beginTransaction()
        try {
            val movimientoId = movimientoDao.insert(nuevo)
            val linked = saldoDao.setMovimiento(saldoId, movimientoId)
            require(linked > 0) { "No se pudo vincular el movimiento al saldo" }
            db.setTransactionSuccessful()
            movimientoId
        } finally {
            db.endTransaction()
        }
    }

    suspend fun listAgrupacionesDetalle(): List<CuentaAgrupacionDetalle> =
        withContext(Dispatchers.IO) {
            agrupacionDao.listDetalles()
        }

    suspend fun saveAgrupacion(
        agrupacion: CuentaAgrupacion,
        cuentaIds: Collection<Long>,
    ) = withContext(Dispatchers.IO) {
        val normalized = agrupacion.copy(
            usuarioId = LocalUsuario.ID,
            clave = agrupacion.clave.trim(),
            nombre = agrupacion.nombre.trim(),
            descripcion = agrupacion.descripcion?.trim()?.ifBlank { null },
        )
        require(normalized.clave.isNotEmpty()) { "La clave es obligatoria" }
        require(normalized.nombre.isNotEmpty()) { "El nombre es obligatorio" }
        val cuentasValidas = cuentaDao.getAll().map { it.id }.toSet()
        val miembros = cuentaIds.filter { it in cuentasValidas }.distinct()

        db.beginTransaction()
        try {
            val id = if (normalized.id == 0L) {
                agrupacionDao.insert(normalized)
            } else {
                agrupacionDao.update(normalized)
                normalized.id
            }
            agrupacionDao.replaceMiembros(id, miembros)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun deleteAgrupacion(id: Long) = withContext(Dispatchers.IO) {
        agrupacionDao.delete(id)
    }
}
