package com.bogarabbad.finapp.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val Grafito = Color(0xFF0E0F12)
val Carbon = Color(0xFF15171C)
val Pizarra = Color(0xFF2A2F38)
val Acero = Color(0xFF6B7385)
val Niebla = Color(0xFFE9EDF2)
val Blanco = Color(0xFFFFFFFF)
val AzulOsnova = Color(0xFF00C2F0)
val AzulOsnovaProfundo = Color(0xFF0096C7)
val LimaSenal = Color(0xFFB8F34A)
val Ambar = Color(0xFFFFB020)
val Coral = Color(0xFFFF5A4E)

/** Grafito mezclado hacia Carbón. Sigue en la familia de neutros. */
private val CapaOscuraBaja = Color(0xFF12141A)

/** Carbón mezclado hacia Pizarra. */
private val CapaOscuraAlta = Color(0xFF1C2129)

/** Blanco mezclado hacia Niebla. */
private val CapaClaraBaja = Color(0xFFF4F7FA)

/** Niebla mezclada hacia Acero, solo un paso. */
private val CapaClaraAlta = Color(0xFFD5DCE4)

internal val DarkOsnovaScheme = darkColorScheme(
    primary = AzulOsnova,
    onPrimary = Grafito,
    primaryContainer = Pizarra,
    onPrimaryContainer = AzulOsnova,
    secondary = Acero,
    onSecondary = Blanco,
    secondaryContainer = CapaOscuraAlta,
    onSecondaryContainer = Niebla,
    tertiary = Acero,
    onTertiary = Blanco,
    tertiaryContainer = Pizarra,
    onTertiaryContainer = Niebla,
    background = Grafito,
    onBackground = Blanco,
    surface = Carbon,
    onSurface = Blanco,
    surfaceVariant = Pizarra,
    onSurfaceVariant = Niebla,
    surfaceTint = Color.Transparent,
    outline = Acero,
    outlineVariant = Pizarra,
    scrim = Grafito,
    inverseSurface = Niebla,
    inverseOnSurface = Carbon,
    inversePrimary = AzulOsnovaProfundo,
    surfaceBright = Pizarra,
    surfaceDim = Grafito,
    surfaceContainerLowest = Grafito,
    surfaceContainerLow = CapaOscuraBaja,
    surfaceContainer = Carbon,
    surfaceContainerHigh = CapaOscuraAlta,
    surfaceContainerHighest = Pizarra,
    error = Coral,
    onError = Grafito,
    errorContainer = CapaOscuraAlta,
    onErrorContainer = Coral,
)

internal val LightOsnovaScheme = lightColorScheme(
    primary = AzulOsnovaProfundo,
    onPrimary = Blanco,
    primaryContainer = Niebla,
    onPrimaryContainer = Carbon,
    secondary = Acero,
    onSecondary = Blanco,
    secondaryContainer = Niebla,
    onSecondaryContainer = Carbon,
    tertiary = Acero,
    onTertiary = Blanco,
    tertiaryContainer = CapaClaraAlta,
    onTertiaryContainer = Carbon,
    background = Niebla,
    onBackground = Carbon,
    surface = Blanco,
    onSurface = Carbon,
    surfaceVariant = Niebla,
    onSurfaceVariant = Acero,
    surfaceTint = Color.Transparent,
    outline = Acero,
    outlineVariant = CapaClaraAlta,
    scrim = Grafito,
    inverseSurface = Carbon,
    inverseOnSurface = Niebla,
    inversePrimary = AzulOsnova,
    surfaceBright = Blanco,
    surfaceDim = Niebla,
    surfaceContainerLowest = Blanco,
    surfaceContainerLow = CapaClaraBaja,
    surfaceContainer = CapaClaraBaja,
    surfaceContainerHigh = Blanco,
    surfaceContainerHighest = Niebla,
    error = Coral,
    onError = Grafito,
    errorContainer = Niebla,
    onErrorContainer = Coral,
)

@Immutable
data class OsnovaStatusColors(
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val onWarning: Color,
)

val LocalOsnovaStatusColors = staticCompositionLocalOf {
    OsnovaStatusColors(
        success = LimaSenal,
        onSuccess = Grafito,
        warning = Ambar,
        onWarning = Grafito,
    )
}
