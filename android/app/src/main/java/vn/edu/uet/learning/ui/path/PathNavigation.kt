package vn.edu.uet.learning.ui.path

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.withContext
import vn.edu.uet.learning.ui.Ink
import vn.edu.uet.learning.ui.Muted
import vn.edu.uet.learning.ui.Paper
import vn.edu.uet.learning.ui.components.InteractiveMay
import vn.edu.uet.learning.ui.components.MayFace
import vn.edu.uet.learning.ui.components.rememberDecorationMotion

internal fun PathState.canStudy(hasPlacement: Boolean): Boolean =
    hasPlacement || done.isNotEmpty() || results.isNotEmpty() || activeReviewIds != null || stepProgress > 0

internal fun PathState.nextSession(sessions: List<GeneratedSession>): GeneratedSession? =
    sessions.getOrNull(sessionIndex)?.takeUnless { it.index in done }
        ?: sessions.firstOrNull { it.index !in done }


internal data class OpenPathSession(
    val scope: String,
    val session: GeneratedSession,
    val state: PathState,
    val replay: Boolean = false,
    val savedFrom: PathState = state
)

internal data class PathSnapshot(val pkg: PathPackage, val state: PathState, val hasPlacement: Boolean)

@Composable
internal fun rememberPathSnapshot(scope: String): PathSnapshot? {
    if (LocalInspectionMode.current) {
        return remember(scope) { vn.edu.uet.learning.ui.previewPathSnapshot() }
    }
    val context = LocalContext.current
    var snapshot by remember(context, scope) { mutableStateOf<PathSnapshot?>(null) }
    LaunchedEffect(context, scope) {
        suspend fun reload() {
            snapshot = withContext(Dispatchers.IO) {
                PathSnapshot(
                    PathContentLoader.load(context), PathStore.load(context, scope), PathStore.hasPlacement(context, scope)
                )
            }
        }
        PathStore.remoteChanges.onSubscription {
            if (!PathContentLoader.isLoaded) {
                // The first callback runs before drawing; the next one lets the initial frame through.
                repeat(2) { withFrameNanos { } }
            }
            reload()
        }.collect { changedScope ->
            if (changedScope == scope) reload()
        }
    }
    return snapshot
}

@Composable
internal fun PathLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Đang tải dữ liệu…", style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable
internal fun PathSessionPreparing() {
    val bounce = if (rememberDecorationMotion()) {
        rememberInfiniteTransition(label = "Mây chuẩn bị bài").animateFloat(
            initialValue = 0f,
            targetValue = 8f,
            animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
            label = "Mây nhún"
        )
    } else null
    Box(Modifier.fillMaxSize().background(Paper).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InteractiveMay(diameter = 86.dp, lines = listOf("Mây đang chuẩn bị bài.")) { excited, mouth ->
                MayFace(
                    Modifier.matchParentSize().graphicsLayer { translationY = -(bounce?.value ?: 0f).dp.toPx() },
                    cheerful = true, excited = excited, mouth = mouth
                )
            }
            Text(
                "Mây đang chuẩn bị bài…",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleMedium,
                color = Ink
            )
        }
    }
}

internal fun PathState.withSessionLength(shorten: Boolean?, startingNext: Boolean = false): PathState {
    if (shorten == null || shorten == shortenSession ||
        (!startingNext && (activeReviewIds != null || stepProgress != 0))
    ) return this
    val updated = copy(shortenSession = shorten)
    return updated.copy(step = PathEngine.initialStepForSession(updated))
}
