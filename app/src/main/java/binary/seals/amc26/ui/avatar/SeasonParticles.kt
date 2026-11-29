package binary.seals.amc26.ui.avatar

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import binary.seals.amc26.ui.theme.SeasonDecor
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * The season's weather over the avatar scene: leaves falling in autumn, snow in winter, petals and birds in spring,
 * the sun blazing and birds gliding in summer, soft brand-coloured motes for a white-label brand.
 * Pure function of time: each particle's place is computed from the clock and its seed, so a frame costs no allocation
 * and nothing drifts if frames are dropped. Decorative, lets touches through.
 */
@Composable
fun SeasonParticles(themeId: String?, modifier: Modifier = Modifier) {
    val decor = themeId?.let { itemArt(it)?.decor } ?: return
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(decor) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { time = (it - start) / 1_000_000_000f }
    }
    val seeds = remember(decor) { Random(decor.ordinal + 7).let { r -> List(48) { Seed(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()) } } }
    Canvas(modifier) {
        val t = time
        when (decor) {
            SeasonDecor.AUTOMNE -> leaves(t, seeds)
            SeasonDecor.HIVER -> snow(t, seeds)
            SeasonDecor.PRINTEMPS -> { petals(t, seeds); birds(t, seeds.take(2), Color(0xFF6E9FC9)) }
            SeasonDecor.ETE -> { sunshine(t); motes(t, seeds.take(10), Color(0xFFFFF3B0)); birds(t, seeds.take(3), Color(0xFF5B87A8)) }
            SeasonDecor.MARQUE -> bokeh(t, seeds, Color(0xFF5B6CB8))
        }
    }
}

/** Four random numbers in 0..1 per particle: start column, phase, size, speed. */
private class Seed(val x: Float, val phase: Float, val size: Float, val speed: Float)

private val Leaf = listOf(Color(0xFFE0663A), Color(0xFFC9502C), Color(0xFFF0A040), Color(0xFFF2C48D), Color(0xFFD98A4E))

/** Where a particle falling at [speed] (fractions of the height per second) is now, wrapping from bottom to top. */
private fun fallY(t: Float, seed: Seed, speed: Float, h: Float): Float {
    val span = h * 1.3f
    return ((seed.phase * span + t * speed * h) % span) - h * 0.15f
}

private fun DrawScope.leaves(t: Float, seeds: List<Seed>) {
    val w = size.width
    val h = size.height
    seeds.take(16).forEachIndexed { i, s ->
        val speed = 0.09f + 0.08f * s.speed
        val y = fallY(t, s, speed, h)
        val sway = sin(t * (0.9f + s.speed) + s.phase * 6.28f)
        val x = (s.x * w + sway * 22.dp.toPx() + t * 6.dp.toPx()) % (w + 30.dp.toPx()) - 15.dp.toPx()
        val len = (7 + 6 * s.size).dp.toPx()
        val tumble = t * (120f + 90f * s.speed) * (if (i % 2 == 0) 1 else -1) + s.phase * 360f
        // a leaf: two arcs meeting at the tips, squashed as it tumbles so it looks like it turns in 3D
        withTransform({ translate(x, y); rotate(tumble, Offset.Zero); scale(1f, 0.55f + 0.45f * abs(cos(t * 2.3f + s.phase * 6f)), Offset.Zero) }) {
            val path = Path().apply {
                moveTo(-len, 0f)
                quadraticTo(0f, -len * 0.7f, len, 0f)
                quadraticTo(0f, len * 0.7f, -len, 0f)
                close()
            }
            drawPath(path, Leaf[i % Leaf.size].copy(alpha = 0.92f))
            drawLine(Color(0x66703A1E), Offset(-len * 0.8f, 0f), Offset(len * 0.8f, 0f), 1.dp.toPx())
        }
    }
}

private fun DrawScope.snow(t: Float, seeds: List<Seed>) {
    val w = size.width
    val h = size.height
    seeds.forEachIndexed { i, s ->
        val far = i % 3 == 0 // smaller, slower, fainter flakes read as further away
        val speed = (if (far) 0.05f else 0.1f) + 0.06f * s.speed
        val y = fallY(t, s, speed, h)
        val x = (s.x * w + sin(t * (0.6f + s.speed * 0.8f) + s.phase * 6.28f) * 14.dp.toPx() + w) % w
        val r = (if (far) 1.2f + 1.2f * s.size else 2.2f + 2.2f * s.size).dp.toPx()
        drawCircle(Color.White.copy(alpha = if (far) 0.55f else 0.9f), r, Offset(x, y))
        if (!far && s.size > 0.7f) {
            // the big flakes get a soft halo
            drawCircle(Color.White.copy(alpha = 0.25f), r * 2.2f, Offset(x, y))
        }
    }
}

