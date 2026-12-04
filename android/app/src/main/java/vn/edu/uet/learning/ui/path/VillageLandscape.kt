package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import vn.edu.uet.learning.R
import vn.edu.uet.learning.ui.components.StickerMotion
import vn.edu.uet.learning.ui.components.StorybookSticker
import vn.edu.uet.learning.ui.components.moveSticker
import vn.edu.uet.learning.ui.components.rememberStickerTime
import kotlin.math.abs

internal enum class VillageDetail(
    val resource: Int,
    val width: Float,
    val height: Float,
    val motion: StickerMotion = StickerMotion.STILL,
    val movementPadding: Float = 0f
) {
    RED_FLOWER(R.drawable.st_hoa_do, 44f, 54f, StickerMotion.SWAY, 4f),
    GRASS(R.drawable.st_khom_co, 54f, 41f, StickerMotion.SWAY, 4f),
    PURPLE_FLOWER(R.drawable.st_hoa_tim, 42f, 54f, StickerMotion.SWAY, 4f),
    BERRIES(R.drawable.st_bui_qua_do, 54f, 50f),
    YELLOW_FLOWER(R.drawable.st_hoa_vang, 42f, 54f, StickerMotion.SWAY, 4f),
    FLOWER_PATCH(R.drawable.st_khom_hoa, 52f, 54f, StickerMotion.SWAY, 4f),
    TREE(R.drawable.st_cay_tao, 89f, 98f),
    PINE(R.drawable.st_cay_thong, 78f, 100f),
    FENCE(R.drawable.st_hang_rao_go, 88f, 65f),
    WINDMILL(R.drawable.st_coi_xay_gio, 82f, 92f),
    POND(R.drawable.st_ao_sen, 92f, 67f),
    BRIDGE(R.drawable.st_cau_go, 90f, 66f),
    BUTTERFLY(R.drawable.st_buom_tim, 44f, 38f, StickerMotion.BUTTERFLY, 9f),
    BEE(R.drawable.st_ong, 44f, 43f, StickerMotion.BEE, 9f),
    MUSHROOM(R.drawable.st_nam, 44f, 50f),
    ROCK(R.drawable.st_tang_da, 48f, 39f),
    SNAIL(R.drawable.st_oc_sen, 51f, 47f),
    KITTEN(R.drawable.st_meo_con, 47f, 60f),
    PUPPY(R.drawable.st_cho_con, 50f, 61f);
}

internal data class VillagePlacement(val detail: VillageDetail, val center: Offset, val scale: Float)

internal data class VillageBend(val from: Offset, val to: Offset) {
    val middle get() = (from.y + to.y) / 2
    val opensLeft get() = from.x < to.x

    // The road's cubic is monotone in both axes.
    fun xAt(y: Float): Float {
        val height = ((y - from.y) / (to.y - from.y)).coerceIn(0f, 1f)
        var low = 0f
        var high = 1f
        repeat(16) {
            val t = (low + high) / 2
            val u = 1 - t
            val fraction = 1.5f * u * t + t * t * t
            if (fraction < height) low = t else high = t
        }
        val t = (low + high) / 2
        return from.x + (to.x - from.x) * t * t * (3 - 2 * t)
    }
}

internal fun villageNodeBias(index: Int, compact: Boolean = false): Float = when {
    compact -> when (index) {
        0 -> -.44f
        1 -> .32f
        else -> -.20f
    }
    else -> when (index % 4) {
        0 -> -.40f
        1 -> .36f
        2 -> -.32f
        else -> .44f
    }
}

private val MeadowDetails = listOf(
    VillageDetail.RED_FLOWER, VillageDetail.GRASS, VillageDetail.PURPLE_FLOWER,
    VillageDetail.BERRIES, VillageDetail.FLOWER_PATCH, VillageDetail.YELLOW_FLOWER
)

