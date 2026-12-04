package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import vn.edu.uet.learning.R
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.StorybookSticker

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

internal val MapLabelGap = 3.dp

internal fun mapNodeDiameter(current: Boolean) = if (current) 100.dp else 84.dp

@Composable
internal fun MapLessonDisc(
    rhyme: String,
    current: Boolean,
    fill: Color,
    textColor: Color,
    mode: StoryMode,
    statusMark: Mark?,
    modifier: Modifier = Modifier
) {
    val outline = if (statusMark == Mark.LOCK) Muted else Ink
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier.matchParentSize().drawBehind {
                val radius = size.minDimension / 2
                if (current) drawCircle(Yel.copy(alpha = .55f), radius = radius + 3.dp.toPx())
                drawCircle(outline, radius, center + Offset(2.dp.toPx(), 3.dp.toPx()))
            }.background(fill, CircleShape).border(2.5.dp, outline, CircleShape)
        )
        Text(
            rhyme,
            Modifier.padding(horizontal = 5.dp).clearAndSetSemantics {},
            color = textColor,
            style = LearnText.copy(
                fontSize = if (current) 40.sp else 34.sp,
                lineHeight = if (current) 50.sp else 44.sp
            ),
            maxLines = 1,
            softWrap = false
        )
        MapDiscBadge(Modifier.align(Alignment.BottomEnd)) {
            if (mode == StoryMode.READ) LineIcon(Mark.BOOK, Modifier.size(15.dp), Ink)
            else ListenBadge(Modifier.size(15.dp))
        }
        if (statusMark != null) {
            MapDiscBadge(Modifier.align(Alignment.TopEnd)) {
                LineIcon(statusMark, Modifier.size(15.dp), if (statusMark == Mark.CHECK) Grn else Muted)
            }
        }
    }
}

@Composable
private fun MapDiscBadge(modifier: Modifier, icon: @Composable () -> Unit) {
    Box(
        modifier.size(24.dp).background(Card, CircleShape).border(1.5.dp, Ink, CircleShape),
        contentAlignment = Alignment.Center
    ) { icon() }
}

@Composable
internal fun PathStar(modifier: Modifier = Modifier) {
    StorybookSticker(R.drawable.st_ngoi_sao, modifier)
}

