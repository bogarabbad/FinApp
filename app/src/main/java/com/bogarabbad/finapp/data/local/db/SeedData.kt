package com.bogarabbad.finapp.data.local.db

import com.bogarabbad.finapp.data.local.model.MovimientoCategoria

/**
 * Registros seed del sistema. Se identifican por ID fijo.
 *
 * - Se aseguran en cada create/upgrade vía `assets/db/seed.sql`.
 * - Pueden modificarse; no pueden eliminarse.
 * - La categoría de transferencia no tiene ID fijo (los usuarios ya
 *   pudieron ocupar el 3). Se protege con [MovimientoCategoria.esTransferencia].
 */
object SeedData {
    const val CATEGORIA_GENERAL_ID = 1L
    const val CUENTA_PRINCIPAL_ID = 1L

    const val MOVIMIENTO_CATEGORIA_ENTRADA_ID = 1L
    const val MOVIMIENTO_CATEGORIA_SALIDA_ID = 2L

    const val SALDO_ESTATUS_APARTADO_ID = 1L
    const val SALDO_ESTATUS_POR_COBRAR_ID = 2L
    const val SALDO_ESTATUS_POR_PAGAR_ID = 3L

    fun isProtectedCategoria(id: Long): Boolean = id == CATEGORIA_GENERAL_ID

    fun isProtectedCuenta(id: Long): Boolean = id == CUENTA_PRINCIPAL_ID

    fun isProtectedMovimientoCategoria(id: Long): Boolean {
        return id == MOVIMIENTO_CATEGORIA_ENTRADA_ID || id == MOVIMIENTO_CATEGORIA_SALIDA_ID
    }

    fun isProtectedMovimientoCategoria(categoria: MovimientoCategoria): Boolean {
        return isProtectedMovimientoCategoria(categoria.id) || categoria.esTransferencia
    }

    fun isProtectedSaldoEstatus(id: Long): Boolean {
        return id == SALDO_ESTATUS_APARTADO_ID ||
            id == SALDO_ESTATUS_POR_COBRAR_ID ||
            id == SALDO_ESTATUS_POR_PAGAR_ID
    }
}
