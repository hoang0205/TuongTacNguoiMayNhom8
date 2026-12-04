package vn.edu.uet.learning.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.edu.uet.learning.ui.Card
import vn.edu.uet.learning.ui.Ink
import vn.edu.uet.learning.ui.Effect
import vn.edu.uet.learning.ui.LocalMayColor
import vn.edu.uet.learning.ui.LocalMaySpeech
import vn.edu.uet.learning.ui.LocalStopMaySpeech
import vn.edu.uet.learning.ui.LocalPlayEffect
import vn.edu.uet.learning.ui.Yel
import kotlin.math.cos
import kotlin.math.sin

private val Phrases = listOf("Chào con!", "Học vui nhé!", "Mây nhột quá!")
private val CloudShape = PathParser().parsePathString(
    "M14 44a10 10 0 0 1 2-20 14 14 0 0 1 27-4 11 11 0 0 1 7 21z"
).toPath()
private val HappyEyes = PathParser().parsePathString("M23 32q3-5 6 0m6 0q3-5 6 0").toPath()
private val HappyMouth = PathParser().parsePathString("M25 37q7 7 14 0").toPath()
private val QuietMouth = PathParser().parsePathString("M28 39q4 3 8 0").toPath()

private val StarDestinations = listOf(
    Offset(-.63f, -.38f), Offset(-.38f, -.62f), Offset(.24f, -.68f), Offset(.56f, -.40f), Offset(.65f, .04f)
)
private val CloudOutline = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val CloudStar = Path().apply {
    repeat(10) { tip ->
        val angle = tip * Math.PI / 5 - Math.PI / 2
        val radius = if (tip % 2 == 0) 1f else .47f
        val x = cos(angle).toFloat() * radius
        val y = sin(angle).toFloat() * radius
        if (tip == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
internal fun MayCloud(
    modifier: Modifier = Modifier,
    diameter: Dp = 108.dp,
    cheerful: Boolean = false,
    line: String? = null,
    speakOnEntry: Boolean = false,
    lines: List<String> = if (line == null) Phrases else listOf(line)
) {
    MotionViewport(modifier) {
        InteractiveMay(diameter, lines, speakOnEntry = speakOnEntry) { excited, mouth ->
            MayFace(Modifier.matchParentSize(), cheerful, excited, mouth)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun InteractiveMay(
    diameter: Dp,
    lines: List<String>,
    description: String = "Mây",
    speakOnEntry: Boolean = false,
    content: @Composable BoxScope.(excited: Boolean, mouth: Float) -> Unit
) {
    val motion = rememberDecorationMotion()
    val speak = LocalMaySpeech.current
    val stop = LocalStopMaySpeech.current
    val playEffect = LocalPlayEffect.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var nextPhrase by rememberSaveable { mutableIntStateOf(0) }
    var speaking by remember { mutableStateOf(false) }
    var smiling by remember { mutableStateOf(false) }
    var gesture by remember { mutableIntStateOf(0) }
    var held by remember { mutableStateOf(false) }
    val flight = remember { Animatable(1f) }
    val jump = remember { Animatable(0f) }
    val mouth = remember { Animatable(0f) }
    val inflate = animateFloatAsState(
        if (motion && (pressed || held && smiling)) 1.2f else 1f,
        if (motion) Motion.tweenSpec(if (pressed) Motion.CloudInflateMillis else Motion.CloudDeflateMillis) else snap(),
        label = "Mây phồng"
    )

    fun react(wasHeld: Boolean, automatic: Boolean = false) {
        held = wasHeld
        gesture++
        smiling = true
        if (!automatic) playEffect(if (wasHeld) Effect.MAY_PUFF else Effect.MAY_BOING)
        if (speaking && !wasHeld) {
            stop()
            return
        }
        val words = when {
            wasHeld -> "Oa!"
            automatic -> lines.first()
            else -> lines[nextPhrase % lines.size].also { nextPhrase = (nextPhrase + 1) % lines.size }
        }
        speak(words) { speaking = it }
    }

    val latestStop by rememberUpdatedState(stop)
    DisposableEffect(Unit) {
        onDispose { if (speaking) latestStop() }
    }
    LaunchedEffect(speakOnEntry) {
        if (speakOnEntry && gesture == 0) react(wasHeld = false, automatic = true)
    }
    LaunchedEffect(gesture) {
        if (gesture > 0) {
            delay(Motion.CloudFlightMillis.toLong())
            smiling = false
            held = false
        }
    }
    LaunchedEffect(speaking, motion) {
        mouth.snapTo(0f)
        while (speaking && motion) {
            mouth.animateTo(1f, Motion.tweenSpec(125))
            mouth.animateTo(0f, Motion.tweenSpec(155))
        }
    }
    LaunchedEffect(gesture, motion) {
        flight.snapTo(1f)
        jump.snapTo(0f)
        if (motion && gesture > 0 && smiling) coroutineScope {
            launch {
                flight.snapTo(0f)
                flight.animateTo(1f, Motion.tweenSpec(Motion.CloudFlightMillis))
            }
            if (!held) launch {
                jump.animateTo(1f, Motion.tweenSpec(Motion.CloudJumpMillis))
                jump.animateTo(0f, Motion.gentleSpring())
            }
        }
    }

    Box(
        Modifier.size(diameter).combinedClickable(
            interactionSource = interaction, indication = null, role = Role.Button,
            onClickLabel = if (speaking) "Dừng Mây nói" else "Nghe Mây nói",
            onLongClickLabel = "Tung sao cùng Mây",
            onLongClick = { react(true) },
            onClick = { react(false) }
        ).semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.matchParentSize().graphicsLayer {
            scaleX = inflate.value
            scaleY = inflate.value
            translationY = if (motion) -jump.value * minOf(14.dp, diameter / 6).toPx() else 0f
        }) {
            content(smiling || speaking, if (motion && speaking) mouth.value else 0f)
        }
        if (motion && gesture > 0) {
            Canvas(Modifier.matchParentSize()) {
                val fraction = flight.value
                if (fraction >= 1f) return@Canvas
                val alpha = 1f - fraction
                repeat(if (held) StarDestinations.size else StarDestinations.lastIndex) { index ->
                    val point = center + StarDestinations[index] * (diameter.toPx() * fraction)
                    val starSize = diameter / if (index % 2 == 0) 11 else 15
                    val radius = starSize.coerceIn(3.dp, 8.dp).toPx()
                    translate(point.x, point.y) {
                        rotate(fraction * (index - 2) * 28f, Offset.Zero) {
                            scale(radius, radius, Offset.Zero) {
                                drawPath(CloudStar, Yel, alpha = (1.3f * alpha).coerceAtMost(1f))
                                drawPath(CloudStar, Ink, alpha = alpha, style = Stroke(1.dp.toPx() / radius))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MayBubble(text: String, modifier: Modifier = Modifier, spoken: String = text, showMay: Boolean = true) {
    // A screen shows only one Mây. When the screen already has one, pass showMay = false:
    // the bubble keeps its tail and tapping it reads the text aloud instead of drawing a second cloud.
    if (!showMay) {
        val speak = LocalMaySpeech.current
        SpeechBubble(text, modifier.clickable(onClickLabel = "Nghe Mây nói") { speak(spoken, null) })
        return
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MayCloud(diameter = 48.dp, line = spoken)
        SpeechBubble(text, Modifier.weight(1f))
    }
}

@Composable
private fun SpeechBubble(text: String, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Box(modifier) {
        Text(
            text, Modifier.background(Card, shape).border(2.dp, Ink, shape)
                .padding(horizontal = 12.dp, vertical = 7.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = Ink, style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.align(Alignment.CenterStart).offset(x = (-7).dp).size(10.dp, 12.dp).drawWithCache {
            val tail = Path().apply {
                moveTo(size.width, 0f)
                lineTo(0f, size.height / 2f)
                lineTo(size.width, size.height)
            }
            val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind {
                drawPath(tail, Card)
                drawPath(tail, Ink, style = stroke)
            }
        })
    }
}

@Composable
internal fun MayFace(modifier: Modifier, cheerful: Boolean, excited: Boolean, mouth: Float) {
    val color = LocalMayColor.current.fill
    Canvas(modifier) {
        val factor = size.minDimension / 64f
        scale(factor, factor, Offset.Zero) {
            translate(0f, 3f) {
                drawPath(CloudShape, color)
                drawPath(CloudShape, Ink, style = CloudOutline)
                if (excited) drawPath(HappyEyes, Ink, style = CloudOutline)
                else {
                    drawCircle(Ink, 2.6f, Offset(26f, 32f))
                    drawCircle(Ink, 2.6f, Offset(38f, 32f))
                }
                val blush = if (excited) Color(0xFFED849C) else Color(0xFFF7B6C2)
                drawCircle(blush, 3f, Offset(21f, 37f))
                drawCircle(blush, 3f, Offset(43f, 37f))
                if (mouth > .1f) {
                    val height = 2f + 5f * mouth
                    drawOval(Ink, Offset(27f, 38f), Size(10f, height))
                } else {
                    drawPath(if (excited || cheerful) HappyMouth else QuietMouth, Ink, style = CloudOutline)
                }
            }
        }
    }
}
