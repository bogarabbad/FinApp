package com.bogarabbad.finapp.data.local.model

/**
 * Previa de movimiento en bitácora (fuera del kardex contable).
 * Se registra con monto + descripción; al **afectar** se crea un [Movimiento]
 * y se vincula en [movimientoId].
 */
data class BitacoraEntrada(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val monto: Double = 0.0,
    val descripcion: String? = null,
    /** 1 = entrada, -1 = salida. Default salida. */
    val direccion: Int = -1,
    val cuentaId: Long? = null,
    val categoriaId: Long? = null,
    val movimientoId: Long? = null,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
) {
    val afectada: Boolean get() = movimientoId != null
}

data class NuevaBitacoraEntrada(
    val monto: Double,
    val descripcion: String?,
    val direccion: Int = -1,
)
