package vn.edu.uet.learning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.R
import vn.edu.uet.learning.ui.components.GardenScene
import vn.edu.uet.learning.ui.components.MotionViewport
import vn.edu.uet.learning.ui.components.SceneSticker
import vn.edu.uet.learning.ui.components.SceneStickers
import vn.edu.uet.learning.ui.components.StickerMotion
import vn.edu.uet.learning.ui.components.rememberDecorationMotion
import vn.edu.uet.learning.ui.components.rememberStickerTime

private val ReadingStickers = listOf(
    SceneSticker(R.drawable.st_buom_cam, .19f, .36f, 46, StickerMotion.BUTTERFLY),
    SceneSticker(R.drawable.st_chim_nho, .83f, .36f, 51),
    SceneSticker(R.drawable.st_hoa_do, .22f, .79f, 39, StickerMotion.SWAY),
    SceneSticker(R.drawable.st_khom_co, .82f, .81f, 44, StickerMotion.SWAY)
)

private val ProgressStickers = listOf(
    SceneSticker(R.drawable.st_cau_vong, .5f, .31f, 116),
    SceneSticker(R.drawable.st_ngoi_sao, .25f, .54f, 43),
    SceneSticker(R.drawable.st_cup_nho, .50f, .66f, 78),
    SceneSticker(R.drawable.st_nhan_dan_tron, .77f, .69f, 49)
)

@Composable
internal fun WelcomeIllustration(page: Int, modifier: Modifier, active: Boolean) {
    when (page) {
        0 -> MotionViewport(modifier) {
            val time = rememberStickerTime(active && rememberDecorationMotion())
            SceneStickers(ReadingStickers, Modifier.matchParentSize(), time)
            Box(
                Modifier.size(height = 65.dp, width = 92.dp)
                    .background(Card, ControlShape).border(2.dp, Ink, ControlShape),
                contentAlignment = Alignment.Center
            ) {
                Text("bàn", color = Ink, style = LearnText.copy(fontSize = 36.sp))
            }
        }
        1 -> GardenScene(modifier, active)
        else -> Box(modifier) {
            SceneStickers(ProgressStickers, Modifier.matchParentSize())
        }
    }
}
