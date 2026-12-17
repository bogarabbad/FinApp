package com.bogarabbad.finapp.data.local.model

data class MovimientoCategoria(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val clave: String,
    val nombre: String,
    val descripcion: String? = null,
    /** 1 = entrada, -1 = salida */
    val direccion: Int,
    /**
     * Categoría reservada de transferencias entre cuentas.
     * Su dirección no la convierte en ingreso ni egreso.
     */
    val esTransferencia: Boolean = false,
    /** Color fijo en gráficas (`#RRGGBB`). */
    val color: String = "#5B8FA8",
    val creadoEn: String? = null,
    val actualizadoEn: String? = null,
)
