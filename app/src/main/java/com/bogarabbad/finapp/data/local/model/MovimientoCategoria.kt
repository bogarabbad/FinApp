package com.bogarabbad.finapp.data.local.model

data class MovimientoCategoria(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val clave: String,
    val nombre: String,
    val descripcion: String? = null,
    /** 1 = entrada, -1 = salida */
    val direccion: Int,
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
)
