package binary.seals.amc26.ui.passport

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import binary.seals.amc26.R
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.EventType
import binary.seals.amc26.model.Item
import binary.seals.amc26.ui.avatar.ItemPicture
import binary.seals.amc26.ui.avatar.itemArt
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.theme.Outline
import binary.seals.amc26.ui.theme.SurfaceMuted
import binary.seals.amc26.ui.theme.TextSecondary
import dev.piotrprus.particleemitter.CanvasParticleEmitter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private val CardShape = RoundedCornerShape(28.dp)
private val Pill = RoundedCornerShape(999.dp)
private val Ink = Color(0xFF1A1A1A)
private val BADGE_SIZE = 168.dp

/**
 * A tapped badge, as a card over the passport.
 * Earned: it floats over a glowing halo with a confetti burst, and says when and where it was won and what it gave.
 * Locked: grey under a padlock, with the three steps to win it, what the place also gives, and a way to open that place.
 * [event] is the badge's place (null for the any-visit badge, or when earned: where its first stamp was).
 */
@Composable
internal fun BadgeDetailCard(
    progress: BadgeProgress,
    event: Event?,
    prizes: List<Item>,
    onOpenEvent: (Event) -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = LocalSeasonColors.current.secondary
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) }
    var badgeCenter by remember { mutableStateOf<Offset?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)) {
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp, vertical = 48.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        // Springs up from a bit below, slightly small
                        val p = appear.value
                        alpha = p.coerceIn(0f, 1f)
                        scaleX = 0.85f + 0.15f * p
                        scaleY = 0.85f + 0.15f * p
                        translationY = (1f - p) * 60.dp.toPx()
                    }
                    .dropShadow(CardShape, Shadow(radius = 24.dp, color = Color.Black.copy(alpha = 0.18f)))
                    .background(Color.White, CardShape)
                    // Taps on the card stay on the card
                    .clickable(remember { MutableInteractionSource() }, indication = null) {}
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth()) {
                    Hero(progress, accent, Modifier.align(Alignment.Center).onGloballyPositioned { badgeCenter = it.boundsInRoot().center })
                    CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).padding(12.dp))
                }
                Text(
                    progress.badge.title,
                    modifier = Modifier.padding(horizontal = 24.dp),
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = Ink,
                )
                if (progress.badge.tagline.isNotEmpty()) {
                    Text(
                        progress.badge.tagline,
                        modifier = Modifier.padding(top = 4.dp, start = 24.dp, end = 24.dp),
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontStyle = FontStyle.Italic,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
                StatusChip(progress.isEarned, accent, Modifier.padding(top = 12.dp))

                Column(
                    Modifier.fillMaxWidth().padding(start = 20.dp, top = 20.dp, end = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (progress.isEarned) {
                        EarnedFacts(progress, event)
                    } else {
                        HowToWin(progress.badge, event, accent)
                    }
                    prizes.firstOrNull()?.let { Prize(it, won = progress.isEarned, accent = accent) }
                }

                event?.let { place ->
                    val label = if (progress.isEarned) "Revoir l'événement" else "Voir l'événement"
                    val modifier = Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp).fillMaxWidth().height(52.dp)
                    if (progress.isEarned) {
                        OutlinedButton({ onOpenEvent(place) }, modifier, shape = Pill, border = BorderStroke(1.5.dp, accent)) {
                            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = accent)
                        }
                    } else {
                        Button(
                            { onOpenEvent(place) },
                            modifier,
                            shape = Pill,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                        ) { Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
            // An earned badge celebrates every time it's opened: it's a trophy
            if (progress.isEarned) badgeCenter?.let { BadgeConfetti(it) }
        }
    }
}

/** The badge itself: floating and haloed when earned, grey with a padlock when locked. */
@Composable
private fun Hero(progress: BadgeProgress, accent: Color, modifier: Modifier) {
    val float = rememberInfiniteTransition(label = "badgeFloat")
    val bob by float.animateFloat(-4f, 4f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    val tilt by float.animateFloat(-5f, 5f, infiniteRepeatable(tween(2300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "tilt")
    val glow by float.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow")
    val spin by float.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "spin")

    Box(modifier.padding(top = 28.dp, bottom = 16.dp).size(BADGE_SIZE + 56.dp), contentAlignment = Alignment.Center) {
        if (progress.isEarned) {
            // Soft halo plus slowly turning rays, in the season's color
            Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = spin; alpha = glow }) {
                val r = size.minDimension / 2
                drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent), center, r), r)
                repeat(12) { i ->
                    val a = Math.toRadians(i * 30.0)
                    val inner = r * 0.62f
                    drawLine(
                        accent.copy(alpha = 0.25f),
                        center + Offset((cos(a) * inner).toFloat(), (sin(a) * inner).toFloat()),
                        center + Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat()),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            StampBadge(
                progress.badge,
                BADGE_SIZE,
                Modifier.graphicsLayer {
                    translationY = bob.dp.toPx()
                    rotationZ = tilt
                },
            )
        } else {
            // A dashed ring where the badge will sit
            Canvas(Modifier.size(BADGE_SIZE + 24.dp)) {
                drawCircle(
                    Outline,
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                )
            }
            StampBadge(progress.badge, BADGE_SIZE, Modifier.grayscale().alpha(0.45f))
            Box(
                Modifier
                    .size(56.dp)
                    .graphicsLayer { translationY = bob.dp.toPx() / 2 }
                    .dropShadow(CircleShape, Shadow(radius = 10.dp, color = Color.Black.copy(alpha = 0.15f)))
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = "Verrouillé", tint = Ink, modifier = Modifier.size(26.dp))
            }
        }
    }
}

