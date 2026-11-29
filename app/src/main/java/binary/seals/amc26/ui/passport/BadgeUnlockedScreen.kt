package binary.seals.amc26.ui.passport

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.EventType
import binary.seals.amc26.model.Item
import binary.seals.amc26.ui.avatar.AvatarMascot
import binary.seals.amc26.ui.avatar.itemArt
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.theme.Orange
import binary.seals.amc26.ui.theme.Outline
import binary.seals.amc26.ui.theme.TextSecondary
import dev.piotrprus.particleemitter.CanvasParticleEmitter
import kotlinx.coroutines.delay

/** The Figma's halo behind the badge: orange at a light tint. Other theme colors get the same tint. */
private val Halo = Color(0xFFFFE8D6)
private const val HALO_TINT = 0.16f
private val Pill = RoundedCornerShape(26.dp)

/** How long the mascot takes to fade out once it has danced, before the badge comes in. */
private const val MASCOT_EXIT_MILLIS = 250

/**
 * "Nouveau badge !" page from the Figma, shown full screen when a scan at [event] earns [badge]:
 * the [avatar]'s animal dances once at the bottom of the screen, then the badge pops in over a halo with a confetti
 * burst, with the [prizes] the scan won and two actions.
 */
@Composable
fun BadgeUnlockedScreen(
    badge: PassportBadge,
    event: Event,
    prizes: List<Item>,
    avatar: Avatar,
    onClose: () -> Unit,
    onSeePassport: () -> Unit,
    /** "Porter …": puts the won item on the avatar. */
    onWear: (itemId: String) -> Unit,
) {
    BackHandler(onBack = onClose)
    // The mascot dances first; once it has faded out, the badge, rewards and actions come in
    var danced by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(false) }
    // A tap during the dance jumps straight to the finished screen: no fades, badge pop or confetti
    var skipped by remember { mutableStateOf(false) }
    LaunchedEffect(danced) {
        if (danced && !skipped) {
            delay(MASCOT_EXIT_MILLIS.toLong())
            revealed = true
        }
    }
    val scale = remember { Animatable(0f) }
    val tilt = remember { Animatable(-28f) }
    val ring = remember { Animatable(1f) }
    val shine = remember { Animatable(0f) }
    val context = LocalContext.current
    LaunchedEffect(revealed) {
        if (!revealed) return@LaunchedEffect
        context.vibrateSymphony()
        if (skipped) {
            scale.snapTo(1f)
            tilt.snapTo(0f)
            shine.snapTo(1f)
            return@LaunchedEffect
        }
        // The badge spins in and pops with the confetti and a symphony buzz, lands with a shock ring, then catches the light
        launch { tilt.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
        launch {
            snapshotFlow { scale.value }.first { it >= 0.9f }
            ring.snapTo(0f)
            ring.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
        }
        scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
        shine.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
    }

    // The prizes the avatar editor can show (the event's face, top or object)
    val shown = prizes.mapNotNull { item -> itemArt(item.id)?.let { item to it } }
    val accent = LocalSeasonColors.current.secondary
    val halo = if (accent == Orange) Halo else lerp(Color.White, accent, HALO_TINT)

    var origin by remember { mutableStateOf(Offset.Zero) }
    var badgeCenter by remember { mutableStateOf<Offset?>(null) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.White)
            .onGloballyPositioned { origin = it.positionInRoot() }
            // Skips the dance; afterwards, just keeps taps from reaching the screen underneath
            .clickable(remember { MutableInteractionSource() }, indication = null) {
                if (!revealed) {
                    skipped = true
                    danced = true
                    revealed = true
                }
            },
    ) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
            // Content scrolls on short screens; the buttons below stay pinned so they're always visible
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp)) {
                    IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Fermer", tint = Color.Black)
                    }
                }
                Text(
                    "Nouveau badge !",
                    modifier = Modifier.padding(top = 8.dp),
                    fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, color = accent,
                )
                Text(
                    subtitle(badge, event),
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp),
                    fontSize = 16.sp, lineHeight = 20.sp, color = TextSecondary, textAlign = TextAlign.Center,
                )

                // Halo, badge, mascot and the badge's name, positioned as in the 412dp-wide Figma frame
                AnimatedVisibility(revealed, enter = if (skipped) EnterTransition.None else fadeIn()) {
                    Box(Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.size(320.dp).clip(CircleShape).background(halo)) {
                            Sunburst(accent.copy(alpha = 0.09f), Modifier.fillMaxSize())
                        }
                        ShockRing(accent, { ring.value }, Modifier.size(320.dp))
                        // Measured before graphicsLayer, so the burst starts from the badge's final center, not its scaled-down bounds
                        Box(
                            Modifier
                                .offset(y = 26.dp)
                                .onGloballyPositioned { badgeCenter = it.boundsInRoot().center }
                                .graphicsLayer { scaleX = scale.value; scaleY = scale.value; rotationZ = tilt.value }
                                .shine { shine.value },
                        ) {
                            StampBadge(badge, 232.dp, perforation = halo)
                        }
                        // The user's own avatar (animal, face and clothes) cheering next to the badge
                        AvatarMascot(avatar.animal, avatar, Modifier.offset(x = 124.dp, y = 168.dp).size(124.dp))
                        Column(Modifier.padding(start = 16.dp, top = 270.dp, end = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(badge.title, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            Text(badge.tagline, fontSize = 14.sp, lineHeight = 17.sp, color = TextSecondary, textAlign = TextAlign.Center)
                        }
                    }
                }

                AnimatedVisibility(revealed && shown.isNotEmpty(), enter = if (skipped) EnterTransition.None else fadeIn() + slideInVertically { it / 4 }) {
                    Column {
                        Text(
                            "Tu débloques",
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 22.dp, end = 16.dp),
                            fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, top = 11.dp, end = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            shown.take(2).forEach { (item, art) -> RewardTile(item.name, art.color, Modifier.weight(1f)) }
                            // A single reward keeps the Figma's half-width tile instead of stretching
                            if (shown.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            AnimatedVisibility(revealed, enter = if (skipped) EnterTransition.None else fadeIn() + slideInVertically { it / 2 }) {
                Column(
                    Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val wearable = shown.firstOrNull { (_, art) -> art.wearLabel != null }
                    if (wearable != null) {
                        val (item, art) = wearable
                        ActionButton("Porter ${art.wearLabel}", filled = true, onClick = { onWear(item.id) })
                        ActionButton("Voir mon passeport", filled = false, onClick = onSeePassport)
                    } else {
                        ActionButton("Voir mon passeport", filled = true, onClick = onSeePassport)
                    }
                }
            }
        }

        // The mascot at the bottom of the screen, where the actions will be, gone once it has danced
        AnimatedVisibility(
            visible = !danced,
            modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.systemBars).padding(bottom = 24.dp),
            exit = if (skipped) ExitTransition.None else fadeOut(tween(MASCOT_EXIT_MILLIS)) + scaleOut(tween(MASCOT_EXIT_MILLIS), targetScale = 0.6f, transformOrigin = TransformOrigin(0.5f, 1f)),
        ) {
            DancingMascot(avatar.animal, onFinished = { danced = true }, modifier = Modifier.width(160.dp))
        }
        // At the very bottom, under the dancing mascot
        AnimatedVisibility(
            visible = !danced,
            modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.systemBars).padding(bottom = 4.dp),
            exit = if (skipped) ExitTransition.None else fadeOut(tween(MASCOT_EXIT_MILLIS)),
        ) {
            Text("Touche l'écran pour passer", fontSize = 14.sp, lineHeight = 17.sp, color = TextSecondary)
        }

        if (!skipped) badgeCenter?.let {
            Confetti(it - origin)
            // A second, later burst, so the celebration doesn't end the moment the badge has landed
            Confetti(it - origin, startDelay = 700)
        }
    }
}

