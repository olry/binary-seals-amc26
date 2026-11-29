package binary.seals.amc26.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.theme.SeasonDecor
import kotlin.math.cos
import kotlin.math.sin

/** The Figma frame is 412 x 240; the band keeps that ratio so the decor lands where the design put it. */
private const val FRAME_W = 412f
private const val FRAME_H = 240f

/**
 * Figma "en-tete-saison": the seasonal band behind the top of every tab. Sky = brand/strong at 10 %, the season's decor
 * on the right (x ≥ 240, clear of the title), and a 70px fade to white at the bottom so the content below starts clean.
 * Decorative: no content description. Everything scales with the width, like the Figma frame.
 */
@Composable
fun SeasonHeaderBand(modifier: Modifier = Modifier) {
    val season = LocalSeasonColors.current
    Canvas(modifier.fillMaxWidth().height(BAND_HEIGHT)) {
        drawRect(season.sky)
        val s = size.width / FRAME_W
        scale(s, pivot = Offset.Zero) {
            // The decor sits under the header's right-hand controls (progress label, camera button), so it is drawn
            // at partial opacity in one layer: scenery, not something the text has to compete with
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(0f, 0f, FRAME_W, FRAME_H), Paint().apply { alpha = DECOR_ALPHA })
                when (season.decor) {
                    SeasonDecor.AUTOMNE -> automne()
                    SeasonDecor.HIVER -> hiver()
                    SeasonDecor.PRINTEMPS -> printemps()
                    SeasonDecor.ETE -> ete()
                    SeasonDecor.MARQUE -> marque(season.secondary)
                }
                canvas.restore()
            }
            // fondu
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, Color.White), startY = FRAME_H - 70f, endY = FRAME_H),
                topLeft = Offset(0f, FRAME_H - 70f),
                size = Size(FRAME_W, 70f),
            )
        }
    }
}

val BAND_HEIGHT = 240.dp

/** How much of the decor shows through; dark text over it stays readable. */
private const val DECOR_ALPHA = 0.5f

// Everything below draws in Figma px (412 x 240). Boxes come from the CSS "left/right/top/bottom" percentages.

