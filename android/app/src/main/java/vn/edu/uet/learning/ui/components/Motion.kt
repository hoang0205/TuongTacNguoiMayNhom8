package vn.edu.uet.learning.ui.components

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import vn.edu.uet.learning.ui.Paper
import vn.edu.uet.learning.ui.Effect
import vn.edu.uet.learning.ui.LocalPlayEffect

internal object Motion {
    const val ScreenMillis = 240
    const val PressMillis = 90
    const val CelebrationMillis = 700
    const val CloudInflateMillis = 500
    const val CloudDeflateMillis = 150
    const val CloudFlightMillis = 760
    const val CloudJumpMillis = 155
    const val CardStaggerMillis = 45
    const val PressedScale = .96f

    fun <T> tweenSpec(durationMillis: Int = ScreenMillis, delayMillis: Int = 0): FiniteAnimationSpec<T> =
        tween(durationMillis, delayMillis, FastOutSlowInEasing)

    fun <T> gentleSpring(): FiniteAnimationSpec<T> =
        spring(dampingRatio = .85f, stiffness = Spring.StiffnessMedium)
}

private val LocalMotionEnabled = compositionLocalOf<Boolean?> { null }
private val LocalMotionVisible = compositionLocalOf { true }

@Composable
internal fun MotionSettings(reduceMotion: Boolean = false, content: @Composable () -> Unit) {
    val systemEnabled = observeAnimatorScale()
    CompositionLocalProvider(LocalMotionEnabled provides (systemEnabled && !reduceMotion), content = content)
}

@Composable
internal fun DecorationMotionSetting(enabled: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMotionEnabled provides enabled, content = content)
}

@Composable
private fun observeAnimatorScale(): Boolean {
    val resolver = LocalContext.current.contentResolver
    val key = Settings.Global.ANIMATOR_DURATION_SCALE
    fun enabled() = Settings.Global.getFloat(resolver, key, 1f) != 0f
    var motion by remember(resolver) { mutableStateOf(enabled()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { motion = enabled() }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(key), false, observer)
        motion = enabled()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return motion
}

@Composable
internal fun rememberMotionEnabled(): Boolean = LocalMotionEnabled.current ?: observeAnimatorScale()

@Composable
internal fun rememberDecorationMotion(): Boolean {
    val enabled = rememberMotionEnabled()
    val owner = LocalLifecycleOwner.current
    var resumed by remember(owner) {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    LifecycleResumeEffect(Unit, lifecycleOwner = owner) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    return enabled && resumed && LocalWindowInfo.current.isWindowFocused && LocalMotionVisible.current
}

@Composable
internal fun MotionViewport(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val view = LocalView.current
    var visible by remember { mutableStateOf(false) }
    val parentVisible = LocalMotionVisible.current
    Box(modifier.onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInWindow()
        visible = bounds.width > 0f && bounds.height > 0f &&
            bounds.right > 0f && bounds.bottom > 0f && bounds.left < view.width && bounds.top < view.height
    }, contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalMotionVisible provides (parentVisible && visible)) { content() }
    }
}

@Composable
internal fun Modifier.pressScale(interaction: MutableInteractionSource, enabled: Boolean = true): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val motion = rememberMotionEnabled()
    val scale = animateFloatAsState(
        if (enabled && pressed && motion) Motion.PressedScale else 1f,
        if (motion) Motion.tweenSpec(Motion.PressMillis) else snap(),
        label = "Nhấn"
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

@Composable
internal fun Modifier.bookClickable(
    enabled: Boolean = true,
    effect: Effect = Effect.TAP,
    onClick: () -> Unit
): Modifier {
    val playEffect = LocalPlayEffect.current
    val interaction = remember { MutableInteractionSource() }
    return clickable(
        interactionSource = interaction,
        indication = null,
        enabled = enabled,
        role = Role.Button,
        onClick = {
            playEffect(effect)
            onClick()
        }
    ).pressScale(interaction, enabled)
}

@Composable
internal fun <Screen, Tab> ActiveBookScreen(
    screen: Screen,
    tab: Tab?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val enabled = rememberMotionEnabled()
    val visible = LocalMotionVisible.current
    var previousTab by remember { mutableStateOf<Tab?>(null) }
    key(screen) {
        var entering by remember { mutableStateOf(enabled && tab != null && previousTab != null && previousTab != tab) }
        SideEffect { previousTab = tab }
        Box(modifier, contentAlignment = Alignment.TopCenter) {
            CompositionLocalProvider(LocalMotionVisible provides (visible && !(enabled && entering)), content = content)
            if (enabled && entering) {
                val tint = remember { Animatable(.12f) }
                // Fade a tint over the incoming screen, leaving its content at full opacity.
                Spacer(Modifier.matchParentSize().drawBehind { drawRect(Paper, alpha = tint.value) })
                LaunchedEffect(Unit) {
                    tint.animateTo(0f, Motion.tweenSpec(150))
                    entering = false
                }
            }
        }
    }
}

@Composable
internal fun <T> BookScreenTransition(
    targetState: T,
    modifier: Modifier = Modifier,
    contentKey: (T) -> Any? = { it },
    content: @Composable (T) -> Unit
) {
    val enabled = rememberMotionEnabled()
    AnimatedContent(
        targetState,
        modifier,
        contentAlignment = Alignment.TopCenter,
        transitionSpec = {
            val enter = if (enabled) fadeIn(Motion.tweenSpec()) else EnterTransition.None
            (enter togetherWith ExitTransition.None).using(null)
        },
        contentKey = contentKey,
        label = "Chuyển màn"
    ) { screen ->
        // Only the active screen owns input, BackHandler and audio effects.
        if (contentKey(screen) == contentKey(targetState)) content(screen)
    }
}

@Composable
internal fun RevealBookCard(
    modifier: Modifier = Modifier,
    order: Int = 0,
    content: @Composable () -> Unit
) {
    val enabled = rememberMotionEnabled()
    var shown by rememberSaveable { mutableStateOf(!enabled) }
    val progress = remember { Animatable(if (shown || !enabled) 1f else 0f) }
    val delayMillis = order.coerceIn(0, 2) * Motion.CardStaggerMillis
    LaunchedEffect(enabled) {
        if (enabled && !shown) {
            progress.animateTo(1f, Motion.tweenSpec(delayMillis = delayMillis))
        } else progress.snapTo(1f)
        shown = true
    }
    val reveal = if (shown || !enabled) Modifier else Modifier.graphicsLayer {
        val fraction = progress.value
        alpha = fraction
        translationY = (1f - fraction) * 12.dp.toPx()
    }
    Box(modifier.then(reveal)) { content() }
}
