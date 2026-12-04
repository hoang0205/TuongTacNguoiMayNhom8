package vn.edu.uet.learning.ui.components

import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import vn.edu.uet.learning.ui.*

private val FarHill = PathParser().parsePathString("M-2 190C55 149 104 155 160 190S256 185 322 147V290H-2Z").toPath()
private val NearHill = PathParser().parsePathString("M-2 230C57 201 115 209 163 223S252 184 322 215V290H-2Z").toPath()
private val GardenTrail = PathParser().parsePathString("M188 204C194 220 217 222 208 238S148 260 151 289").toPath()
private val TreeTrunk = PathParser().parsePathString("M-8 0Q-3-15-6-39H5Q1-18 10 0Z").toPath()
private val TreeCrown = PathParser().parsePathString(
    "M-23-26C-42-34-35-56-22-58C-23-76 5-80 14-65C33-68 42-49 32-38C34-23 13-20 4-25C-5-16-24-16-23-26Z"
).toPath()
private val ButterflyWing = PathParser().parsePathString("M0 0C6-14 20-12 16-2 20 6 8 10 0 2Z").toPath()

private val GardenTrailDashes = Stroke(
    2f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 8f))
)
private val ButterflyOutline = Stroke(1.8f)
private val BeeWingOutline = Stroke(1.4f)
private val BeeBodyOutline = Stroke(1.7f)
private val Sun = Offset(282f, 91f)
private val Apples = listOf(Offset(-18f, -47f), Offset(2f, -60f), Offset(22f, -47f), Offset(3f, -35f))
private val PetalOffsets = List(5) { petal ->
    val theta = petal * 2 * PI / 5
    Offset(cos(theta).toFloat() * 5.5f, sin(theta).toFloat() * 5.5f)
}

private const val GardenWidth = 320f
private const val GardenHeight = 288f

private enum class Backdrop { GARDEN, MAP, OVERVIEW_SKY, OVERVIEW_HILL }

private data class BackdropSize(val width: Int, val height: Int, val backdrop: Backdrop)

private val GardenBackdrops = object : LruCache<BackdropSize, ImageBitmap>(12 * 1024 * 1024) {
    override fun sizeOf(key: BackdropSize, value: ImageBitmap) = value.width * value.height * 4
}

private enum class GardenSprite(val bounds: Rect) {
    SUN_RAYS(Rect(251f, 60f, 313f, 122f)),
    YELLOW_FLOWER(Rect(48f, 240f, 78f, 272f)),
    PINK_FLOWER(Rect(272f, 235f, 302f, 267f)),
    BUTTERFLY(Rect(45f, 106f, 126f, 174f)),
    BEE(Rect(219f, 130f, 288f, 173f))
}

private val MapSprites = listOf(GardenSprite.SUN_RAYS, GardenSprite.YELLOW_FLOWER, GardenSprite.PINK_FLOWER)

@Composable
internal fun GardenScene(modifier: Modifier = Modifier, mapBackdrop: Boolean = false) {
    MotionViewport(modifier) {
        GardenBackdrop(Modifier.matchParentSize(), if (mapBackdrop) Backdrop.MAP else Backdrop.GARDEN)
        GardenSprites(Modifier.matchParentSize(), mapBackdrop)
    }
}

@Composable
private fun GardenBackdrop(modifier: Modifier, backdrop: Backdrop) {
    Spacer(modifier.drawWithCache {
        val width = size.width.roundToInt()
        val height = size.height.roundToInt()
        if (width <= 0 || height <= 0) return@drawWithCache onDrawBehind {}
        val key = BackdropSize(width, height, backdrop)
        val bitmap = GardenBackdrops.get(key) ?: ImageBitmap(width, height).also { image ->
            CanvasDrawScope().draw(this, layoutDirection, Canvas(image), size) {
                when (backdrop) {
                    Backdrop.GARDEN, Backdrop.MAP -> gardenBackdrop(backdrop == Backdrop.MAP)
                    Backdrop.OVERVIEW_SKY -> overviewSky()
                    Backdrop.OVERVIEW_HILL -> overviewHill(OverviewNearHill, OverviewNearGreen)
                }
            }
            image.prepareToDraw()
            GardenBackdrops.put(key, image)
        }
        onDrawBehind { drawImage(bitmap) }
    })
}