private fun DrawScope.petals(t: Float, seeds: List<Seed>) {
    val w = size.width
    val h = size.height
    seeds.take(18).forEachIndexed { i, s ->
        val speed = 0.07f + 0.07f * s.speed
        val y = fallY(t, s, speed, h)
        val x = (s.x * w + sin(t * (1.1f + s.speed) + s.phase * 6.28f) * 18.dp.toPx() + t * 14.dp.toPx() + w) % w
        val r = (3f + 2.5f * s.size).dp.toPx()
        val color = if (i % 4 == 0) Color.White else Color(0xFFF7A8C4)
        val flutter = t * (160f + 100f * s.speed) + s.phase * 360f
        rotate(flutter, Offset(x, y)) {
            drawOval(color.copy(alpha = 0.9f), Offset(x - r, y - r * 0.6f), Size(r * 2, r * 1.2f))
        }
    }
}

/** Birds gliding across the top third, flapping, each on its own lane and pace. */
private fun DrawScope.birds(t: Float, seeds: List<Seed>, color: Color) {
    val w = size.width
    val h = size.height
    seeds.forEachIndexed { i, s ->
        val span = w + 80.dp.toPx()
        val x = ((s.phase * span + t * (26f + 14f * s.speed).dp.toPx()) % span) - 40.dp.toPx()
        val y = h * (0.12f + 0.22f * s.x) + sin(t * 1.3f + i) * 4.dp.toPx()
        val wing = (7f + 3f * s.size).dp.toPx()
        val flap = sin(t * (7f + 3f * s.speed) + s.phase * 6f) * wing * 0.55f
        val path = Path().apply {
            moveTo(x - wing, y - flap * 0.3f)
            quadraticTo(x - wing / 2, y - flap, x, y)
            quadraticTo(x + wing / 2, y - flap, x + wing, y - flap * 0.3f)
        }
        drawPath(path, color, style = Stroke(1.6f.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** The sun in the top-right corner: a warm glow that breathes, with slow turning rays. */
private fun DrawScope.sunshine(t: Float) {
    val c = Offset(size.width * 0.86f, size.height * 0.16f)
    val sun = Color(0xFFF5C542)
    val pulse = 1f + 0.06f * sin(t * 1.6f)
    val reach = size.maxDimension * 1.2f
    rotate(t * 6f, c) {
        repeat(10) { i ->
            val a = i * 36f
            val path = Path().apply {
                moveTo(c.x, c.y)
                val a0 = Math.toRadians((a - 7).toDouble())
                val a1 = Math.toRadians((a + 7).toDouble())
                lineTo(c.x + cos(a0).toFloat() * reach, c.y + sin(a0).toFloat() * reach)
                lineTo(c.x + cos(a1).toFloat() * reach, c.y + sin(a1).toFloat() * reach)
                close()
            }
            drawPath(path, Brush.radialGradient(listOf(sun.copy(alpha = 0.22f), sun.copy(alpha = 0f)), c, reach * 0.9f))
        }
    }
    drawCircle(Brush.radialGradient(listOf(sun.copy(alpha = 0.55f), sun.copy(alpha = 0f)), c, 64.dp.toPx() * pulse), 64.dp.toPx() * pulse, c)
    drawCircle(Color(0xFFFFE08A), 18.dp.toPx() * pulse, c)
    drawCircle(Color.White.copy(alpha = 0.6f), 9.dp.toPx() * pulse, c - Offset(4.dp.toPx(), 4.dp.toPx()))
}

/** Light motes drifting up through the air, twinkling. */
private fun DrawScope.motes(t: Float, seeds: List<Seed>, color: Color) {
    val w = size.width
    val h = size.height
    seeds.forEach { s ->
        val span = h * 1.2f
        val y = h * 1.1f - ((s.phase * span + t * (0.04f + 0.04f * s.speed) * h) % span)
        val x = (s.x * w + sin(t * 0.8f + s.phase * 6.28f) * 10.dp.toPx() + w) % w
        val twinkle = 0.35f + 0.45f * (0.5f + 0.5f * sin(t * (2f + 3f * s.speed) + s.phase * 6f))
        drawCircle(color.copy(alpha = twinkle), (1.5f + 2f * s.size).dp.toPx(), Offset(x, y))
    }
}

/** Soft out-of-focus discs in the brand colour, rising slowly: a neutral sparkle for any brand. */
private fun DrawScope.bokeh(t: Float, seeds: List<Seed>, brand: Color) {
    val w = size.width
    val h = size.height
    seeds.take(14).forEach { s ->
        val span = h * 1.4f
        val y = h * 1.2f - ((s.phase * span + t * (0.03f + 0.04f * s.speed) * h) % span)
        val x = (s.x * w + sin(t * 0.5f + s.phase * 6.28f) * 12.dp.toPx() + w) % w
        val r = (6f + 14f * s.size).dp.toPx()
        val a = 0.10f + 0.12f * (0.5f + 0.5f * sin(t * 1.2f + s.phase * 6f))
        drawCircle(Brush.radialGradient(listOf(brand.copy(alpha = a), brand.copy(alpha = 0f)), Offset(x, y), r), r, Offset(x, y))
    }
}