/** Soft rays turning slowly behind the badge, as light through the halo. Clip it to the halo's circle. */
@Composable
private fun Sunburst(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "sunburst")
    val angle by transition.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(28_000, easing = LinearEasing)),
        label = "sunburst-angle",
    )
    Canvas(modifier) {
        val r = size.maxDimension // long enough to reach the halo's edge from its center at any angle
        rotate(angle) {
            repeat(12) { i ->
                drawArc(
                    color,
                    startAngle = i * 30f,
                    sweepAngle = 13f,
                    useCenter = true,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(2 * r, 2 * r),
                )
            }
        }
    }
}

/** A ring in the season colour spreading out from where the badge lands ([progress] 0 → 1), then gone. */
@Composable
private fun ShockRing(color: Color, progress: () -> Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val p = progress()
        if (p >= 0.999f) return@Canvas
        // The badge's center in the 320dp frame: 26dp down, 232dp wide
        val c = Offset(size.width / 2, (26 + 116).dp.toPx())
        drawCircle(
            color.copy(alpha = 0.5f * (1f - p)),
            radius = 116.dp.toPx() * (1f + 0.55f * p),
            center = c,
            style = Stroke(width = (4f * (1f - p) + 0.5f).dp.toPx()),
        )
    }
}

/** A band of light crossing the badge once, left to right, as [progress] goes 0 → 1. Clipped to the badge's disc. */
private fun Modifier.shine(progress: () -> Float): Modifier = drawWithContent {
    drawContent()
    val p = progress()
    if (p <= 0.001f || p >= 0.999f) return@drawWithContent
    val x = -size.width * 0.6f + p * size.width * 2.2f
    val disc = Path().apply { addOval(Rect(center, size.minDimension / 2)) }
    clipPath(disc) {
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                start = Offset(x - 70.dp.toPx(), 0f),
                end = Offset(x + 40.dp.toPx(), size.height),
            ),
        )
    }
}

