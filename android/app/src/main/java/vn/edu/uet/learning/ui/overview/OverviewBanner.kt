package vn.edu.uet.learning.ui.overview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.*

internal val OverviewBannerHeight = 200.dp
private val BannerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
private val Weekdays = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật")

@Composable
internal fun OverviewBanner(learnerName: String, rhyme: String?, entrance: Animatable<Float, AnimationVector1D>) {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay((60 - value.second) * 1000L)
        }
    }
    val greeting = when {
        now.hour < 11 -> "Chào buổi sáng"
        now.hour < 18 -> "Chào buổi chiều"
        else -> "Chào buổi tối"
    }
    val welcome = "$greeting, ${learnerName.trim().ifEmpty { "con" }}!"
    val date = "${Weekdays[now.dayOfWeek.ordinal]}, ${now.dayOfMonth} tháng ${now.monthValue}"
    val motion = rememberMotionEnabled()

    MotionViewport(Modifier.fillMaxWidth().height(OverviewBannerHeight).clip(BannerShape)) {
        val animate = rememberDecorationMotion()
        LaunchedEffect(motion, animate) {
            if (!motion) entrance.snapTo(1f)
            else if (animate && entrance.value < 1f) entrance.animateTo(1f, Motion.tweenSpec(300))
        }
        OverviewGardenScene(Modifier.matchParentSize(), entrance.asState(), animate, motion)
        Row(
            Modifier.widthIn(max = 680.dp).fillMaxWidth().fillMaxHeight()
                .padding(start = 22.dp, end = 18.dp, bottom = 46.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                Modifier.weight(1f).graphicsLayer {
                    val progress = if (motion) entrance.value else 1f
                    alpha = progress
                    translationY = (1f - progress) * 8.dp.toPx()
                },
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    welcome, Modifier.semantics { heading() }, color = Ink,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, lineHeight = 31.sp),
                    maxLines = 3, overflow = TextOverflow.Ellipsis
                )
                Text(date, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            LetterCloud(rhyme ?: "a", welcome, "$greeting, con!", animate)
        }
    }
}

private val LetterCloudShape = PathParser().parsePathString(
    "M22,76 C3,76 1,49 19,45 C19,29 35,19 49,28 C57,17 75,20 80,36 C94,37 99,54 90,65 C87,73 78,76 70,76 Z"
).toPath()
private val CloudArms = PathParser().parsePathString(
    "M22,63 Q31,57 35,65 Q38,72 26,76 M84,61 Q75,57 72,65 Q70,72 82,75"
).toPath()
private val CloudSmile = PathParser().parsePathString("M46,50 Q51,55 56,50").toPath()
private val HappyMouth = PathParser().parsePathString("M45,49 Q51,52 57,49 Q55,59 51,59 Q47,59 45,49 Z").toPath()
private val HappyEyes = PathParser().parsePathString("M32,45 Q36,40 40,45 M62,45 Q66,40 70,45").toPath()
private val CloudStar = PathParser().parsePathString("M0,-8 Q1,-1 7,0 Q1,1 0,8 Q-1,1 -7,0 Q-1,-1 0,-8 Z").toPath()
private val CloudOutline = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val FaceOutline = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)

