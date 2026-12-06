package com.bogarabbad.finapp.data.local.model

data class Movimiento(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val cuentaOrigenId: Long? = null,
    val cuentaOrigenNombre: String? = null,
    val cuentaDestinoId: Long? = null,
    val cuentaDestinoNombre: String? = null,
    val categoriaId: Long,
    val categoriaClave: String? = null,
    val categoriaNombre: String? = null,
    val categoriaDireccion: Int? = null,
    val descripcion: String? = null,
    val monto: Double = 0.0,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
)

data class MovimientoFiltro(
    val fechaDesde: String? = null,
    val fechaHasta: String? = null,
    val categoriaId: Long? = null,
)

data class NuevoMovimiento(
    val cuentaOrigenId: Long? = null,
    val cuentaDestinoId: Long? = null,
    val categoriaId: Long,
    val descripcion: String? = null,
    val monto: Double,
)

/**
 * Línea del kardex de una cuenta.
 * Entrada: movimiento con la cuenta como destino.
 * Salida: movimiento con la cuenta como origen.
 * [saldo] es el saldo contable acumulado tras ese movimiento.
 */
data class CuentaKardexLinea(
    val movimientoId: Long,
    val fecha: String?,
    val concepto: String,
    val descripcion: String?,
    val entrada: Double,
    val salida: Double,
    val saldo: Double,
)
