package vn.edu.uet.learning.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp

private val IntroOutline = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val RouteDashes = Stroke(1.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 7f)))
private fun illustrationPath(data: String) = PathParser().parsePathString(data).toPath()

private val Speaker = illustrationPath("M118,65 H123 L129,60 V76 L123,71 H118 Z")
private val SoundWaves = illustrationPath("M134,63 Q139,68 134,73 M138,60 Q146,68 138,76 M151,42 L156,36 M158,49 L166,47")
private val Hand = illustrationPath(
    "M166,126 Q155,123 149,115 L140,105 Q137,101 140,98 Q143,95 147,99 L154,105 " +
        "L142,82 Q140,77 144,75 Q148,73 151,77 L161,94 L164,91 Q167,89 171,92 " +
        "Q174,88 179,92 Q182,90 186,94 L193,106 Q198,116 191,126 Z"
)
private val MapIsland = illustrationPath(
    "M22,87 Q22,42 70,29 Q100,19 127,33 Q159,19 183,40 Q210,64 199,91 Q189,119 144,121 " +
        "L66,123 Q22,119 22,87 Z"
)
private val MapRoute = illustrationPath("M39,111 C81,117 94,98 78,86 S82,56 118,63 S178,60 181,35")
private val MapGrass = illustrationPath("M145,100 Q143,92 138,91 M145,100 Q146,91 151,89 M46,69 Q44,62 39,59 M46,69 Q48,62 53,59")
private val ProgressCheck = illustrationPath("M163,38 L169,44 L181,31")
private val ProgressSpark = illustrationPath("M195,23 L200,17 M198,31 L205,30")
private val RouteStops = listOf(
    Triple(Offset(53f, 111f), GrnBg, "an"),
    Triple(Offset(106f, 62f), Yel, "at"),
    Triple(Offset(178f, 42f), Card, "om")
)

@Composable
internal fun WelcomeIllustration(page: Int, modifier: Modifier) {
    val text = rememberTextMeasurer()
    val density = LocalDensity.current
    val word = text.measure("bàn", LearnText.copy(fontSize = (37f / density.density / density.fontScale).sp))
    val stopLabels = if (page == 1) RouteStops.map { (_, _, rhyme) ->
        text.measure(rhyme, LearnText.copy(fontSize = (18f / density.density / density.fontScale).sp))
    } else emptyList()

    Canvas(modifier) {
        val fit = minOf(size.width / 220f, size.height / 136f)
        translate((size.width - 220f * fit) / 2f, (size.height - 136f * fit) / 2f) {
            scale(fit, fit, Offset.Zero) {
                when (page) {
                    0 -> {
                        illustrationCard(Offset(26f, 14f), Size(126f, 86f))
                        drawLine(Soft, Offset(38f, 81f), Offset(91f, 81f), 2.5f, StrokeCap.Round)
                        drawText(word, color = Ink, topLeft = Offset(38f, 66f - word.firstBaseline))
                        illustrationCircle(Offset(130f, 68f), 20f, Yel)
                        drawPath(Speaker, Ink)
                        drawPath(SoundWaves, Ink, style = IntroOutline)
                        drawPath(Hand, PinkBg)
                        drawPath(Hand, Ink, style = IntroOutline)
                    }
                    1 -> {
                        drawPath(MapIsland, Meadow)
                        drawPath(MapIsland, Ink, style = IntroOutline)
                        drawPath(MapRoute, Ink, style = Stroke(22f, cap = StrokeCap.Round))
                        drawPath(MapRoute, Soft, style = Stroke(18f, cap = StrokeCap.Round))
                        drawPath(MapRoute, Muted, style = RouteDashes)
                        RouteStops.forEachIndexed { index, (center, color, _) ->
                            illustrationCircle(center, 17f, color)
                            val label = stopLabels[index]
                            drawText(
                                label, color = Ink,
                                topLeft = Offset(center.x - label.size.width / 2f, center.y + 5f - label.firstBaseline)
                            )
                        }
                        drawPath(MapGrass, Grn, style = IntroOutline)
                    }
                    else -> progressIllustration()
                }
            }
        }
    }
}

private fun DrawScope.illustrationCard(at: Offset, dimensions: Size) {
    val corner = CornerRadius(14f)
    drawRoundRect(Ink, at + Offset(4f, 4f), dimensions, corner)
    drawRoundRect(Card, at, dimensions, corner)
    drawRoundRect(Ink, at, dimensions, corner, style = IntroOutline)
}

private fun DrawScope.illustrationCircle(center: Offset, radius: Float, color: Color) {
    drawCircle(color, radius, center)
    drawCircle(Ink, radius, center, style = IntroOutline)
}

private fun DrawScope.progressIllustration() {
    illustrationCard(Offset(33f, 16f), Size(139f, 105f))
    for (y in listOf(42f, 62f, 81f)) drawLine(Soft, Offset(49f, y), Offset(155f, y), 1.5f)
    drawLine(Ink, Offset(49f, 34f), Offset(49f, 104f), 2.5f, StrokeCap.Round)
    drawLine(Ink, Offset(49f, 104f), Offset(155f, 104f), 2.5f, StrokeCap.Round)
    for ((index, x) in listOf(59f, 91f, 123f).withIndex()) {
        val green = listOf(27f, 29f, 39f)[index]
        val yellow = listOf(12f, 21f, 20f)[index]
        val gray = listOf(7f, 8f, 11f)[index]
        drawRect(Grn, Offset(x, 103f - green), Size(19f, green))
        drawRect(Yel, Offset(x, 103f - green - yellow), Size(19f, yellow))
        drawRect(Color(0xFFECD8CA), Offset(x, 103f - green - yellow - gray), Size(19f, gray))
    }
    illustrationCircle(Offset(172f, 38f), 20f, GrnBg)
    drawPath(ProgressCheck, Ink, style = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(ProgressSpark, Ink, style = IntroOutline)
}