@Composable
private fun GardenSprites(modifier: Modifier, mapBackdrop: Boolean) {
    val phase = if (rememberDecorationMotion()) {
        rememberInfiniteTransition(label = "Khu vườn").animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(Motion.GardenMillis, easing = LinearEasing), RepeatMode.Restart),
            label = "Vị trí trong vườn"
        )
    } else null
    val sprites = if (mapBackdrop) MapSprites else GardenSprite.entries
    Layout(
        modifier = modifier,
        content = {
            sprites.forEach { sprite ->
                Canvas(Modifier.graphicsLayer { clip = true }) {
                    val bounds = sprite.bounds
                    scale(size.width / bounds.width, size.height / bounds.height, Offset.Zero) {
                        translate(-bounds.left, -bounds.top) { gardenSprite(sprite, phase?.value) }
                    }
                }
            }
        }
    ) { children, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val xScale = width / GardenWidth
        val yScale = height / GardenHeight
        val layers = children.mapIndexed { index, child ->
            val bounds = sprites[index].bounds
            child.measure(Constraints.fixed(
                (bounds.width * xScale).roundToInt(), (bounds.height * yScale).roundToInt()
            ))
        }
        layout(width, height) {
            layers.forEachIndexed { index, layer ->
                val bounds = sprites[index].bounds
                layer.place((bounds.left * xScale).roundToInt(), (bounds.top * yScale).roundToInt())
            }
        }
    }
}

private fun DrawScope.gardenSprite(sprite: GardenSprite, phase: Float?) {
    val t = phase ?: 0f
    when (sprite) {
        GardenSprite.SUN_RAYS -> rotate(t * 180f / PI.toFloat(), Sun) {
            repeat(8) { ray ->
                rotate(ray * 45f, Sun) {
                    drawLine(Ink, Sun - Offset(0f, 23f), Sun - Offset(0f, 29f), 2f, StrokeCap.Round)
                }
            }
        }
        GardenSprite.YELLOW_FLOWER -> flower(63f, 254f, Yel, 7f * sin(t * 7f + 1.8f))
        GardenSprite.PINK_FLOWER -> flower(287f, 249f, Color(0xFFF7B0CB), 7f * sin(t * 7f + 3.5f))
        GardenSprite.BUTTERFLY -> translate(85f + 14f * sin(t * 3f), 139f + 9f * sin(t * 6f)) {
            rotate(-18f + 12f * sin(t * 3f), Offset.Zero) {
                butterfly(if (phase == null) 1f else .25f + .75f * abs(cos(t * 48f)))
            }
        }
        GardenSprite.BEE -> translate(253f + 18f * sin(t * 4f), 156f + 7f * sin(t * 8f)) {
            val direction = if (cos(t * 4f) > 0f) 1f else -1f
            scale(direction, 1f, Offset.Zero) {
                bee(if (phase == null) 1f else .35f + .65f * abs(cos(t * 96f)))
            }
        }
    }
}

private fun DrawScope.gardenBackdrop(mapBackdrop: Boolean) {
    drawRect(Sky)
    scale(size.width / GardenWidth, size.height / GardenHeight, Offset.Zero) {
        drawPath(FarHill, Meadow)
        if (!mapBackdrop) drawPath(FarHill, Ink, style = Stroke(2f))
        drawPath(NearHill, Color(0xFFA8D181))
        if (!mapBackdrop) {
            drawPath(NearHill, Ink, style = Stroke(2f))
            drawPath(GardenTrail, Ink, style = Stroke(23f, cap = StrokeCap.Round))
            drawPath(GardenTrail, Soft, style = Stroke(19f, cap = StrokeCap.Round))
            drawPath(GardenTrail, Line, style = GardenTrailDashes)
            grass(18f, 272f)
            grass(83f, 263f)
            grass(263f, 273f)
            grass(307f, 258f)
        }
        borderedCircle(Sun, 17f, Yel)
        translate(46f, 231f) { appleTree() }
        flower(33f, 245f, Color(0xFFF37C8A), 0f)
    }
}

private fun DrawScope.borderedCircle(at: Offset, radius: Float, color: Color, width: Float = 2f) {
    drawCircle(color, radius, at)
    drawCircle(Ink, radius, at, style = Stroke(width))
}

