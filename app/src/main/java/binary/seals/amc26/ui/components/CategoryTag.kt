package binary.seals.amc26.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.R
import binary.seals.amc26.model.Category
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.EventType
import binary.seals.amc26.ui.theme.SurfaceMuted
import binary.seals.amc26.ui.theme.TagBlue
import binary.seals.amc26.ui.theme.TagGreen
import binary.seals.amc26.ui.theme.TagPink
import binary.seals.amc26.ui.theme.TagYellow

/** The Figma "tag-evenement" look per category: the same label, icon and pastel as the Découvrir filter chips. */
val Category.label: String
    get() = when (this) {
        Category.MUSIQUE -> "Musique"
        Category.SPORT -> "Sport"
        Category.CULTURE -> "Culture"
        Category.GASTRONOMIE -> "Gastronomie"
    }

@get:DrawableRes
val Category.icon: Int
    get() = when (this) {
        Category.MUSIQUE -> R.drawable.ic_lucide_music
        Category.SPORT -> R.drawable.ic_lucide_bike
        Category.CULTURE -> R.drawable.ic_lucide_landmark
        Category.GASTRONOMIE -> R.drawable.ic_lucide_utensils
    }

val Category.tagColor: Color
    get() = when (this) {
        Category.MUSIQUE -> TagBlue
        Category.SPORT -> TagGreen
        Category.CULTURE -> TagPink
        Category.GASTRONOMIE -> TagYellow
    }

/** What a sticker says and shows: an event's categories, or its type when it has none (grey). */
data class StickerSpec(val label: String, @param:DrawableRes val icon: Int, val color: Color)

fun Category.sticker() = StickerSpec(label, icon, tagColor)

fun EventType.sticker() = when (this) {
    EventType.EVENT -> StickerSpec("Événement", R.drawable.ic_lucide_calendar, SurfaceMuted)
    EventType.PLACE -> StickerSpec("Lieu", R.drawable.ic_lucide_map_pin, SurfaceMuted)
    EventType.RESTAURANT -> StickerSpec("Restaurant", R.drawable.ic_lucide_utensils, SurfaceMuted)
}

/** An event's stickers: one per category, in the order of events.json; its type if it has none. */
fun Event.stickers(max: Int = Int.MAX_VALUE): List<StickerSpec> =
    categories.take(max).map { it.sticker() }.ifEmpty { listOf(type.sticker()) }

/**
 * A category sticker: the category's icon and name on its pastel, as on the Découvrir filter chips, so a museum reads
 * "Culture" everywhere instead of "Lieu". [onPhoto] adds a thin white rim so it stands out of any picture.
 */
@Composable
fun CategoryTag(
    spec: StickerSpec,
    modifier: Modifier = Modifier,
    color: Color = spec.color,
    onPhoto: Boolean = false,
) {
    Row(
        modifier
            .height(24.dp)
            .then(if (onPhoto) Modifier.border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape) else Modifier)
            .background(color, CircleShape)
            .padding(start = 8.dp, end = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(spec.icon), contentDescription = null, tint = Color(0xFF1A1A1A), modifier = Modifier.size(12.dp))
        Text(
            spec.label,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1A1A1A),
            maxLines = 1,
        )
    }
}
