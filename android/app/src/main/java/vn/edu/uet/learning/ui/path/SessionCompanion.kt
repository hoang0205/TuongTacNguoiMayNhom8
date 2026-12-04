package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import vn.edu.uet.learning.R
import vn.edu.uet.learning.ui.Ink
import vn.edu.uet.learning.ui.Meadow
import vn.edu.uet.learning.ui.Sky
import vn.edu.uet.learning.ui.Yel
import vn.edu.uet.learning.ui.components.SceneSticker
import vn.edu.uet.learning.ui.components.SceneStickers
import vn.edu.uet.learning.ui.components.StorybookSticker

private class StoryInk(data: String, val fill: Color? = null, val stroke: Color? = null, val width: Float = 0f) {
    val path = PathParser().parsePathString(data).toPath()
}

// Paths from the approved story illustrations, drawn in the same 280 by 120 viewport.
private val StoryArtwork = mapOf(
    "chiec_o" to listOf(
        StoryInk("M0 94Q76 72 135 94T280 90V120H0Z", Meadow, stroke = Ink, width = 2f),
        StoryInk("M27 26l-5 10m28 6-5 10m182-20-5 10m27 5-5 10", stroke = Color(0xFF5E95AD), width = 3f),
        StoryInk("M140 19a56 56 0 0 0-56 56q18-16 38 0 18-16 36 0 20-16 38 0a56 56 0 0 0-56-56Z", Yel, stroke = Ink, width = 3f),
        StoryInk("M140 18q-17 16-18 57m18-57q17 16 18 57m-18-10v36c0 13 19 13 19 1", stroke = Ink, width = 3f)
    ),
    "cong_truong" to listOf(
        StoryInk("M0 106h280v14H0z", Meadow),
        StoryInk("M70 96V42l70-26 70 26v54", Color(0xFFFFE0A8), stroke = Ink, width = 3f),
        StoryInk("M100 102V68q40-33 80 0v34", Color(0xFF8CC66A), stroke = Ink, width = 3f),
        StoryInk("M112 64v40m14-47v47m14-50v50m14-47v47m14-40v40M65 43l75-30 75 30", stroke = Ink, width = 3f),
        StoryInk("M47 101h186", stroke = Ink, width = 3f)
    ),
    "khan_len" to listOf(
        StoryInk("M93 29q49-27 94 0l-9 27q-39-19-73 0Z", Color(0xFFE87465), stroke = Ink, width = 3f),
        StoryInk("M131 44l-18 51 27 11 26-55Z", Color(0xFFE87465), stroke = Ink, width = 3f),
        StoryInk("M119 95l-3 12m10-9-4 12m11-9-4 12m-7-39 29 10", stroke = Ink, width = 3f)
    ),
    "que_dan" to listOf(
        StoryInk("m83 98 93-73m15 73-96-73", stroke = Ink, width = 8f),
        StoryInk("M170 23a9 9 0 1 0 18 0a9 9 0 1 0 -18 0Z", Yel, stroke = Ink, width = 3f),
        StoryInk("M84 23a9 9 0 1 0 18 0a9 9 0 1 0 -18 0Z", Yel, stroke = Ink, width = 3f)
    ),
    "cuon_len" to listOf(
        StoryInk("M95 60a37 37 0 1 0 74 0a37 37 0 1 0 -74 0Z", Color(0xFFE87465), stroke = Ink, width = 3f),
        StoryInk("M102 40q35 3 61 36M99 59q38 3 51 31m-26-66q24 11 44 29m-18 40q21 19 67 0", stroke = Ink, width = 3f)
    ),
    "cam_ca" to listOf(
        StoryInk("M114 41h56l-5 53h-46Z", Color(0xFFFFF0D0), stroke = Ink, width = 3f),
        StoryInk("M111 31h62v11h-62Z", Color(0xFFE87465), stroke = Ink, width = 3f),
        StoryInk("M132 68a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z", Color(0xFFEFAB61), stroke = Ink, width = 3f)
    ),
    "rau_cai" to listOf(
        StoryInk("M40 92h201v11H40Z", Color(0xFFB7865C), stroke = Ink, width = 3f),
        StoryInk("M125 91q-43-46-5-51 30 11 17 50 15-57 37-41 20 30-37 43", Color(0xFF98C785), stroke = Ink, width = 3f)
    ),
    "ca_chua" to listOf(
        StoryInk("M111 67a29 29 0 1 0 58 0a29 29 0 1 0 -58 0Z", Color(0xFFE87465), stroke = Ink, width = 3f),
        StoryInk("m140 41-16-12 13 2 6-12 5 13 14 4-15 8Z", Color(0xFF78A65C), stroke = Ink, width = 3f)
    ),
    "binh_tuoi" to listOf(
        StoryInk("M109 48h64v42h-64Z", Color(0xFF8BBDD9), stroke = Ink, width = 3f),
        StoryInk("m108 67-29-25-13 7 42 36m66-31q27-14 27 7t-27 9", stroke = Ink, width = 8f)
    )
)

