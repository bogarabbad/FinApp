package com.bogarabbad.finapp.data.local.model

data class CategoriaCuenta(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val clave: String,
    val descripcion: String? = null,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
)
