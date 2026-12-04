package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import vn.edu.uet.learning.ui.Ink
import vn.edu.uet.learning.ui.Org
import vn.edu.uet.learning.ui.Yel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun SessionStoryVignette(storyId: String, modifier: Modifier = Modifier) {
    Canvas(modifier.clearAndSetSemantics {}) {
        val scale = minOf(size.width / 116f, size.height / 86f)
        withTransform({
            translate(size.width / 2f, size.height * .66f)
            scale(scale, scale, pivot = Offset.Zero)
        }) { drawStoryVignette(storyId, firstVisit = true) }
    }
}

@Composable
internal fun CelebrationStar(diameter: Dp) {
    Canvas(Modifier.size(diameter).clearAndSetSemantics {}) {
        val star = Path()
        repeat(10) { point ->
            val angle = point * PI / 5 - PI / 2
            val radius = size.minDimension * if (point % 2 == 0) .43f else .21f
            val x = center.x + radius * cos(angle).toFloat()
            val y = center.y + radius * sin(angle).toFloat()
            if (point == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()
        drawPath(star, Yel)
        drawPath(star, Ink, style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round))
    }
}

private val SingingFace = PathParser().parsePathString("M9 56Q31 29 61 28L52 54Q33 68 9 56Z").toPath()
private val SingingLines = PathParser().parsePathString("M65 35Q80 23 88 35M66 45Q78 48 86 41M106 40V15L139 8V34").toPath()

@Composable
internal fun SingingIllustration() {
    Canvas(Modifier.size(152.dp, 68.dp).semantics { contentDescription = "Minh họa đang hát" }) {
        val scale = minOf(size.width / 150f, size.height / 68f)
        withTransform({
            translate((size.width - 150f * scale) / 2f, (size.height - 68f * scale) / 2f)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            val outline = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(SingingFace, Color(0xFFF3A46C))
            drawPath(SingingFace, Ink, style = outline)
            drawPath(SingingLines, Ink, style = outline)
            listOf(Offset(100f, 43f), Offset(133f, 37f)).forEach { note ->
                drawCircle(Yel, 6f, note)
                drawCircle(Ink, 6f, note, style = outline)
            }
        }
    }
}

private val BuddyShape = PathParser().parsePathString(
    "M14 44a10 10 0 0 1 2-20 14 14 0 0 1 27-4 11 11 0 0 1 7 21z"
).toPath()
private val BuddySmile = PathParser().parsePathString("M25 37q7 7 14 0").toPath()

@Composable
internal fun SessionBuddyPreview(buddy: PathBuddy, modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "Mây màu ${buddy.colorLabel.lowercase()}" }) {
        val factor = minOf(size.width / 64f, size.height / 48f)
        withTransform({
            translate((size.width - 64f * factor) / 2f, (size.height - 48f * factor) / 2f)
            scale(factor, factor, Offset.Zero)
        }) {
            val outline = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(BuddyShape, buddy.backdrop)
            drawPath(BuddyShape, Ink, style = outline)
            drawCircle(Ink, 2.6f, Offset(26f, 32f))
            drawCircle(Ink, 2.6f, Offset(38f, 32f))
            drawCircle(Color(0xFFF7B6C2), 3f, Offset(21f, 37f))
            drawCircle(Color(0xFFF7B6C2), 3f, Offset(43f, 37f))
            drawPath(BuddySmile, Ink, style = outline)
        }
    }
}

private val CompletionFlameShape = PathParser().parsePathString(
    "M26 3C27 15 38 16 40 28c3 10-6 17-16 17C7 45 3 30 15 19c0 5 2 7 4 7-2-10 5-13 7-23Z"
).toPath()
private val CompletionFlameCore = PathParser().parsePathString(
    "M25 22c0 6 8 8 8 15 0 8-18 8-17-2 1 3 4 0 4-3 0-5 4-7 5-10Z"
).toPath()

@Composable
internal fun CompletionFlame(diameter: Dp) {
    Canvas(Modifier.size(diameter).clearAndSetSemantics {}) {
        val factor = size.minDimension / 48f
        withTransform({ scale(factor, factor, Offset.Zero) }) {
            val outline = Stroke(2.2f, join = StrokeJoin.Round)
            drawPath(CompletionFlameShape, Org)
            drawPath(CompletionFlameShape, Ink, style = outline)
            drawPath(CompletionFlameCore, Yel)
            drawPath(CompletionFlameCore, Ink, style = outline)
        }
    }
}