private fun DrawScope.appleTree() {
    drawPath(TreeTrunk, Color(0xFFBA8252))
    drawPath(TreeTrunk, Ink, style = Stroke(2f, join = StrokeJoin.Round))
    drawPath(TreeCrown, Color(0xFF83BF65))
    drawPath(TreeCrown, Ink, style = Stroke(2f, join = StrokeJoin.Round))
    Apples.forEach { point ->
        drawLine(Ink, point, point - Offset(-1f, 6f), 1.5f, StrokeCap.Round)
        borderedCircle(point, 4.5f, Color(0xFFED795F), 1.5f)
    }
}

private fun DrawScope.flower(x: Float, y: Float, color: Color, angle: Float) {
    rotate(angle, Offset(x, y + 16f)) {
        drawLine(Ink, Offset(x, y), Offset(x, y + 16f), 2f, StrokeCap.Round)
        drawLine(Grn, Offset(x - 7f, y + 7f), Offset(x, y + 12f), 3f, StrokeCap.Round)
        drawLine(Grn, Offset(x + 7f, y + 5f), Offset(x, y + 11f), 3f, StrokeCap.Round)
        PetalOffsets.forEach { offset ->
            borderedCircle(Offset(x, y) + offset, 4.5f, color, 1.3f)
        }
        borderedCircle(Offset(x, y), 3.8f, Yel, 1.3f)
    }
}

private fun DrawScope.grass(x: Float, y: Float) {
    for (blade in -1..1) {
        drawLine(Grn, Offset(x + blade * 3f, y), Offset(x + blade * 7f, y - 9f + abs(blade) * 3f), 2f, StrokeCap.Round)
    }
}

private fun DrawScope.butterfly(flap: Float) {
    for (side in -1..1 step 2) {
        scale(side * flap, 1f, Offset.Zero) {
            drawPath(ButterflyWing, Color(0xFFF6A5B3))
            drawPath(ButterflyWing, Ink, style = ButterflyOutline)
            borderedCircle(Offset(9f, -5f), 2.4f, Card, 1.2f)
        }
    }
    drawLine(Ink, Offset(0f, -8f), Offset(0f, 5f), 3.6f, StrokeCap.Round)
    drawLine(Ink, Offset(-1f, -8f), Offset(-6f, -14f), 1.4f, StrokeCap.Round)
    drawLine(Ink, Offset(1f, -8f), Offset(6f, -14f), 1.4f, StrokeCap.Round)
}

private fun DrawScope.bee(flutter: Float) {
    scale(1f, flutter, Offset.Zero) {
        drawOval(Card, Offset(-9f, -15f), Size(8f, 14f))
        drawOval(Ink, Offset(-9f, -15f), Size(8f, 14f), style = BeeWingOutline)
        drawOval(Card, Offset(-1f, -16f), Size(8f, 15f))
        drawOval(Ink, Offset(-1f, -16f), Size(8f, 15f), style = BeeWingOutline)
    }
    drawOval(Yel, Offset(-10f, -5f), Size(19f, 11f))
    drawOval(Ink, Offset(-10f, -5f), Size(19f, 11f), style = BeeBodyOutline)
    drawLine(Ink, Offset(-5f, -4f), Offset(-5f, 4f), 2f, StrokeCap.Round)
    drawLine(Ink, Offset(-1f, -4f), Offset(-1f, 5f), 2f, StrokeCap.Round)
    drawCircle(Ink, 1f, Offset(5f, -1f))
}

private val OverviewFarHill = PathParser().parsePathString(
    "M-2 152C49 123 118 135 177 158S278 168 362 122V202H-2Z"
).toPath()
private val OverviewNearHill = PathParser().parsePathString(
    "M-2 178C61 157 114 179 171 172S269 150 362 169V202H-2Z"
).toPath()
private val FaintCloud = PathParser().parsePathString(
    "M-34 8C-45 8-45-7-32-8C-30-24-8-28 2-18C11-25 29-19 30-8C45-7 45 8 34 8Z"
).toPath()
private val OverviewFarGreen = Color(0xFFCBE4A5)
private val OverviewNearGreen = Color(0xFFA8D181)
private val OverviewPeach = Color(0xFFFDE3CC)
private val FaintCloudColor = Color.White.copy(alpha = .30f)
private val SunRay = Ink.copy(alpha = .40f)
private val OverviewGrass = listOf(Offset(.08f, 174f), Offset(.72f, 168f), Offset(.96f, 172f))
private val OverviewFlowers = listOf(Offset(.14f, 159f) to Color(0xFFF4ADBF), Offset(.90f, 153f) to Yel)

