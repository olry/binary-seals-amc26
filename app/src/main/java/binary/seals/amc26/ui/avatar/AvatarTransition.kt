package binary.seals.amc26.ui.avatar

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The passport ⇄ Personnaliser hand-off: the passport's avatar card grows into the editor's scene and the mascot
 * flies to the carousel's center. Both screens read the scopes from here, so they keep their own signatures and
 * show up as usual (no animation) anywhere else.
 */
private val LocalSharedScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
private val LocalSwapScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/** Puts [content] (one side of the passport ⇄ editor swap) in the shared avatar transition. */
@Composable
fun AvatarTransition(
    sharedScope: SharedTransitionScope,
    swapScope: AnimatedVisibilityScope,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSharedScope provides sharedScope, LocalSwapScope provides swapScope, content = content)
}

/** The same springy curve for every shared piece, so the scene and the mascot land together. */
@OptIn(ExperimentalSharedTransitionApi::class)
private val SwapBounds = BoundsTransform { _: Rect, _: Rect ->
    spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = Rect.VisibilityThreshold)
}

/** The theme scene behind the avatar: a rounded card in the passport, the editor's full-width header. */
@Composable
fun Modifier.sharedAvatarScene(corner: Dp = 0.dp): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val swap = LocalSwapScope.current ?: return this
    return with(shared) {
        this@sharedAvatarScene.sharedBounds(
            rememberSharedContentState("avatar-scene"),
            swap,
            enter = EnterTransition.None,
            exit = ExitTransition.None,
            boundsTransform = SwapBounds,
            // Scaled, not re-laid out each frame: remeasuring moved the carousel's pages every frame (its padding
            // follows the width) while the mascot flew on its own, which made the opening jitter
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(corner)),
        )
    }
}

/** The dressed-up mascot itself. */
@Composable
fun Modifier.sharedAvatarMascot(): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val swap = LocalSwapScope.current ?: return this
    return with(shared) {
        this@sharedAvatarMascot.sharedElement(rememberSharedContentState("avatar-mascot"), swap, boundsTransform = SwapBounds)
    }
}

/** Everything that isn't shared (badges, wardrobe) slides in from below and fades, a beat behind the avatar. */
@Composable
fun Modifier.swapSlideUp(): Modifier {
    val swap = LocalSwapScope.current ?: return this
    return with(swap) {
        this@swapSlideUp.animateEnterExit(
            enter = slideInVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)) { it / 3 } +
                fadeIn(spring(stiffness = Spring.StiffnessLow)),
            exit = slideOutVertically(spring(stiffness = Spring.StiffnessMedium)) { it / 4 } +
                fadeOut(spring(stiffness = Spring.StiffnessMedium)),
        )
    }
}
