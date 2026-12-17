package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.ui.graphics.Color

/** Color por defecto de categorías nuevas o sin COLOR en BD. */
const val CATEGORIA_COLOR_DEFAULT = "#5B8FA8"

/** Paleta fija para elegir al crear/editar una categoría. */
val CategoriaColorPalette: List<String> = listOf(
    CATEGORIA_COLOR_DEFAULT,
    "#00C2F0",
    "#0096C7",
    "#B8F34A",
    "#FFB020",
    "#FF5A4E",
    "#6B7385",
    "#2A2F38",
    "#8F6BB3",
    "#3D9B8F",
)

fun normalizeCategoriaColor(raw: String?): String {
    val value = raw?.trim().orEmpty()
    if (value.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
        return "#${value.drop(1).uppercase()}"
    }
    return CATEGORIA_COLOR_DEFAULT
}

fun parseCategoriaColor(raw: String?): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(normalizeCategoriaColor(raw)))
    }.getOrElse {
        Color(0xFF5B8FA8)
    }
}
