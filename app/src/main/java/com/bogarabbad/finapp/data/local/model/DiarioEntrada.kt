package com.bogarabbad.finapp.data.local.model

/**
 * Entrada del diario de ánimo (dominio personal).
 * Solo texto y momento de registro; sin vínculo a cuentas ni movimientos.
 */
data class DiarioEntrada(
    val id: Long = 0,
    val usuarioId: Long = 0,
    val texto: String,
    val creadoEn: String? = null,
)

data class NuevaDiarioEntrada(
    val texto: String,
)
