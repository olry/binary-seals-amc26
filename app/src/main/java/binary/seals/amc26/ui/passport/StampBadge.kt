package binary.seals.amc26.ui.passport

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import binary.seals.amc26.ui.components.EventPhoto
import binary.seals.amc26.ui.theme.SurfaceMuted
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val PERFORATIONS = 48

/**
 * A round postage-stamp badge, as in the Figma at 160dp: white disc with a perforated edge,
 * an illustration inset by 1/16, a dashed ring and the tag label. Everything scales with [size].
 * An event badge shows the event's [PassportBadge.photo] in the frame with its theme art as a small emblem,
 * so every place has a badge of its own that still reads as its theme.
 * [perforation] should match the background behind the badge.
 */
@Composable
fun StampBadge(
    badge: PassportBadge,
    size: Dp,
    modifier: Modifier = Modifier,
    perforation: Color = SurfaceMuted,
) {
    val unit = size / 160 // one Figma px at this size
    val density = LocalDensity.current
    // Dp -> sp ignores the system font scale, so the tag stays inside the circle
    fun Dp.sp() = with(density) { toSp() }
    Box(
        modifier
            .size(size)
            .background(Color.White, CircleShape)
            .drawWithContent {
                drawContent()
                val radius = this.size.minDimension / 2
                val dot = 4.5.dp.toPx() * unit.value
                repeat(PERFORATIONS) { i ->
                    val angle = 2 * PI * i / PERFORATIONS
                    drawCircle(
                        perforation,
                        dot,
                        center + Offset((radius * cos(angle)).toFloat(), (radius * sin(angle)).toFloat()),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(unit * 140).clip(CircleShape), contentAlignment = Alignment.Center) {
            val art: @Composable () -> Unit = {
                Image(painterResource(badge.art), contentDescription = null, modifier = Modifier.fillMaxSize())
            }
            if (badge.photo == null) {
                art()
            } else {
                // The theme art stands in until the photo is decoded, so the frame is never empty
                EventPhoto(badge.photo, Modifier.fillMaxSize(), placeholder = art)
                // Too small to read on the sash: the photo alone identifies the place there
                if (size >= 48.dp) Emblem(badge.art, unit, Modifier.align(Alignment.TopEnd).padding(top = unit * 10, end = unit * 10))
            }
            DashedRing(unit)
            if (size >= 80.dp) {
                Text(
                    badge.tag,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = unit * 4)
                        .background(Color.White, RoundedCornerShape(unit * 20))
                        .padding(horizontal = unit * 7, vertical = unit * 2),
                    fontSize = (unit * 8).sp(),
                    lineHeight = (unit * 10).sp(),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.1.em,
                    color = Color(0xFF1A1A1A),
                    maxLines = 1,
                )
            }
        }
    }
}

/** The theme's art as a small medallion over the photo, with a white rim so it pops out of any picture. */
@Composable
private fun Emblem(@DrawableRes art: Int, unit: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(unit * 44)
            .shadow(unit * 3, CircleShape, clip = false)
            .background(Color.White, CircleShape)
            .padding(unit * 2.5f)
            .clip(CircleShape),
    ) {
        Image(painterResource(art), contentDescription = null, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun DashedRing(unit: Dp) {
    Canvas(Modifier.fillMaxSize()) {
        val stroke = 1.2.dp.toPx() * unit.value
        drawCircle(
            Color.White.copy(alpha = 0.85f),
            radius = size.minDimension / 2 - 6.dp.toPx() * unit.value,
            style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(stroke * 3, stroke * 3))),
        )
    }
}

/** Draws the content in grayscale, for badges not earned yet. */
fun Modifier.grayscale(): Modifier = drawWithContent {
    val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(Offset.Zero, size), paint)
        drawContent()
        canvas.restore()
    }
}
