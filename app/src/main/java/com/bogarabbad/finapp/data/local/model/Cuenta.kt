package com.bogarabbad.finapp.data.local.model

data class Cuenta(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val clave: String,
    val nombre: String,
    val descripcion: String? = null,
    val categoriaId: Long? = null,
    val categoriaClave: String? = null,
    val monto: Double = 0.0,
    val esPrincipal: Boolean = false,
    /** Si es false, no se permiten movimientos que dejen el saldo < 0. */
    val permiteNegativos: Boolean = true,
    /** Si es true, el [monto] entra en el total «Saldo disponible». */
    val esSaldoDisponible: Boolean = true,
    /**
     * Suma de saldos en proceso pendientes con dirección de salida
     * (apartados y por pagar). No altera el saldo contable.
     */
    val montoApartado: Double = 0.0,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
) {
    /** Saldo contable menos lo apartado en esta cuenta. */
    val saldoDisponibleNeto: Double get() = monto - montoApartado
}