/** A rounded hill rising from the bottom-left of its box to the right edge. */
private fun DrawScope.hill(x0: Float, y0: Float, color: Color) {
    val path = Path().apply {
        moveTo(x0, FRAME_H)
        quadraticTo(x0 + (FRAME_W - x0) * 0.1f, y0, FRAME_W, y0)
        lineTo(FRAME_W, FRAME_H)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.ellipse(x0: Float, y0: Float, x1: Float, y1: Float, color: Color, rotation: Float = 0f) {
    val center = Offset((x0 + x1) / 2, (y0 + y1) / 2)
    rotate(rotation, pivot = center) { drawOval(color, Offset(x0, y0), Size(x1 - x0, y1 - y0)) }
}

private fun DrawScope.triangle(x0: Float, y0: Float, x1: Float, y1: Float, color: Color) {
    val path = Path().apply {
        moveTo((x0 + x1) / 2, y0)
        lineTo(x1, y1)
        lineTo(x0, y1)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.roundRect(x0: Float, y0: Float, x1: Float, y1: Float, color: Color) {
    drawRoundRect(color, Offset(x0, y0), Size(x1 - x0, y1 - y0), androidx.compose.ui.geometry.CornerRadius(1f))
}

/** A bird in flight: two arcs, stroked. */
private fun DrawScope.bird(x0: Float, y: Float, x1: Float, lift: Float, color: Color) {
    val mid = (x0 + x1) / 2
    val path = Path().apply {
        moveTo(x0, y)
        quadraticTo((x0 + mid) / 2, y - lift, mid, y)
        quadraticTo((mid + x1) / 2, y - lift, x1, y)
    }
    drawPath(path, color, style = Stroke(2f, cap = StrokeCap.Round))
}

/** Four round petals around a centre. */
private fun DrawScope.flower(cx: Float, cy: Float, r: Float, spread: Float, petal: Color, heart: Color) {
    listOf(Offset(0f, -spread), Offset(spread, 0f), Offset(0f, spread), Offset(-spread, 0f)).forEach {
        drawCircle(petal, r, Offset(cx + it.x, cy + it.y))
    }
    drawCircle(heart, r * 0.6f, Offset(cx, cy))
}

private fun DrawScope.automne() {
    hill(180f, 100f, Color(0xFFF2C48D))
    hill(232f, 118f, Color(0xFFD98A4E))
    // a tree on the far hill
    roundRect(366f, 86f, 372f, 120f, Color(0xFF7A4E2D))
    ellipse(351f, 58f, 387f, 94f, Color(0xFFE0663A))
    ellipse(346f, 75f, 368f, 97f, Color(0xFFC9502C))
    ellipse(371f, 77f, 393f, 99f, Color(0xFFF0A040))
    // falling leaves
    ellipse(267f, 44f, 279f, 51f, Color(0xFFE0663A), 30f)
    ellipse(299f, 64f, 311f, 71f, Color(0xFFF0A040), -25f)
    ellipse(320.5f, 38f, 330.5f, 44f, Color(0xFFC9502C), 50f)
    ellipse(256.5f, 88f, 266.5f, 94f, Color(0xFFF0A040), 10f)
    ellipse(398f, 44.5f, 408f, 50.5f, Color(0xFFE0663A), -40f)
}

private fun DrawScope.hiver() {
    hill(180f, 100f, Color(0xFFDCEAF7))
    hill(232f, 118f, Color.White)
    // two firs, the near one capped with snow
    triangle(336f, 62f, 376f, 116f, Color(0xFF3E7D63))
    triangle(350f, 62f, 362f, 70f, Color.White)
    triangle(374f, 76f, 402f, 112f, Color(0xFF2F6B4F))
    // snowflakes
    listOf(
        Offset(268f, 48f) to 3f, Offset(300f, 44f) to 2.5f, Offset(318f, 70f) to 3.5f, Offset(284f, 86f) to 2.5f,
        Offset(392f, 52f) to 3f, Offset(332f, 50f) to 2f, Offset(252f, 100f) to 2.5f,
    ).forEach { (c, r) -> drawCircle(Color.White, r, c) }
}

private fun DrawScope.printemps() {
    drawCircle(Color(0xFFFFE08A), 15f, Offset(380f, 58f))
    hill(180f, 100f, Color(0xFFBFE3A1))
    hill(232f, 118f, Color(0xFF8CCB6B))
    flower(306f, 124f, 5f, 6f, Color(0xFFF7A8C4), Color(0xFFFFD447))
    flower(355f, 116f, 4f, 5f, Color.White, Color(0xFFFFD447))
    flower(395f, 118f, 4.5f, 5f, Color(0xFFF7A8C4), Color(0xFFFFD447))
    bird(290f, 66f, 326f, 6f, Color(0xFF6E9FC9))
}

private fun DrawScope.ete() {
    val sun = Color(0xFFF5C542)
    drawCircle(sun, 14f, Offset(372f, 63f))
    repeat(8) { i ->
        val a = Math.toRadians(i * 45.0)
        val (dx, dy) = cos(a).toFloat() to sin(a).toFloat()
        drawLine(sun, Offset(372f + dx * 19f, 63f + dy * 19f), Offset(372f + dx * 26f, 63f + dy * 26f), 3f, StrokeCap.Round)
    }
    hill(200f, 106f, Color(0xFF7CC6E8)) // the river
    // a wave on the water
    val wave = Path().apply {
        moveTo(286f, 119f)
        var x = 286f
        var up = true
        while (x < 348f) {
            quadraticTo(x + 5f, if (up) 113f else 125f, x + 10f, 119f)
            x += 10f
            up = !up
        }
    }
    drawPath(wave, Color.White, style = Stroke(2f, cap = StrokeCap.Round))
    hill(232f, 118f, Color(0xFF8CCB6B))
    bird(288f, 74f, 318f, 5f, Color(0xFF5B87A8))
}

/** Marque blanche: a neutral decor in the brand colour alone, for a partner's app. */
private fun DrawScope.marque(brand: Color) {
    hill(180f, 100f, brand.copy(alpha = 0.2f))
    hill(232f, 118f, brand.copy(alpha = 0.34f))
    drawCircle(brand.copy(alpha = 0.35f), 14f, Offset(372f, 62f))
    drawCircle(brand.copy(alpha = 0.25f), 6f, Offset(330f, 80f))
    drawCircle(brand.copy(alpha = 0.25f), 4f, Offset(292f, 52f))
}
