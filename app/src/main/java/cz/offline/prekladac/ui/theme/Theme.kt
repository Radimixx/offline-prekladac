package cz.offline.prekladac.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Hnědé Material 3 téma MaBri s černým textem.
 * Záměrně nepoužívá dynamické barvy podle tapety ani tmavý režim,
 * aby aplikace vypadala vždy stejně.
 */
@Composable
fun OfflinePrekladacTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BrownColors,
        typography = AppTypography,
        content = content
    )
}
