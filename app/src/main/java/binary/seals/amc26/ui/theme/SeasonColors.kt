package binary.seals.amc26.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/** Which decor the seasonal header band draws (Figma "en-tete-saison", theme/decor booleans). */
enum class SeasonDecor { AUTOMNE, HIVER, PRINTEMPS, ETE, MARQUE }

/**
 * The Figma Tokens mode: colors the theme equipped on the avatar (Personnalisation > Thème) gives the rest of the app.
 * Without a theme everything stays orange with the autumn decor.
 */
data class SeasonColors(
    /** color/brand/strong: the event page's "Scanner le QR code" button, seals, scanner frame. */
    val accent: Color = Orange,
    /**
     * color/brand/strong as well: selected Découvrir and Favoris filters, the new badge screen's buttons, the selected
     * bottom bar tab, and in Personnalisation the Terminé button, carousel dots, selected tab and equipped item's outline.
     */
    val secondary: Color = Orange,
    /** color/surface/neutral: unselected filter chips, photo placeholders, the cards waiting in the Découvrir stack. */
    val surface: Color = SurfaceMuted,
    val decor: SeasonDecor = SeasonDecor.AUTOMNE,
) {
    /** The header band's sky: brand/strong at 10 %, so dark text on it stays ≥ 15:1. */
    val sky: Color get() = secondary.copy(alpha = 0.1f)
}

val LocalSeasonColors = compositionLocalOf { SeasonColors() }