private fun subtitle(badge: PassportBadge, event: Event): String = when {
    badge.anyVisit -> "Tu as participé au ${badge.title}"
    event.type == EventType.EVENT -> "Tu as participé à ${event.title}"
    else -> "Tu as visité ${event.title}"
}

@Composable
private fun RewardTile(name: String, @DrawableRes art: Int, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(Color.White, RoundedCornerShape(12.dp))
                .border(1.dp, Outline, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(art), contentDescription = null, modifier = Modifier.fillMaxSize().padding(8.dp))
        }
        Text(name, fontSize = 14.sp, lineHeight = 17.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ActionButton(label: String, filled: Boolean, onClick: () -> Unit) {
    val color = LocalSeasonColors.current.secondary
    val modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(52.dp)
    val text: @Composable () -> Unit = { Text(label, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold) }
    if (filled) {
        Button(onClick, modifier, shape = Pill, colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White)) { text() }
    } else {
        OutlinedButton(onClick, modifier, shape = Pill, border = BorderStroke(1.5.dp, color), colors = ButtonDefaults.outlinedButtonColors(contentColor = color)) { text() }
    }
}

/** One confetti burst from [center] (px, relative to the screen). */
@Composable
private fun Confetti(center: Offset, startDelay: Long = 0) {
    var emitting by remember { mutableStateOf(startDelay == 0L) }
    LaunchedEffect(Unit) {
        delay(startDelay)
        emitting = true
        delay(EMIT_MILLIS)
        emitting = false
    }
    val dpCenter = with(LocalDensity.current) { DpOffset(center.x.toDp(), center.y.toDp()) }
    val config = rememberConfettiConfig(dpCenter)
    CanvasParticleEmitter(
        modifier = Modifier.fillMaxSize(),
        config = if (emitting) config else config.copy(particlePerSecond = 0),
    )
}