@Composable
private fun LetterCloud(rhyme: String, greeting: String, fallbackGreeting: String, animate: Boolean) {
    val speak = LocalMaySpeech.current
    val scope = rememberCoroutineScope()
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    var smiling by remember { mutableStateOf(false) }
    val bounce = remember { Animatable(0f) }
    val burst = remember { Animatable(1f) }
    val heldScale = animateFloatAsState(
        if (animate && pressed) 1.15f else 1f,
        if (animate) Motion.tweenSpec(if (pressed) 480 else 150) else snap(),
        label = "Mây phồng lên"
    )
    val phase = if (animate) {
        rememberInfiniteTransition(label = "Mây bồng bềnh").animateFloat(
            0f, (2 * PI).toFloat(), infiniteRepeatable(tween(3_800, easing = LinearEasing)),
            label = "Độ cao của Mây"
        )
    } else null

    LaunchedEffect(animate) {
        if (!animate) {
            bounce.snapTo(0f)
            burst.snapTo(1f)
        }
    }
    Box(
        Modifier.size(100.dp).combinedClickable(
            interactionSource = interactions,
            indication = null,
            role = Role.Button,
            onClickLabel = "Nghe Mây chào",
            onLongClickLabel = "Tung sao cùng Mây",
            onClick = {
                if (!speak(greeting, null) && fallbackGreeting != greeting) speak(fallbackGreeting, null)
                if (!smiling) {
                    smiling = true
                    scope.launch {
                        try {
                            if (animate) {
                                bounce.animateTo(1f, Motion.tweenSpec(145))
                                bounce.animateTo(0f, Motion.tweenSpec(240))
                            }
                            delay(650)
                        } finally {
                            smiling = false
                        }
                    }
                }
            },
            onLongClick = {
                if (animate) scope.launch {
                    burst.snapTo(0f)
                    burst.animateTo(1f, Motion.tweenSpec(650))
                }
            }
        ).semantics { contentDescription = "Mây ôm thẻ chữ $rhyme" }
    ) {
        Box(Modifier.matchParentSize().graphicsLayer {
            translationY = if (animate) (2.5f * sin(phase?.value ?: 0f) - 12f * bounce.value).dp.toPx() else 0f
            val swelling = if (animate && burst.value < 1f) .15f * sin(burst.value * PI.toFloat()) else 0f
            scaleX = heldScale.value + swelling
            scaleY = scaleX
        }) {
            Canvas(Modifier.matchParentSize()) {
                val fit = size.width / 100f
                scale(fit, fit, Offset.Zero) {
                    drawPath(LetterCloudShape, Color.White)
                    drawPath(LetterCloudShape, Ink, style = CloudOutline)
                    drawOval(PinkBg, Offset(23f, 48f), Size(11f, 6f))
                    drawOval(PinkBg, Offset(68f, 48f), Size(11f, 6f))
                    if (smiling) {
                        drawPath(HappyEyes, Ink, style = FaceOutline)
                        drawPath(HappyMouth, OrgDark)
                    } else {
                        drawCircle(Ink, 2.2f, Offset(36f, 44f))
                        drawCircle(Ink, 2.2f, Offset(66f, 44f))
                        drawPath(CloudSmile, Ink, style = FaceOutline)
                    }
                    rotate(-8f, Offset(53f, 70f)) {
                        drawRoundRect(GrnBg, Offset(28f, 54f), Size(50f, 32f), CornerRadius(6f))
                        drawRoundRect(Ink, Offset(28f, 54f), Size(50f, 32f), CornerRadius(6f), style = CloudOutline)
                    }
                    drawPath(CloudArms, Color.White)
                    drawPath(CloudArms, Ink, style = CloudOutline)
                }
            }
            Text(
                rhyme,
                Modifier.align(Alignment.TopCenter).offset(x = 3.dp, y = 55.dp)
                    .graphicsLayer { rotationZ = -8f },
                color = Ink, maxLines = 1,
                style = LearnText.copy(fontSize = if (rhyme.length > 3) 14.sp else 20.sp, lineHeight = 30.sp)
            )
        }
        if (animate) Canvas(Modifier.matchParentSize().graphicsLayer()) {
            val progress = burst.value
            if (progress >= 1f) return@Canvas
            val radius = (32f + progress * 40f).dp.toPx()
            val fit = .9.dp.toPx()
            repeat(7) { index ->
                val angle = index * (2 * PI / 7).toFloat() - progress * .35f
                val point = center + Offset(cos(angle) * radius, sin(angle) * radius * .8f)
                translate(point.x, point.y) {
                    scale(fit, fit, Offset.Zero) {
                        drawPath(CloudStar, Yel, alpha = 1f - progress)
                        drawPath(CloudStar, Ink, alpha = 1f - progress, style = FaceOutline)
                    }
                }
            }
        }
    }
}
