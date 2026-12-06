package vn.edu.uet.learning.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext

// These nodpi resources have no configuration variants. Keep decoded images across tab switches.
private val stickerBitmaps = ConcurrentHashMap<Int, ImageBitmap>()
@OptIn(ExperimentalCoroutinesApi::class)
private val stickerDecoder = Dispatchers.IO.limitedParallelism(2)

@Composable
internal fun StorybookSticker(@DrawableRes resource: Int, modifier: Modifier = Modifier, alpha: Float = 1f) {
    val resources = LocalContext.current.resources
    val bitmap = remember(resource) { mutableStateOf(stickerBitmaps[resource]) }
    val image = bitmap.value
    if (image == null) {
        LaunchedEffect(resource, resources) {
            bitmap.value = withContext(stickerDecoder) {
                stickerBitmaps.computeIfAbsent(resource) {
                    ImageBitmap.imageResource(resources, it).also { decoded -> decoded.prepareToDraw() }
                }
            }
        }
        Spacer(modifier)
    } else {
        Image(image, contentDescription = null, modifier = modifier, alpha = alpha)
    }
}

private const val Turn = 6.2831855f

@Composable
internal fun rememberStickerTime(active: Boolean): State<Float>? {
    if (!active) return null
    return rememberInfiniteTransition(label = "Tranh chuyển động").animateFloat(
        initialValue = 0f,
        targetValue = 48f,
        animationSpec = infiniteRepeatable(tween(48_000, easing = LinearEasing)),
        label = "Nhịp khu vườn"
    )
}

internal enum class StickerMotion { STILL, SWAY, BUTTERFLY, BEE, SUN, CLOUD, FLAME }

internal fun GraphicsLayerScope.moveSticker(motion: StickerMotion, seconds: Float?, phase: Float = 0f) {
    val t = seconds ?: 0f
    fun wave(cycles: Int) = sin(t * Turn * cycles / 48f + phase)

    if (motion == StickerMotion.SWAY || motion == StickerMotion.FLAME) {
        transformOrigin = TransformOrigin(.5f, .94f)
    }
    rotationZ = if (seconds == null) 0f else when (motion) {
        StickerMotion.SWAY -> 4f * wave(16)
        StickerMotion.BUTTERFLY -> 10f * wave(8)
        StickerMotion.BEE -> 9f * wave(24)
        StickerMotion.SUN -> t * 360f / 48f
        StickerMotion.FLAME -> 5f * wave(28)
        else -> 0f
    }
    translationX = if (seconds == null) 0f else when (motion) {
        StickerMotion.BUTTERFLY -> 6.dp.toPx() * wave(8)
        StickerMotion.BEE -> 4.dp.toPx() * wave(12)
        StickerMotion.CLOUD -> 16.dp.toPx() * wave(1)
        else -> 0f
    }
    translationY = if (seconds == null) 0f else when (motion) {
        StickerMotion.BUTTERFLY -> 5.dp.toPx() * wave(16)
        StickerMotion.BEE -> 5.dp.toPx() * wave(36)
        else -> 0f
    }
    scaleY = if (seconds != null && motion == StickerMotion.SUN) 1f + .06f * wave(8) else 1f
    scaleX = if (seconds != null && motion == StickerMotion.BUTTERFLY) .38f + .62f * abs(wave(192)) else scaleY
}

internal data class SceneSticker(
    @DrawableRes val resource: Int,
    val x: Float,
    val y: Float,
    val diameter: Int,
    val motion: StickerMotion = StickerMotion.STILL,
    val alpha: Float = 1f
)

@Composable
internal fun SceneStickers(stickers: List<SceneSticker>, modifier: Modifier, time: State<Float>? = null) {
    Layout(modifier = modifier, content = {
        stickers.forEachIndexed { index, sticker ->
            val movement = if (time == null || sticker.motion == StickerMotion.STILL) Modifier
            else Modifier.graphicsLayer { moveSticker(sticker.motion, time.value, phase = index * 1.7f) }
            StorybookSticker(sticker.resource, movement, sticker.alpha)
        }
    }) { children, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val images = children.mapIndexed { index, child ->
            val diameter = stickers[index].diameter.dp.roundToPx().coerceAtMost(minOf(width, height))
            child.measure(Constraints.fixed(diameter, diameter))
        }
        layout(width, height) {
            images.forEachIndexed { index, image ->
                val sticker = stickers[index]
                image.place((width * sticker.x - image.width / 2f).roundToInt(),
                    (height * sticker.y - image.height / 2f).roundToInt())
            }
        }
    }
}