@Composable
private fun StatusChip(earned: Boolean, accent: Color, modifier: Modifier) {
    Row(
        modifier
            .background(if (earned) lerp(Color.White, accent, 0.15f) else SurfaceMuted, Pill)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painterResource(if (earned) R.drawable.ic_lucide_check else R.drawable.ic_lucide_sparkles),
            contentDescription = null,
            tint = if (earned) accent else TextSecondary,
            modifier = Modifier.size(14.dp),
        )
        Text(
            if (earned) "Badge obtenu" else "À débloquer",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (earned) accent else TextSecondary,
        )
    }
}

/** When and where an earned badge was won. */
@Composable
private fun EarnedFacts(progress: BadgeProgress, event: Event?) {
    progress.earnedAt?.let { Fact(R.drawable.ic_lucide_calendar, "Obtenu le", formatEarned(it)) }
    event?.let { Fact(R.drawable.ic_lucide_map_pin, "Tamponné à", it.title) }
}

@Composable
private fun Fact(icon: Int, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
        }
        Column {
            Text(label, fontSize = 12.sp, lineHeight = 15.sp, color = TextSecondary)
            Text(value, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }
    }
}

/** The three steps, numbered, for the badge's place (or any place for the any-visit badge). */
@Composable
private fun HowToWin(badge: PassportBadge, event: Event?, accent: Color) {
    Text("Comment l'obtenir", fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink)
    val go = when {
        event == null -> "Rends-toi dans n'importe quel lieu de l'appli"
        event.type == EventType.EVENT -> "Participe à « ${event.title} »"
        else -> "Rends-toi à « ${event.title} »"
    }
    val steps = listOfNotNull(
        event?.let { "Ajoute-le à tes favoris depuis Découvrir" },
        go + (event?.address?.takeIf { it.isNotBlank() }?.let { "\n$it" } ?: ""),
        "Scanne le code QR sur place pour ton tampon",
    )
    steps.forEachIndexed { i, step ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(30.dp).background(lerp(Color.White, accent, 0.15f), CircleShape), contentAlignment = Alignment.Center) {
                Text("${i + 1}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accent)
            }
            Text(step, fontSize = 14.sp, lineHeight = 18.sp, color = Ink, modifier = Modifier.weight(1f))
        }
    }
    if (badge.anyVisit) {
        Text("N'importe quel tampon compte !", fontSize = 12.sp, color = TextSecondary)
    }
}

/** The avatar item the badge's place gives: in color once won, as a silhouette to tease it before. */
@Composable
private fun Prize(item: Item, won: Boolean, accent: Color) {
    val art = itemArt(item.id) ?: return
    Row(
        Modifier
            .fillMaxWidth()
            .border(1.5.dp, if (won) accent.copy(alpha = 0.4f) else Outline, RoundedCornerShape(14.dp))
            .background(if (won) lerp(Color.White, accent, 0.06f) else Color.White, RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(64.dp).background(Color.White, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            ItemPicture(art, locked = !won, scale = 0.55f)
        }
        Column(Modifier.weight(1f)) {
            Text(if (won) "Récompense gagnée" else "À gagner pour ton avatar", fontSize = 12.sp, lineHeight = 15.sp, color = TextSecondary)
            Text(item.name, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }
        Icon(
            painterResource(R.drawable.ic_lucide_sparkles),
            contentDescription = null,
            tint = if (won) accent else Outline,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun CloseButton(onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .size(36.dp)
            .background(SurfaceMuted, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Close, contentDescription = "Fermer", tint = Ink, modifier = Modifier.size(18.dp))
    }
}

/** One confetti burst from the badge, a beat after the card lands. */
@Composable
private fun BadgeConfetti(center: Offset) {
    var emitting by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(180)
        emitting = true
        delay(EMIT_MILLIS / 2)
        emitting = false
    }
    val dpCenter = with(LocalDensity.current) {
        DpOffset(center.x.toDp(), center.y.toDp())
    }
    val config = rememberConfettiConfig(dpCenter)
    CanvasParticleEmitter(
        modifier = Modifier.fillMaxSize(),
        config = if (emitting) config else config.copy(particlePerSecond = 0),
    )
}

// java.time needs API 26, minSdk is 25
private fun formatEarned(millis: Long): String =
    SimpleDateFormat("EEEE d MMMM 'à' H'h'mm", Locale.CANADA_FRENCH).format(Date(millis)).replaceFirstChar { it.uppercase() }
