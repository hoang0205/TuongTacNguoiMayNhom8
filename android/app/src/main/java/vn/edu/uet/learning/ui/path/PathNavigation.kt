package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.withContext
import vn.edu.uet.learning.ui.Muted

internal fun PathState.canStudy(hasPlacement: Boolean): Boolean =
    hasPlacement || done.isNotEmpty() || results.isNotEmpty() || activeReviewIds != null || stepProgress > 0

internal fun PathState.nextSession(sessions: List<GeneratedSession>): GeneratedSession? =
    sessions.getOrNull(sessionIndex)?.takeUnless { it.index in done }
        ?: sessions.firstOrNull { it.index !in done }


internal data class PathSnapshot(val pkg: PathPackage, val state: PathState, val hasPlacement: Boolean)

@Composable
internal fun rememberPathSnapshot(scope: String): PathSnapshot? {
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

internal fun PathState.withSessionLength(shorten: Boolean?, startingNext: Boolean = false): PathState {
    if (shorten == null || shorten == shortenSession ||
        (!startingNext && (activeReviewIds != null || stepProgress != 0))
    ) return this
    val updated = copy(shortenSession = shorten)
    return updated.copy(step = PathEngine.initialStepForSession(updated))
}
