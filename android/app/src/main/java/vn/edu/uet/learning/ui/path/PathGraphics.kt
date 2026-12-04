package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.R
import vn.edu.uet.learning.ui.*

@Composable
internal fun pathPictureResource(key: String?): Int {
    val context = LocalContext.current
    return remember(context, key) {
        if (key.isNullOrBlank()) return@remember 0
        val resources = context.resources
        val resourcePackage = resources.getResourcePackageName(R.drawable.path_img_khan_len)
        resources.getIdentifier("path_img_$key", "drawable", resourcePackage)
    }
}

private val IllustrationTint = ColorFilter.tint(Sky, BlendMode.Darken)

@Composable
internal fun PathIllustrationImage(resource: Int, label: String?, modifier: Modifier = Modifier) {
    Image(
        painterResource(resource), contentDescription = label, modifier = modifier,
        contentScale = ContentScale.Fit, colorFilter = IllustrationTint
    )
}

@Composable
internal fun PictureSlot(
    key: String?,
    label: String,
    modifier: Modifier = Modifier
) {
    val resId = pathPictureResource(key)
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(min = 84.dp),
        shape = RoundedCornerShape(20.dp),
        color = Peach,
        border = BorderStroke(1.dp, Color(0xFFEAD2C0))
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (resId != 0) {
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = label,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(6.dp))
            }
            Text(
                text = label,
                style = LearnText.copy(fontSize = 22.sp),
                color = Ink,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun DraftPencilBadge(modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp).clearAndSetSemantics {}) {
        withTransform({ scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) }) {
            val p = Path().apply {
                moveTo(4f, 20f)
                lineTo(8f, 19f)
                lineTo(19f, 8f)
                lineTo(16f, 5f)
                lineTo(5f, 16f)
                close()
            }
            drawPath(p, color = Purple, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(Purple, Offset(13.5f, 7.5f), Offset(16.5f, 10.5f), strokeWidth = 1.8f, cap = StrokeCap.Round)
        }
    }
}

internal fun villageNodeBias(index: Int): Float = when (index % 4) {
    0 -> -.42f
    1 -> .36f
    2 -> -.26f
    else -> .44f
}

@Composable
internal fun VillageMapCanvas(
    nodeCount: Int,
    currentIndex: Int,
    doneIndices: Set<Int>,
    celebratedIndex: Int?,
    transition: () -> Float,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize().clearAndSetSemantics {}) {
        VillageGarden(Modifier.matchParentSize())
        Spacer(Modifier.matchParentSize().drawWithCache {
            if (nodeCount == 0 || size.width <= 0f || size.height <= 0f) return@drawWithCache onDrawBehind {}

            val rowHeight = size.height / nodeCount
            val centers = List(nodeCount) { index ->
                Offset(size.width * (.5f + villageNodeBias(index) / 2f), rowHeight * (index + .5f))
            }

            fun Path.appendBend(index: Int) {
                val from = centers[index]
                val to = centers[index + 1]
                val middle = (from.y + to.y) / 2f
                cubicTo(from.x, middle, to.x, middle, to.x, to.y)
            }

            val road = Path().apply {
                moveTo(centers.first().x, centers.first().y)
                repeat(nodeCount - 1) { appendBend(it) }
            }
            val segments = List(nodeCount - 1) { index ->
                Path().apply {
                    moveTo(centers[index].x, centers[index].y)
                    appendBend(index)
                }
            }
            val reached = List(segments.size) { index ->
                index in doneIndices && (index + 1 in doneIndices || index + 1 == currentIndex)
            }
            val outline = Stroke(28.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val paving = Stroke(24.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val solid = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            val dashed = Stroke(
                3.dp.toPx(), cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 7.dp.toPx()))
            )
            val revealMeasure = celebratedIndex?.takeIf { reached.getOrNull(it) == true }?.let { index ->
                PathMeasure().apply { setPath(segments[index], false) }
            }
            val reveal = Path()
            val revealStroke = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
            val ringStroke = Stroke(3.dp.toPx())
            val ringStart = 35.dp.toPx()
            val ringSpread = 18.dp.toPx()

            onDrawBehind {
                drawPath(road, Ink, style = outline)
                drawPath(road, Soft, style = paving)
                segments.forEachIndexed { index, segment ->
                    val done = reached[index] && index != celebratedIndex
                    drawPath(segment, if (done) Leaf.copy(alpha = .62f) else Ochre.copy(alpha = .42f),
                        style = if (done) solid else dashed)
                }

                val ringCenter = celebratedIndex?.let(centers::getOrNull)
                if (ringCenter != null) {
                    val progress = transition()
                    if (revealMeasure != null && progress > 0f) {
                        reveal.rewind()
                        if (revealMeasure.getSegment(0f, revealMeasure.length * progress, reveal, true)) {
                            drawPath(reveal, Leaf, style = revealStroke)
                        }
                    }
                    drawCircle(Leaf.copy(alpha = .28f * (1 - progress)), ringStart + progress * ringSpread,
                        ringCenter, style = ringStroke)
                }
            }
        })
    }
}

@Composable
internal fun ListenBadge(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val factor = size.minDimension / 24f
        val ear = Path().apply {
            moveTo(5f * factor, 9f * factor)
            cubicTo(5f * factor, 3f * factor, 11f * factor, 1f * factor, 15f * factor, 4f * factor)
            cubicTo(20f * factor, 8f * factor, 18f * factor, 13f * factor, 14f * factor, 16f * factor)
            cubicTo(12f * factor, 17f * factor, 13f * factor, 21f * factor, 9f * factor, 21f * factor)
            cubicTo(7f * factor, 21f * factor, 6f * factor, 20f * factor, 6f * factor, 18f * factor)
            moveTo(9f * factor, 9f * factor)
            cubicTo(9f * factor, 5f * factor, 16f * factor, 6f * factor, 14f * factor, 11f * factor)
            quadraticTo(13f * factor, 13f * factor, 11f * factor, 13f * factor)
        }
        drawPath(ear, Ink, style = Stroke(2f * factor, cap = StrokeCap.Round))
    }
}
