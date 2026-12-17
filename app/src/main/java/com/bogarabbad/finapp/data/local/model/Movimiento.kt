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
    /** Saldo contable de la cuenta origen justo después de este movimiento. */
    val saldoOrigenDespues: Double? = null,
    /** Saldo contable de la cuenta destino justo después de este movimiento. */
    val saldoDestinoDespues: Double? = null,
) {
    /**
     * Traspaso entre dos cuentas. No es ingreso ni egreso:
     * el origen baja y el destino sube por el mismo monto.
     */
    val esTransferencia: Boolean
        get() = TransferenciaRules.esMovimientoTransferencia(cuentaOrigenId, cuentaDestinoId)
}

data class MovimientoFiltro(
    val fechaDesde: String? = null,
    val fechaHasta: String? = null,
    val categoriaId: Long? = null,
    /** true = solo transferencias; false = excluirlas; null = todas. */
    val soloTransferencias: Boolean? = null,
)

data class NuevoMovimiento(
    val cuentaOrigenId: Long? = null,
    val cuentaDestinoId: Long? = null,
    val categoriaId: Long,
    val descripcion: String? = null,
    val monto: Double,
    /** Fecha de registro `yyyy-MM-dd HH:mm:ss`. Nulo usa la hora actual. */
    val creadoEn: String? = null,
)

/**
 * Actualización de un movimiento del kardex.
 * [creadoEn] es la fecha/hora de registro (`yyyy-MM-dd HH:mm:ss`).
 */
data class ActualizarMovimiento(
    val id: Long,
    val cuentaOrigenId: Long? = null,
    val cuentaDestinoId: Long? = null,
    val categoriaId: Long,
    val descripcion: String? = null,
    val monto: Double,
    val creadoEn: String,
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
    /** Categoría del movimiento ([MOVIMIENTOS_CATEGORIAS.ID]). */
    val categoriaId: Long = 0L,
    /** Traspaso entre cuentas. */
    val esTransferencia: Boolean = false,
    /** La otra cuenta del traspaso, si [esTransferencia]. */
    val contraparte: String? = null,
)

/** Totales de ingreso/egreso de una cuenta en un día (`yyyy-MM-dd`). */
data class CuentaMetricasDia(
    val fecha: String,
    val ingresos: Double,
    val egresos: Double,
)

/** Acumulado por concepto de movimiento (categoría) en el rango filtrado. */
data class CuentaMetricasConcepto(
    val concepto: String,
    val monto: Double,
    val movimientos: Int,
)
