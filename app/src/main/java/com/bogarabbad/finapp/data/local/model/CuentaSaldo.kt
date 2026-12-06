package com.bogarabbad.finapp.data.local.model

data class CuentaSaldoEstatus(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val clave: String,
    val nombre: String,
    /** 1 = entrada al afectar, -1 = salida al afectar */
    val direccion: Int,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
)

/**
 * Saldo en proceso / apartado sobre una cuenta.
 * [afectado] cuando [movimientoId] no es null: ya impactó el kardex.
 */
data class CuentaSaldo(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val cuentaId: Long,
    val estatusId: Long,
    val estatusClave: String? = null,
    val estatusNombre: String? = null,
    val estatusDireccion: Int? = null,
    val monto: Double = 0.0,
    val descripcion: String? = null,
    val movimientoId: Long? = null,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
) {
    val afectado: Boolean get() = movimientoId != null
}