@Composable
internal fun VillageMapCanvas(
    nodeCount: Int,
    currentIndex: Int,
    doneIndices: Set<Int>,
    celebratedIndex: Int?,
    transition: () -> Float,
    modifier: Modifier = Modifier,
    labelSizes: List<DpSize?> = emptyList(),
    milestones: Map<Int, VillageDetail> = emptyMap(),
    practiceIndex: Int? = null,
    motion: Boolean = false,
    compact: Boolean = false
) {
    BoxWithConstraints(
        modifier.fillMaxSize().clearAndSetSemantics {},
        contentAlignment = AbsoluteAlignment.TopLeft
    ) {
        val mapSize = Size(maxWidth.value, maxHeight.value)
        if (nodeCount == 0 || mapSize.isEmpty()) return@BoxWithConstraints
        val centers = remember(mapSize, nodeCount, compact) {
            List(nodeCount) { index ->
                Offset(mapSize.width * (.5f + villageNodeBias(index, compact) / 2f), mapSize.height / nodeCount * (index + .5f))
            }
        }
        val bends = remember(centers) { centers.zipWithNext(::VillageBend) }
        val details = remember(mapSize, bends, currentIndex, labelSizes, milestones, practiceIndex, compact) {
            val controls = buildList {
                centers.forEachIndexed { index, center ->
                    val halfNode = if (compact) 30f else mapNodeDiameter(index == currentIndex).value / 2
                    add(Rect(center.x - halfNode, center.y - halfNode, center.x + halfNode, center.y + halfNode))
                    labelSizes.getOrNull(index)?.let { label ->
                        val y = center.y + halfNode + MapLabelGap.value
                        add(Rect(center.x - label.width.value / 2, y, center.x + label.width.value / 2,
                            y + label.height.value))
                    }
                    if (index == currentIndex && index != practiceIndex && mapSize.width >= 280f) {
                        val x = center.x + if (villageNodeBias(index) < 0) 108f else -108f
                        add(Rect(x - 52f, center.y - 20f, x + 52f, center.y + 20f))
                    }
                }
                practiceIndex?.let { centers.getOrNull(it) }?.let { center ->
                    add(Rect(8f, center.y - 48f, 88f, center.y + 48f))
                }
            }
            villageDecorations(mapSize, bends, controls, milestones, compact)
        }
        val road = remember(centers, bends) {
            Path().apply {
                moveTo(centers.first().x, centers.first().y)
                bends.forEach { appendVillageBend(it) }
            }
        }
        val segments = remember(bends) {
            bends.map { bend ->
                Path().apply {
                    moveTo(bend.from.x, bend.from.y)
                    appendVillageBend(bend)
                }
            }
        }
        val reached = remember(segments, doneIndices, currentIndex) {
            List(segments.size) { index ->
                index in doneIndices && (index + 1 in doneIndices || index + 1 == currentIndex)
            }
        }
        Spacer(Modifier.matchParentSize().drawWithCache {
            if (size.isEmpty()) return@drawWithCache onDrawBehind {}
            // Cap the raster dimensions on dense displays and long routes.
            val rasterScale = minOf(1.5f, density, 2048f / mapSize.maxDimension)
            val width = (mapSize.width * rasterScale).roundToInt().coerceAtLeast(1)
            val height = (mapSize.height * rasterScale).roundToInt().coerceAtLeast(1)
            val image = ImageBitmap(width, height)
            val outline = Stroke(32f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val paving = Stroke(27f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val solid = Stroke(3f, cap = StrokeCap.Round)
            val dashed = Stroke(
                3f, cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f))
            )
            CanvasDrawScope().draw(this, layoutDirection, Canvas(image), Size(width.toFloat(), height.toFloat())) {
                scale(width / mapSize.width, height / mapSize.height, Offset.Zero) {
                    drawRect(Meadow, size = mapSize)
                    drawPath(road, Ink, style = outline)
                    drawPath(road, Soft, style = paving)
                    segments.forEachIndexed { index, segment ->
                        val done = reached[index] && index != celebratedIndex
                        drawPath(segment, if (done) Leaf.copy(alpha = .62f) else Ochre.copy(alpha = .42f),
                            style = if (done) solid else dashed)
                    }
                }
            }
            image.prepareToDraw()
            val destination = IntSize(size.width.roundToInt(), size.height.roundToInt())
            onDrawBehind { drawImage(image, dstSize = destination) }
        })

        VillageStickers(details, motion)

        val ringCenter = celebratedIndex?.let(centers::getOrNull)
        if (ringCenter != null) {
            Spacer(Modifier.matchParentSize().graphicsLayer().drawWithCache {
                val measure = celebratedIndex?.takeIf { reached.getOrNull(it) == true }?.let { index ->
                    PathMeasure().apply { setPath(segments[index], false) }
                }
                val reveal = Path()
                val revealStroke = Stroke(5f, cap = StrokeCap.Round)
                val ringStroke = Stroke(3f)
                val unit = density
                onDrawBehind {
                    val progress = transition()
                    scale(unit, unit, Offset.Zero) {
                        if (measure != null && progress > 0f) {
                            reveal.rewind()
                            if (measure.getSegment(0f, measure.length * progress, reveal, true)) {
                                drawPath(reveal, Leaf, style = revealStroke)
                            }
                        }
                        drawCircle(Leaf.copy(alpha = .28f * (1 - progress)), 42f + progress * 18f,
                            ringCenter, style = ringStroke)
                    }
                }
            })
        }
    }
}

private fun Path.appendVillageBend(bend: VillageBend) {
    cubicTo(bend.from.x, bend.middle, bend.to.x, bend.middle, bend.to.x, bend.to.y)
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
