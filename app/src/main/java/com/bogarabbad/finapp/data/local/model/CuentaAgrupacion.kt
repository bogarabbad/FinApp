package com.bogarabbad.finapp.data.local.model

data class CuentaAgrupacion(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val clave: String,
    val nombre: String,
    val descripcion: String? = null,
    val orden: Int = 0,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
)

/** Agrupación con miembros y suma de saldos contables. */
data class CuentaAgrupacionDetalle(
    val agrupacion: CuentaAgrupacion,
    val cuentas: List<Cuenta>,
) {
    val total: Double get() = cuentas.sumOf { it.monto }
}
