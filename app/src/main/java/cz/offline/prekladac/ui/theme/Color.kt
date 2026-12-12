package cz.offline.prekladac.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val FavoriteStar = Color(0xFFFFC107)

private val Black = Color(0xFF000000)

/**
 * Hnědé téma MaBri – pozadí v různých odstínech hnědé, veškerý text černý.
 * Používá se ve světlém i tmavém režimu systému.
 */
val BrownColors = lightColorScheme(
    // Akcentní barvy (tlačítka, aktivní prvky)
    primary = Color(0xFFA47148),
    onPrimary = Black,
    primaryContainer = Color(0xFFB88A5E),      // karta s překladem
    onPrimaryContainer = Black,
    inversePrimary = Color(0xFF5D3A1A),

    secondary = Color(0xFF8C6A4A),
    onSecondary = Black,
    secondaryContainer = Color(0xFFC8A27C),    // vybraná položka, info karta, aktivní záložka
    onSecondaryContainer = Black,

    tertiary = Color(0xFF6E4524),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBF9A6E),     // upozornění na chybějící balíček
    onTertiaryContainer = Black,

    error = Color(0xFF8B1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFE6B8A8),
    onErrorContainer = Black,

    // Pozadí a plochy – odstíny hnědé
    background = Color(0xFFD7C4A8),
    onBackground = Black,
    surface = Color(0xFFD7C4A8),
    onSurface = Black,
    surfaceVariant = Color(0xFFC9B08F),
    onSurfaceVariant = Color(0xFF241A10),
    surfaceTint = Color(0xFFA47148),
    inverseSurface = Color(0xFF3E2C1C),
    inverseOnSurface = Color(0xFFF2E6D6),

    surfaceDim = Color(0xFFC4AE90),
    surfaceBright = Color(0xFFE6D7C2),
    surfaceContainerLowest = Color(0xFFEADDCB),
    surfaceContainerLow = Color(0xFFE3D3BC),   // karty, spodní panel
    surfaceContainer = Color(0xFFCDB696),      // spodní navigace
    surfaceContainerHigh = Color(0xFFC6AD8B),
    surfaceContainerHighest = Color(0xFFBDA280),

    outline = Color(0xFF6B4F35),
    outlineVariant = Color(0xFFA88B6A),
    scrim = Black
)
