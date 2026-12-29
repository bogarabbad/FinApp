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

    /** Pendiente de salida: reserva dinero de la cuenta hasta afectarlo o eliminarlo. */
    val reservaSaldo: Boolean
        get() = !afectado && (estatusDireccion ?: 0) < 0
}

/** Total apartado pendiente de una lista de saldos en proceso. */
fun List<CuentaSaldo>.montoApartadoPendiente(): Double =
    filter { it.reservaSaldo }.sumOf { it.monto }