internal fun villageDecorations(
    size: Size,
    bends: List<VillageBend>,
    controls: List<Rect>,
    milestones: Map<Int, VillageDetail>,
    compact: Boolean
): List<VillagePlacement> {
    if (bends.isEmpty()) return emptyList()
    val occupied = controls.map { it.inflate(5f) }.toMutableList()
    val placements = mutableListOf<VillagePlacement>()
    val scales = when {
        compact -> listOf(.72f, .58f)
        size.width < 320f -> listOf(1f, .9f, .8f, .7f)
        else -> listOf(1f, .93f, .87f)
    }

    fun place(index: Int, detail: VillageDetail, preferredY: Float, scale: Float): Boolean {
        val bend = bends[index]
        val halfWidth = detail.width * scale / 2f + detail.movementPadding
        val halfHeight = detail.height * scale / 2f + detail.movementPadding
        val left = 6f + halfWidth
        val right = size.width - 6f - halfWidth
        if (left > right) return false

        val positions = listOf(preferredY, .5f, .26f, .74f, .1f, .9f) +
            (if (index == 0) listOf(-.25f) else emptyList()) +
            (if (index == bends.lastIndex) listOf(1.25f) else emptyList())
        for (fraction in positions) {
            val y = bend.from.y + (bend.to.y - bend.from.y) * fraction
            if (y - halfHeight < 5f || y + halfHeight > size.height - 5f) continue

            val roadTop = y - halfHeight - 16f
            val roadBottom = y + halfHeight + 16f
            val roadRanges = bends.mapNotNull { neighbor ->
                if (neighbor.from.y > roadBottom || neighbor.to.y < roadTop) return@mapNotNull null
                val a = neighbor.xAt(roadTop)
                val b = neighbor.xAt(roadBottom)
                (minOf(a, b) - 16f)..(maxOf(a, b) + 16f)
            }
            val outer = if (bend.opensLeft) left else right
            val inner = if (bend.opensLeft) right else left
            val ideal = (bend.xAt(y) + if (bend.opensLeft) -86f else 86f).coerceIn(left, right)
            for (x in listOf(ideal, outer, (ideal + outer) / 2, inner, (left + right) / 2)) {
                val bounds = Rect(x - halfWidth, y - halfHeight, x + halfWidth, y + halfHeight)
                if (occupied.any { it.overlaps(bounds) }) continue
                if (roadRanges.any { bounds.right > it.start && bounds.left < it.endInclusive }) continue
                occupied += bounds.inflate(5f)
                placements += VillagePlacement(detail, Offset(x, y), scale)
                return true
            }
        }
        return false
    }

    fun placeNear(target: Int, detail: VillageDetail, fraction: Float = .5f, reach: Int = 2) {
        val nearby = bends.indices.filter { abs(it - target) <= reach }.sortedBy { abs(it - target) }
        scales.any { scale -> nearby.any { place(it, detail, fraction, scale) } }
    }

    if (compact) {
        placeNear(0, VillageDetail.TREE, .2f)
        placeNear(0, VillageDetail.RED_FLOWER, .75f)
        placeNear(bends.lastIndex, VillageDetail.BERRIES, .8f)
        placeNear(bends.lastIndex, VillageDetail.GRASS, .65f)
    } else {
        milestones.forEach { (node, detail) ->
            val bend = node.coerceAtMost(bends.lastIndex)
            placeNear(bend, detail, if (node == bend) .3f else .7f)
        }
        placeNear(0, VillageDetail.TREE, -.22f)
        placeNear(bends.lastIndex, VillageDetail.PINE, 1.22f)
        MeadowDetails.forEachIndexed { index, detail ->
            placeNear(index * bends.lastIndex / MeadowDetails.lastIndex, detail, if (index % 2 == 0) .35f else .65f)
        }
        placeNear(bends.size / 3, VillageDetail.BUTTERFLY, .4f)
        placeNear(bends.size * 2 / 3, VillageDetail.BEE, .6f)
        placeNear(bends.size / 5, VillageDetail.KITTEN, .65f)
        placeNear(bends.size * 4 / 5, VillageDetail.PUPPY, .4f)
        placeNear(bends.size / 4, VillageDetail.MUSHROOM, .65f)
        placeNear(bends.size / 2, VillageDetail.ROCK, .35f)
        placeNear(bends.size * 3 / 4, VillageDetail.SNAIL, .65f)
    }
    return placements
}

@Composable
internal fun VillageStickers(details: List<VillagePlacement>, motion: Boolean) {
    val visible = remember(details) { mutableStateMapOf<VillagePlacement, Boolean>() }
    val anyVisible by remember(visible) { derivedStateOf { visible.values.any { it } } }
    val time = rememberStickerTime(motion && anyVisible)
    details.forEachIndexed { index, item ->
        key(item) {
            val detail = item.detail
            val width = detail.width * item.scale
            val height = detail.height * item.scale
            val position = Modifier.absoluteOffset((item.center.x - width / 2f).dp, (item.center.y - height / 2f).dp)
                .size(width.dp, height.dp)
            val movement = if (detail.motion == StickerMotion.STILL) Modifier else Modifier
                .onGloballyPositioned { visible[item] = !it.boundsInWindow().isEmpty }
                .graphicsLayer {
                    moveSticker(detail.motion, if (visible[item] == true) time?.value else null, index * 1.7f)
                }
            StorybookSticker(detail.resource, position.then(movement))
        }
    }
}