@Composable
internal fun OverviewGardenScene(modifier: Modifier, entrance: State<Float>, animate: Boolean, motion: Boolean) {
    val seconds = if (animate) {
        rememberInfiniteTransition(label = "Vườn Tổng quan").animateFloat(
            initialValue = 0f,
            targetValue = 288f,
            animationSpec = infiniteRepeatable(tween(288_000, easing = LinearEasing)),
            label = "Thời gian trong vườn"
        )
    } else null
    Box(modifier) {
        GardenBackdrop(Modifier.matchParentSize(), Backdrop.OVERVIEW_SKY)
        Canvas(Modifier.matchParentSize().graphicsLayer()) {
            val t = seconds?.value ?: 0f
            val unit = size.height / 200f
            val sun = Offset(size.width - 36f * unit, -5f * unit)
            scale(unit, unit, sun) {
                rotate(t * 360f / 48f, sun) {
                    repeat(10) { ray ->
                        rotate(ray * 36f, sun) {
                            drawLine(SunRay, sun + Offset(0f, 28f), sun + Offset(0f, 34f), 1.6f, StrokeCap.Round)
                        }
                    }
                }
            }
            val cloudTravel = size.width + 108f * unit
            val cloudX = ((t / 36f + .18f) % 1f) * cloudTravel - 54f * unit
            val secondCloudX = (1f - (t / 32f + .54f) % 1f) * cloudTravel - 54f * unit
            translate(cloudX, 29f * unit) {
                scale(.72f * unit, .72f * unit, Offset.Zero) { drawPath(FaintCloud, FaintCloudColor) }
            }
            translate(secondCloudX, 91f * unit) {
                scale(.54f * unit, .54f * unit, Offset.Zero) { drawPath(FaintCloud, FaintCloudColor) }
            }
        }
        Box(Modifier.matchParentSize().graphicsLayer {
            translationY = if (motion) (1f - entrance.value) * 28.dp.toPx() else 0f
        }) {
            GardenBackdrop(Modifier.matchParentSize(), Backdrop.OVERVIEW_HILL)
            Canvas(Modifier.matchParentSize().graphicsLayer()) {
                val t = seconds?.value ?: 0f
                val unit = size.height / 200f
                OverviewGrass.forEachIndexed { index, point ->
                    translate(point.x * size.width, point.y * unit) {
                        scale(unit, unit, Offset.Zero) {
                            rotate(10f * sin(t * 2f + index * 1.6f), Offset.Zero) { grass(0f, 0f) }
                        }
                    }
                }
                OverviewFlowers.forEachIndexed { index, (point, color) ->
                    translate(point.x * size.width, point.y * unit) {
                        scale(.80f * unit, .80f * unit, Offset.Zero) {
                            flower(0f, 0f, color, 12f * sin(t * 2f + .7f + index * 2f))
                        }
                    }
                }
            }
        }
        if (seconds != null) {
            Canvas(Modifier.matchParentSize().graphicsLayer()) {
                val t = seconds.value
                val flight = (t % 8f) / 4.5f
                if (flight <= 1f) {
                    val unit = size.height / 200f
                    val x = flight * (size.width + 44f * unit) - 22f * unit
                    translate(x, (137f - 12f * sin(flight * 9f)) * unit) {
                        scale(.46f * unit, .46f * unit, Offset.Zero) { butterfly(.35f + .65f * abs(cos(t * 29f))) }
                    }
                }
            }
        }
    }
}

private fun DrawScope.overviewSky() {
    drawRect(Brush.verticalGradient(listOf(Paper, OverviewPeach)))
    overviewHill(OverviewFarHill, OverviewFarGreen)
    val unit = size.height / 200f
    borderedCircle(Offset(size.width - 36f * unit, -5f * unit), 22f * unit, Yel, 1.3f * unit)
}

private fun DrawScope.overviewHill(path: Path, color: Color) {
    scale(size.width / 360f, size.height / 200f, Offset.Zero) {
        drawPath(path, color)
        drawPath(path, Ink, style = Stroke(1.15f))
    }
}