internal fun sessionStoryPicture(storyId: String): String? = when (storyId) {
    "chiec-o" -> "chiec_o"
    "khan-len" -> "khan_len"
    "be-ca" -> "be_ca"
    "vuon-rau" -> "rau_cai"
    else -> null
}

@Composable
internal fun SessionPictureArt(
    key: String?,
    label: String?,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit
) {
    val illustration = StoryArtwork[key]
    val resource = if (illustration == null) pathPictureResource(key) else 0
    if (key == "ca_vang") {
        StorybookSticker(R.drawable.st_ca_vang,
            if (label == null) modifier else modifier.semantics { contentDescription = label })
    } else if (illustration != null) {
        Canvas(if (label == null) modifier else modifier.semantics { contentDescription = label }) {
            val scale = minOf(size.width / 280f, size.height / 120f)
            withTransform({
                translate((size.width - 280f * scale) / 2f, (size.height - 120f * scale) / 2f)
                scale(scale, scale, pivot = Offset.Zero)
            }) {
                illustration.forEach { layer ->
                    layer.fill?.let { drawPath(layer.path, it) }
                    layer.stroke?.let {
                        drawPath(layer.path, it, style = Stroke(layer.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        }
    } else if (resource != 0) {
        PathIllustrationImage(resource, label, modifier)
    } else {
        fallback()
    }
}

private val StoryGarden = listOf(
    SceneSticker(R.drawable.st_cay_tao, .22f, .51f, 88),
    SceneSticker(R.drawable.st_meo_con, .47f, .66f, 56),
    SceneSticker(R.drawable.st_cho_con, .69f, .65f, 62),
    SceneSticker(R.drawable.st_khom_co, .86f, .80f, 40)
)

private val PondGarden = listOf(
    SceneSticker(R.drawable.st_ao_sen, .45f, .57f, 142),
    SceneSticker(R.drawable.st_ca_vang, .62f, .64f, 60),
    SceneSticker(R.drawable.st_oc_sen, .77f, .79f, 43)
)

@Composable
internal fun SessionStoryVignette(storyId: String, modifier: Modifier = Modifier) {
    val stickers = if (storyId == "be-ca") PondGarden else StoryGarden
    SceneStickers(stickers, modifier.clearAndSetSemantics {})
}

private val SpeakerBody = PathParser().parsePathString("M3.5 9.5H7l5-4v13l-5-4H3.5Z").toPath()
private val SpeakerWaves = PathParser().parsePathString(
    "M16 9a4.2 4.2 0 0 1 0 6M18.6 6.5a7.8 7.8 0 0 1 0 11"
).toPath()

@Composable
internal fun SessionAudioMark(diameter: Dp, color: Color) {
    Canvas(Modifier.size(diameter)) {
        val factor = size.minDimension / 24f
        withTransform({ scale(factor, factor, Offset.Zero) }) {
            val outline = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(SpeakerBody, color)
            drawPath(SpeakerBody, color, style = outline)
            drawPath(SpeakerWaves, color, style = outline)
        }
    }
}

private val SingingFace = PathParser().parsePathString("M9 56Q31 29 61 28L52 54Q33 68 9 56Z").toPath()
private val SingingLines = PathParser().parsePathString("M65 35Q80 23 88 35M66 45Q78 48 86 41M106 40V15L139 8V34").toPath()

@Composable
internal fun SingingIllustration() {
    Canvas(
        Modifier.sessionSurface(Sky, RoundedCornerShape(22.dp), shadowX = 4.dp, shadowY = 4.dp)
            .size(140.dp, 72.dp).padding(horizontal = 18.dp, vertical = 12.dp)
            .semantics { contentDescription = "Minh họa đang hát" }
    ) {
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
