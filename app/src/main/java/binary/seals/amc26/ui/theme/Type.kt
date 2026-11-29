package binary.seals.amc26.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import binary.seals.amc26.R

/**
 * Instrument Sans, the Figma typeface (SIL Open Font License, see assets/licenses/InstrumentSans-OFL.txt).
 * Bundled as static Regular (400) and SemiBold (600): the only weights the design uses, and static fonts
 * render the right weight on every Android version.
 */
val InstrumentSans = FontFamily(
    Font(R.font.instrument_sans_regular, FontWeight.Normal),
    Font(R.font.instrument_sans_semibold, FontWeight.SemiBold),
)

/** Material's default text styles, all in Instrument Sans, so screens using MaterialTheme.typography match Figma too. */
val Typography: Typography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = InstrumentSans),
        displayMedium = displayMedium.copy(fontFamily = InstrumentSans),
        displaySmall = displaySmall.copy(fontFamily = InstrumentSans),
        headlineLarge = headlineLarge.copy(fontFamily = InstrumentSans),
        headlineMedium = headlineMedium.copy(fontFamily = InstrumentSans),
        headlineSmall = headlineSmall.copy(fontFamily = InstrumentSans),
        titleLarge = titleLarge.copy(fontFamily = InstrumentSans),
        titleMedium = titleMedium.copy(fontFamily = InstrumentSans),
        titleSmall = titleSmall.copy(fontFamily = InstrumentSans),
        bodyLarge = bodyLarge.copy(fontFamily = InstrumentSans),
        bodyMedium = bodyMedium.copy(fontFamily = InstrumentSans),
        bodySmall = bodySmall.copy(fontFamily = InstrumentSans),
        labelLarge = labelLarge.copy(fontFamily = InstrumentSans),
        labelMedium = labelMedium.copy(fontFamily = InstrumentSans),
        labelSmall = labelSmall.copy(fontFamily = InstrumentSans),
    )
}
