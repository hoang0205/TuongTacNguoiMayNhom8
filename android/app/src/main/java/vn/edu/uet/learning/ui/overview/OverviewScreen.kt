package vn.edu.uet.learning.ui.overview

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.*
import vn.edu.uet.learning.ui.path.*

@Composable
internal fun OverviewScreen(
    scope: String,
    learnerName: String,
    onPath: () -> Unit,
    onStartSession: () -> Unit,
    showStatus: Boolean,
    status: @Composable ColumnScope.() -> Unit
) {
    val snapshot = rememberPathSnapshot(scope)
    // Wait for the full list before measuring with a restored scroll position.
    val list = if (snapshot == null) remember { LazyListState() } else rememberLazyListState()
    val sessions = remember(snapshot) {
        snapshot?.let { PathEngine.buildSessions(it.pkg, it.state) }.orEmpty()
    }
    val current = snapshot?.state?.nextSession(sessions)
    val entrance = remember { Animatable(0f) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().bottomScrollFade(Paper) { list.canScrollForward },
            state = list,
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "garden") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    OverviewBanner(
                        learnerName, current?.let { snapshot?.pkg?.unit(it.unitId)?.rhyme }, entrance
                    )
                    if (snapshot != null) {
                        val ready = snapshot.state.canStudy(snapshot.hasPlacement)
                        Column(OverviewContent.padding(top = OverviewBannerHeight - 16.dp)) {
                            CurrentSessionCard(
                                session = current.takeIf { ready },
                                story = current?.takeIf { ready }?.let { snapshot.pkg.story(it.storyId) },
                                ready = ready,
                                onAction = if (ready && current != null) onStartSession else onPath
                            )
                        }
                    }
                }
            }
            if (showStatus) item(key = "status") { Column(OverviewContent, content = status) }
            if (snapshot != null) overviewProgress(snapshot, sessions, current)
        }
        if (snapshot == null) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(8.dp).size(8.dp).background(Org, CircleShape)
                    .semantics {
                        contentDescription = "Đang tải tiến độ"
                        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                    }
            )
        }
    }
}

private val OverviewContent = Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 22.dp)

private fun LazyListScope.overviewProgress(
    snapshot: PathSnapshot,
    sessions: List<GeneratedSession>,
    current: GeneratedSession?
) {
    val (pkg, state, hasPlacement) = snapshot
    val ready = state.canStudy(hasPlacement)
    val completed = sessions.count { it.index in state.done }
    val baseSessions = sessions.filterNot { it.isInserted }
    val baseDone = baseSessions.count { it.index in state.done }
    val earned = baseSessions.groupBy { it.unitId }.filterValues { group -> group.all { it.index in state.done } }.keys
    val stars = state.stars
    val independent = state.results.count { it.observation == Observation.YES && it.transfer }
    val unitSessions = baseSessions.distinctBy { it.unitId }

    item(key = "activity") {
        RevealBookCard(OverviewContent, order = 1) {
            MotionViewport(Modifier.fillMaxWidth()) {
                val enabled = rememberDecorationMotion()
                DecorationMotionSetting(enabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) { PathActivityCard(state) }
                }
            }
        }
    }
    item(key = "numbers") {
        RevealBookCard(OverviewContent, order = 2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                OverviewNumber(completed, "buổi đã xong", Modifier.weight(1f))
                OverviewNumber(stars, "sao", Modifier.weight(1f))
                OverviewNumber(independent, "tiếng tự đọc", Modifier.weight(1f))
            }
        }
    }
    item(key = "chapter") {
        RevealBookCard(OverviewContent, order = 0) {
            InfoCard(color = Card, outline = Line) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Chặng 1", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    Text("$baseDone/${baseSessions.size} buổi", style = MaterialTheme.typography.bodySmall)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    unitSessions.forEach { session ->
                        val rhyme = pkg.unit(session.unitId).rhyme
                        val status = when (session.unitId) {
                            in earned -> "Đã xong"
                            current?.unitId -> if (ready) "Đang học" else "Chưa học"
                            else -> "Chưa học"
                        }
                        val shape = RoundedCornerShape(12.dp)
                        Text(
                            rhyme,
                            Modifier.weight(1f)
                                .background(when (status) {
                                    "Đã xong" -> GrnBg
                                    "Đang học" -> Yel
                                    else -> Paper
                                }, shape)
                                .border(1.dp, Line, shape)
                                .padding(vertical = 3.dp)
                                .clearAndSetSemantics { contentDescription = "Vần $rhyme, $status" },
                            textAlign = TextAlign.Center,
                            style = LearnText.copy(fontSize = 23.sp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { baseDone.toFloat() / baseSessions.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = Grn,
                    trackColor = Soft,
                    drawStopIndicator = {}
                )
            }
        }
    }
    item(key = "stickers") {
        RevealBookCard(OverviewContent, order = 1) {
            InfoCard(color = Card, outline = Line) {
                Text("Nhãn dán", style = MaterialTheme.typography.titleLarge)
                if (earned.isEmpty()) {
                    MayBubble("Học xong một vần để nhận nhãn dán nhé!")
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        earned.forEach { id ->
                            val rhyme = pkg.unit(id).rhyme
                            Column(
                                Modifier.weight(1f).background(Yel, ControlShape).border(1.dp, Ink, ControlShape)
                                    .padding(vertical = 6.dp).clearAndSetSemantics { contentDescription = "Nhãn dán vần $rhyme" },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                LineIcon(Mark.STAR, Modifier.size(24.dp), OrgDark)
                                Text(rhyme, style = LearnText)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewNumber(total: Int, label: String, modifier: Modifier) {
    Column(
        modifier.heightIn(min = 104.dp).background(Card, ControlShape).border(1.dp, Line, ControlShape)
            .padding(horizontal = 4.dp, vertical = 9.dp)
            .clearAndSetSemantics { contentDescription = "$total $label" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            total.toString(),
            style = MaterialTheme.typography.headlineMedium, color = OrgDark
        )
        Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}
