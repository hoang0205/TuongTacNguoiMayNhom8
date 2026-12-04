package vn.edu.uet.learning.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin
import vn.edu.uet.learning.ui.*

private val LetterCloudShape = PathParser().parsePathString(
    "M22,76 C3,76 1,49 19,45 C19,29 35,19 49,28 C57,17 75,20 80,36 C94,37 99,54 90,65 C87,73 78,76 70,76 Z"
).toPath()
private val CloudArms = PathParser().parsePathString(
    "M22,63 Q31,57 35,65 Q38,72 26,76 M84,61 Q75,57 72,65 Q70,72 82,75"
).toPath()
private val CloudSmile = PathParser().parsePathString("M46,50 Q51,55 56,50").toPath()
private val HappyEyes = PathParser().parsePathString("M32,45 Q36,40 40,45 M62,45 Q66,40 70,45").toPath()
private val CloudOutline = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val FaceOutline = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)

@Composable
internal fun MayLetterCloud(
    rhyme: String,
    greeting: String,
    diameter: Dp = 100.dp,
    modifier: Modifier = Modifier
) {
    MotionViewport(modifier) { LetterCloud(rhyme, greeting, diameter) }
}

@Composable
private fun LetterCloud(rhyme: String, greeting: String, diameter: Dp) {
    val color = LocalMayColor.current.fill
    val phase = if (rememberDecorationMotion()) {
        rememberInfiniteTransition(label = "Mây bồng bềnh").animateFloat(
            0f, (2 * PI).toFloat(), infiniteRepeatable(tween(3_800, easing = LinearEasing)),
            label = "Độ cao của Mây"
        )
    } else null
    val textScale = diameter / 100.dp
    InteractiveMay(diameter, listOf(greeting), description = "Mây ôm thẻ chữ $rhyme") { excited, mouth ->
        Box(Modifier.matchParentSize().graphicsLayer {
            translationY = (2.5f * sin(phase?.value ?: 0f)).dp.toPx()
        }) {
            Canvas(Modifier.matchParentSize()) {
                val fit = size.width / 100f
                scale(fit, fit, Offset.Zero) {
                    drawPath(LetterCloudShape, color)
                    drawPath(LetterCloudShape, Ink, style = CloudOutline)
                    drawOval(if (excited) Color(0xFFED849C) else PinkBg, Offset(23f, 48f), Size(11f, 6f))
                    drawOval(if (excited) Color(0xFFED849C) else PinkBg, Offset(68f, 48f), Size(11f, 6f))
                    if (excited) {
                        drawPath(HappyEyes, Ink, style = FaceOutline)
                    } else {
                        drawCircle(Ink, 2.2f, Offset(36f, 44f))
                        drawCircle(Ink, 2.2f, Offset(66f, 44f))
                    }
                    if (mouth > .1f) drawOval(Ink, Offset(46f, 49f), Size(10f, 2f + 4f * mouth))
                    else drawPath(CloudSmile, Ink, style = FaceOutline)
                    rotate(-8f, Offset(53f, 70f)) {
                        drawRoundRect(GrnBg, Offset(28f, 54f), Size(50f, 32f), CornerRadius(6f))
                        drawRoundRect(Ink, Offset(28f, 54f), Size(50f, 32f), CornerRadius(6f), style = CloudOutline)
                    }
                    drawPath(CloudArms, color)
                    drawPath(CloudArms, Ink, style = CloudOutline)
                }
            }
            Text(
                rhyme,
                Modifier.align(Alignment.TopCenter).offset(x = 3.dp * textScale, y = 55.dp * textScale)
                    .graphicsLayer { rotationZ = -8f },
                color = Ink, maxLines = 1,
                style = LearnText.copy(
                    fontSize = (if (rhyme.length > 3) 14.sp else 20.sp) * textScale,
                    lineHeight = 30.sp * textScale
                )
            )
        }
    }
}
