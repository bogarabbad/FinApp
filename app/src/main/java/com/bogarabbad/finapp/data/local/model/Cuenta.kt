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
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
)
