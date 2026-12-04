package vn.edu.uet.learning.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import vn.edu.uet.learning.ui.Card
import vn.edu.uet.learning.ui.Effect
import vn.edu.uet.learning.ui.Ink
import vn.edu.uet.learning.ui.LocalPlayEffect
import vn.edu.uet.learning.ui.Muted

@Composable
@Suppress("DEPRECATION")
internal fun BookBottomSheet(
    onDismissRequest: () -> Unit,
    containerColor: Color = Card,
    content: @Composable ColumnScope.(closeThen: (() -> Unit) -> Unit) -> Unit
) {
    val playEffect by rememberUpdatedState(LocalPlayEffect.current)
    val visibility = remember { MutableTransitionState(false).apply { targetState = true } }
    var afterClose by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun closeThen(action: () -> Unit) {
        if (afterClose != null) return
        afterClose = action
        visibility.targetState = false
    }
    val dismiss = { closeThen(onDismissRequest) }
    val motion = rememberMotionEnabled()
    DisposableEffect(Unit) {
        playEffect(Effect.SHEET_OPEN)
        onDispose { playEffect(Effect.SHEET_CLOSE) }
    }
    LaunchedEffect(visibility.isIdle, visibility.currentState, afterClose) {
        if (visibility.isIdle && !visibility.currentState) afterClose?.invoke()
    }

    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false
        )
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window?.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= 29) window?.isNavigationBarContrastEnforced = false
        }
        AnimatedVisibility(
            visibleState = visibility,
            modifier = Modifier.fillMaxSize(),
            enter = EnterTransition.None,
            exit = ExitTransition.None
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.matchParentSize()
                        .animateEnterExit(
                            enter = if (motion) fadeIn(Motion.tweenSpec()) else EnterTransition.None,
                            exit = if (motion) fadeOut(Motion.tweenSpec()) else ExitTransition.None
                        )
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = .32f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = dismiss
                        )
                        .clearAndSetSemantics {}
                )
                Box(
                    Modifier.matchParentSize().statusBarsPadding().imePadding(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().animateEnterExit(
                            enter = if (motion) slideInVertically(Motion.gentleSpring()) { it } else EnterTransition.None,
                            exit = if (motion) slideOutVertically(Motion.tweenSpec()) { it } else ExitTransition.None
                        ),
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        color = containerColor,
                        contentColor = Ink
                    ) {
                        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
                            BookSheetHandle(Modifier.align(Alignment.CenterHorizontally), dismiss)
                            content(::closeThen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookSheetHandle(modifier: Modifier, onDismiss: () -> Unit) {
    val dismiss by rememberUpdatedState(onDismiss)
    Box(
        modifier.size(80.dp, 44.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onDismiss
            )
            .semantics { contentDescription = "Đóng tấm trượt" }
            // Keep drag recognition off the sheet content and its action buttons.
            .pointerInput(Unit) {
                val dismissDistance = 40.dp.toPx()
                var distance = 0f
                detectVerticalDragGestures(
                    onDragStart = { distance = 0f },
                    onDragEnd = { if (distance >= dismissDistance) dismiss() }
                ) { change, delta ->
                    change.consume()
                    distance += delta
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(32.dp, 4.dp).background(Muted.copy(alpha = .55f), CircleShape))
    }
}

internal fun Modifier.bottomScrollFade(color: Color, canScrollForward: () -> Boolean): Modifier =
    drawWithCache {
        val fadeHeight = 16.dp.toPx().coerceAtMost(size.height)
        val fadeTop = size.height - fadeHeight
        val brush = Brush.verticalGradient(
            colors = listOf(color.copy(alpha = 0f), color),
            startY = fadeTop,
            endY = size.height
        )
        onDrawWithContent {
            drawContent()
            if (fadeHeight > 0f && canScrollForward()) {
                drawRect(brush, topLeft = Offset(0f, fadeTop), size = Size(size.width, fadeHeight))
            }
        }
    }
