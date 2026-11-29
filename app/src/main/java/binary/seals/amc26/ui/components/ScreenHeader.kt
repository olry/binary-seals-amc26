package binary.seals.amc26.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.ui.theme.InstrumentSans
import binary.seals.amc26.ui.theme.TextSecondary

/**
 * The header every page shares: a title (Figma Titre 1) with an optional subtitle, 64dp tall with 16dp margins, so
 * titles sit at the same place on each page. [navigation] (a close button) goes before the title and [action] at the
 * end; both are 48dp icon buttons, inset so their icons line up with the 16dp margin.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigation: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            // A 48dp icon button already pads its icon by 12dp
            .padding(start = if (navigation != null) 4.dp else 16.dp, end = if (action != null) 4.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navigation?.invoke()
        Column(
            Modifier
                .weight(1f)
                .padding(start = if (navigation != null) 4.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, style = TitleStyle)
            subtitle?.let { Text(it, style = SubtitleStyle) }
        }
        action?.invoke()
    }
}

/** Figma Titre 1. */
private val TitleStyle = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp, color = Color.Black)

/** Figma Corps 3. */
private val SubtitleStyle = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 17.sp, color = TextSecondary)
