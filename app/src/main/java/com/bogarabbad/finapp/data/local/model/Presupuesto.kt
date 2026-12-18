package com.bogarabbad.finapp.data.local.model

/**
 * Presupuesto: contenedor de movimientos planeados (forecast).
 * Independiente del kardex / cuentas.
 * Las fechas viven solo en cada [MovimientoPlaneado.fechaEstimada].
 */
data class Presupuesto(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val clave: String,
    val nombre: String,
    val descripcion: String? = null,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
)
