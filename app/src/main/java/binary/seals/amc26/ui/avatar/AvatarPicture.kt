package binary.seals.amc26.ui.avatar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Slot

private val SceneBlue = Color(0x99A8D7F7) // rgba(168, 215, 247, 0.6)

/** Slots drawn on the mascot, bottom layer first. */
private val WORN_ORDER = listOf(Slot.ACCESSORY, Slot.TOP, Slot.HAT)

/** The animal in the pose of the equipped face, wearing the equipped items that have an on-avatar drawing. */
@Composable
fun AvatarMascot(
    animal: String,
    avatar: Avatar,
    modifier: Modifier = Modifier,
) {
    val expression = avatar.equipped[Slot.FACE]?.let { itemArt(it)?.expression }
    val worn = WORN_ORDER.mapNotNull { slot -> avatar.equipped[slot]?.let { itemArt(it) } }
    Box(modifier) {
        Image(
            painter = painterResource(avatarArt(animal, expression)),
            contentDescription = animal,
            modifier = Modifier.fillMaxSize(),
        )
        // Each piece is fitted to the body (tools/avatar/make_worn_clothes.py); skates go under a long coat's hem
        worn.filterNot { it.behind }.mapNotNull { it.wornOn(animal) }.forEach { art ->
            Image(painter = painterResource(art), contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        // Carried items (the umbrella) go last, in front of the top
        worn.filter { it.behind }.mapNotNull { it.wornOn(animal) }.forEach { art ->
            Image(painter = painterResource(art), contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    }
}

/** The equipped theme's scene, or the Figma's light blue when no theme is equipped. */
@Composable
fun ThemeBackground(themeId: String?, modifier: Modifier) {
    val background = themeId?.let { itemArt(it)?.background }
    if (background != null) {
        Image(
            painter = painterResource(background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter, // keeps the ground and corner decorations in view
            modifier = modifier,
        )
    } else {
        Box(modifier.background(SceneBlue))
    }
}
