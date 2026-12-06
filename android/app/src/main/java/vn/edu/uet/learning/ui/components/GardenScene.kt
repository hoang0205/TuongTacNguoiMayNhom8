package vn.edu.uet.learning.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import vn.edu.uet.learning.R
import vn.edu.uet.learning.ui.Meadow
import vn.edu.uet.learning.ui.Paper
import vn.edu.uet.learning.ui.Sky

private val FarHill = PathParser().parsePathString("M-2 77C53 60 108 64 161 79S264 81 322 62V101H-2Z").toPath()
private val NearHill = PathParser().parsePathString("M-2 88C57 75 114 82 162 87S252 74 322 85V101H-2Z").toPath()
private val NearGreen = Color(0xFFA8D181)
private val WelcomeSky = Brush.verticalGradient(listOf(Color(0xFFF9F5DE), Sky))
private val OverviewSky = Brush.verticalGradient(listOf(Paper, Color(0xFFFDE3CC)))

private val GardenStickers = listOf(
    SceneSticker(R.drawable.st_dam_may, .23f, .23f, 62, StickerMotion.CLOUD),
    SceneSticker(R.drawable.st_mat_troi_cuoi, .85f, .27f, 64, StickerMotion.SUN),
    SceneSticker(R.drawable.st_cay_tao, .18f, .66f, 88),
    SceneSticker(R.drawable.st_coi_xay_gio, .76f, .64f, 80),
    SceneSticker(R.drawable.st_cau_go, .49f, .79f, 82),
    SceneSticker(R.drawable.st_khom_hoa, .16f, .84f, 48, StickerMotion.SWAY),
    SceneSticker(R.drawable.st_buom_cam, .38f, .38f, 43, StickerMotion.BUTTERFLY),
    SceneSticker(R.drawable.st_ong, .63f, .43f, 42, StickerMotion.BEE),
    SceneSticker(R.drawable.st_khom_co, .89f, .84f, 47, StickerMotion.SWAY)
)

private val BannerSkyStickers = listOf(
    SceneSticker(R.drawable.st_dam_may, .17f, .15f, 68, StickerMotion.CLOUD, .7f),
    SceneSticker(R.drawable.st_dam_may, .56f, .15f, 56, StickerMotion.CLOUD, .58f),
    SceneSticker(R.drawable.st_mat_troi_cuoi, .86f, .19f, 72, StickerMotion.SUN)
)

private val BannerMeadowStickers = listOf(
    SceneSticker(R.drawable.st_hoa_tim, .08f, .83f, 40, StickerMotion.SWAY),
    SceneSticker(R.drawable.st_khom_co, .25f, .92f, 40, StickerMotion.SWAY),
    SceneSticker(R.drawable.st_buom_tim, .59f, .82f, 36, StickerMotion.BUTTERFLY),
    SceneSticker(R.drawable.st_khom_co, .76f, .92f, 42, StickerMotion.SWAY),
    SceneSticker(R.drawable.st_hoa_vang, .93f, .83f, 40, StickerMotion.SWAY)
)

@Composable
internal fun GardenScene(modifier: Modifier = Modifier, active: Boolean = true) {
    MotionViewport(modifier.clipToBounds()) {
        val time = rememberStickerTime(active && rememberDecorationMotion())
        Spacer(Modifier.matchParentSize().drawWithCache {
            onDrawBehind { drawRect(WelcomeSky) }
        })
        GardenHill(FarHill, Meadow, Modifier.matchParentSize())
        GardenHill(NearHill, NearGreen, Modifier.matchParentSize())
        SceneStickers(GardenStickers, Modifier.matchParentSize(), time)
    }
}

@Composable
internal fun OverviewGardenScene(modifier: Modifier, entrance: State<Float>, animate: Boolean, motion: Boolean) {
    val time = rememberStickerTime(animate)
    Box(modifier) {
        Spacer(Modifier.matchParentSize().drawWithCache {
            onDrawBehind { drawRect(OverviewSky) }
        })
        GardenHill(FarHill, Meadow, Modifier.matchParentSize())
        SceneStickers(BannerSkyStickers, Modifier.matchParentSize(), time)
        Box(Modifier.matchParentSize().graphicsLayer {
            translationY = if (motion) (1f - entrance.value) * 28.dp.toPx() else 0f
        }) {
            GardenHill(NearHill, NearGreen, Modifier.matchParentSize())
            SceneStickers(BannerMeadowStickers, Modifier.matchParentSize(), time)
        }
    }
}

@Composable
private fun GardenHill(hill: Path, color: Color, modifier: Modifier) {
    Spacer(modifier.drawWithCache {
        val scaleX = size.width / 320f
        val scaleY = size.height / 100f
        onDrawBehind { scale(scaleX, scaleY, Offset.Zero) { drawPath(hill, color) } }
    })
}
