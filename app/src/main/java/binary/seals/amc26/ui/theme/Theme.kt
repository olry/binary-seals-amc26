package binary.seals.amc26.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/**
 * The app's one colour scheme, built from the design system colours in Color.kt.
 *
 * Enforced on every phone: no Material You (wallpaper) colours, and always light until a dark design exists.
 * To brand the app differently (white-labeling), swap this scheme.
 */
private val AppColorScheme = lightColorScheme(
    primary = Orange,
    onPrimary = Color.White,
    primaryContainer = Orange,
    onPrimaryContainer = Color.White,
    secondary = TextSecondary,
    onSecondary = Color.White,
    secondaryContainer = OrangeTint,
    onSecondaryContainer = Color.Black,
    tertiary = TagBlue,
    onTertiary = Color.Black,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = SurfaceMuted,
    outline = Outline,
    outlineVariant = Outline,
    error = HeartRed,
    onError = Color.White,
)

/** The app theme, with [seasonColors] from the avatar's season theme for the screens that follow it. */
@Composable
fun AMC26Theme(seasonColors: SeasonColors = SeasonColors(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSeasonColors provides seasonColors) {
        MaterialTheme(
            colorScheme = AppColorScheme,
            typography = Typography,
            content = content,
        )
    }
}
