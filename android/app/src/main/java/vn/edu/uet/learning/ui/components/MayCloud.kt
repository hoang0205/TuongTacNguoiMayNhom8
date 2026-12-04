package vn.edu.uet.learning.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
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
import vn.edu.uet.learning.ui.LocalMaySpeech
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
    onHelp: (() -> Unit)? = null
) {
    MotionViewport(modifier) { AnimatedMayCloud(diameter, cheerful, line, speakOnEntry, onHelp) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AnimatedMayCloud(
    diameter: Dp,
    cheerful: Boolean,
    line: String?,
    speakOnEntry: Boolean,
    onHelp: (() -> Unit)?
) {
    val motion = rememberDecorationMotion()
    val speak = LocalMaySpeech.current
    val playEffect = LocalPlayEffect.current
    var lastGesture by remember { mutableLongStateOf(-300L) }
    var smiling by remember { mutableStateOf(false) }
    val large = diameter > 64.dp
    val interaction = remember { MutableInteractionSource() }
    var pressed by remember { mutableStateOf(false) }
    var nextPhrase by rememberSaveable { mutableIntStateOf(0) }
    var phrase by remember { mutableStateOf<String?>(null) }
    var gesture by remember { mutableIntStateOf(0) }
    var held by remember { mutableStateOf(false) }
    var longPress by remember { mutableStateOf(false) }
    var animatedGesture by remember { mutableIntStateOf(0) }
    val flight = remember { Animatable(1f) }
    val jump = remember { Animatable(0f) }
    val inflate = animateFloatAsState(
        if (motion && pressed) 1.2f else 1f,
        if (motion) Motion.tweenSpec(if (pressed) Motion.CloudInflateMillis else Motion.CloudDeflateMillis) else snap(),
        label = "Mây phồng"
    )
    fun celebrate(wasHeld: Boolean, automatic: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!automatic && now - lastGesture < 260L) return
        lastGesture = now
        held = wasHeld
        gesture++
        val currentGesture = gesture
        smiling = large || wasHeld
        if (large && !wasHeld && !automatic) playEffect(Effect.MAY_BOING)
        if (wasHeld && onHelp != null) {
            onHelp()
            return
        }
        val words = if (wasHeld) "Oa!" else line ?: Phrases[nextPhrase++ % Phrases.size]
        phrase = null
        if (large) {
            speak(words) { speaking ->
                if (gesture == currentGesture) phrase = words.takeIf { speaking }
            }
        } else speak(words, null)
    }
    LaunchedEffect(speakOnEntry) {
        if (speakOnEntry && gesture == 0) celebrate(wasHeld = false, automatic = true)
    }
    LaunchedEffect(gesture) {
        if (gesture > 0) {
            delay(Motion.CloudSpeechMillis.toLong())
            smiling = false
        }
    }
    LaunchedEffect(phrase, gesture) {
        if (phrase != null) {
            delay(Motion.CloudSpeechMillis.toLong())
            phrase = null
        }
    }
    LaunchedEffect(gesture, motion) {
        if (!motion) {
            flight.snapTo(1f)
            jump.snapTo(0f)
        }
        if (gesture != animatedGesture) {
            animatedGesture = gesture
            if (motion && (large || held)) coroutineScope {
                launch {
                    flight.snapTo(0f)
                    flight.animateTo(1f, Motion.tweenSpec(Motion.CloudFlightMillis))
                }
                launch {
                    jump.snapTo(0f)
                    if (!held) {
                        jump.animateTo(1f, Motion.tweenSpec(Motion.CloudJumpMillis))
                        jump.animateTo(0f, Motion.gentleSpring())
                    }
                }
            }
        }
    }
    val latestCelebrate by rememberUpdatedState<(Boolean) -> Unit> { celebrate(it) }
    LaunchedEffect(interaction) {
        interaction.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> pressed = true
                is PressInteraction.Release -> {
                    pressed = false
                    if (longPress) latestCelebrate(true)
                    longPress = false
                }
                is PressInteraction.Cancel -> {
                    pressed = false
                    longPress = false
                }
            }
        }
    }

    Box(contentAlignment = Alignment.Center) {
        MayFace(
            Modifier.size(diameter).combinedClickable(
                interactionSource = interaction, indication = null, role = Role.Button,
                onClickLabel = "Nghe Mây nói",
                onLongClickLabel = if (onHelp == null) "Làm Mây phồng lên" else "Mây giúp con",
                onLongClick = {
                    playEffect(Effect.MAY_PUFF)
                    if (pressed) longPress = true else celebrate(true)
                },
                onClick = { celebrate(false) }
            ).semantics { contentDescription = "Mây" }.graphicsLayer {
                scaleX = inflate.value
                scaleY = inflate.value
                translationY = if (motion) -jump.value * 14.dp.toPx() else 0f
            },
            cheerful = cheerful,
            excited = smiling
        )
        if (motion && gesture > 0) {
            Canvas(Modifier.matchParentSize()) {
                val fraction = flight.value
                if (fraction >= 1f) return@Canvas
                val alpha = 1f - fraction
                repeat(if (held) StarDestinations.size else StarDestinations.lastIndex) { index ->
                    val point = center + StarDestinations[index] * (diameter.toPx() * fraction)
                    val radius = (if (index % 2 == 0) 8.dp else 6.dp).toPx()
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
        phrase?.let {
            SpeechBubble(it, Modifier.align(Alignment.BottomCenter).offset(y = 16.dp), tailOnTop = true)
        }
    }
}

@Composable
internal fun MayBubble(text: String, modifier: Modifier = Modifier, spoken: String = text) {
    val speak = LocalMaySpeech.current
    Row(modifier.clickable(role = Role.Button, onClickLabel = "Nghe Mây nói") { speak(spoken, null) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MayFace(Modifier.size(44.dp))
        SpeechBubble(text, Modifier.weight(1f))
    }
}

@Composable
private fun SpeechBubble(text: String, modifier: Modifier, tailOnTop: Boolean = false) {
    val shape = RoundedCornerShape(16.dp)
    Box(modifier) {
        Text(
            text, Modifier.background(Card, shape).border(2.dp, Ink, shape)
                .padding(horizontal = 12.dp, vertical = 7.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = Ink, style = MaterialTheme.typography.bodySmall
        )
        val tailModifier = if (!tailOnTop) Modifier.align(Alignment.CenterStart).offset(x = (-7).dp).size(10.dp, 12.dp)
            else Modifier.align(Alignment.TopCenter).offset(y = (-7).dp).size(14.dp, 10.dp)
        Spacer(tailModifier.drawWithCache {
            val tail = Path().apply {
                if (tailOnTop) {
                    moveTo(0f, size.height)
                    lineTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height)
                } else {
                    moveTo(size.width, 0f)
                    lineTo(0f, size.height / 2f)
                    lineTo(size.width, size.height)
                }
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
private fun MayFace(modifier: Modifier, cheerful: Boolean = false, excited: Boolean = false) {
    Canvas(modifier) {
        val factor = size.minDimension / 64f
        scale(factor, factor, Offset.Zero) {
            translate(0f, 3f) {
                drawPath(CloudShape, Card)
                drawPath(CloudShape, Ink, style = CloudOutline)
                if (excited) drawPath(HappyEyes, Ink, style = CloudOutline)
                else {
                    drawCircle(Ink, 2.6f, Offset(26f, 32f))
                    drawCircle(Ink, 2.6f, Offset(38f, 32f))
                }
                val blush = if (excited) Color(0xFFED849C) else Color(0xFFF7B6C2)
                drawCircle(blush, 3f, Offset(21f, 37f))
                drawCircle(blush, 3f, Offset(43f, 37f))
                drawPath(if (excited || cheerful) HappyMouth else QuietMouth, Ink, style = CloudOutline)
            }
        }
    }
}
