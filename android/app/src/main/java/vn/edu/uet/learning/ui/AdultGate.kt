package vn.edu.uet.learning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.random.Random
import vn.edu.uet.learning.ui.components.MayCloud
import vn.edu.uet.learning.ui.path.AdultHeader

@Composable
internal fun AdultGate(unlockMinutes: Int, onPass: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Paper)) {
            AdultHeader("Cổng người lớn", "Quay lại", onDismiss) { AdultLockedBadge() }
            AdultGateViewport(unlockMinutes, onPass, Modifier.weight(1f).fillMaxWidth(), showStatus = false)
        }
    }
}

@Composable
internal fun AdultLockedBadge() {
    Surface(color = Soft, shape = androidx.compose.foundation.shape.CircleShape) {
        Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
            Text("Đang khoá", style = MaterialTheme.typography.labelMedium, color = Muted)
        }
    }
}

@Composable
internal fun AdultGateViewport(
    unlockMinutes: Int,
    onPass: () -> Unit,
    modifier: Modifier = Modifier,
    showStatus: Boolean = true
) {
    Column(modifier.fillMaxWidth()) {
        if (showStatus) {
            AdultLockedBadgeRow()
        }
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AdultGateContent(unlockMinutes, onPass)
        }
    }
}

@Composable
private fun AdultLockedBadgeRow() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { AdultLockedBadge() }
}

@Composable
private fun AdultGateContent(unlockMinutes: Int, onPass: () -> Unit) {
    var first by rememberSaveable { mutableIntStateOf(Random.nextInt(12, 20)) }
    var second by rememberSaveable { mutableIntStateOf(Random.nextInt(3, 10)) }
    var answer by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    val playEffect = LocalPlayEffect.current
    fun digit(number: Int) {
        wrong = false
        answer += number
        val product = first * second
        if (answer.length == product.toString().length) {
            if (answer.toIntOrNull() == product) {
                onPass()
            } else {
                first = 12 + (first - 12 + Random.nextInt(1, 8)) % 8
                second = Random.nextInt(3, 10)
                answer = ""
                wrong = true
                playEffect(Effect.LOCK)
            }
        }
    }
    Column(
        Modifier.widthIn(max = 360.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MayCloud(diameter = 86.dp, line = "Nhờ bố mẹ mở nhé.")
        Text("Nhờ bố mẹ mở nhé", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Box(
            Modifier.fillMaxWidth().heightIn(min = 68.dp)
                .background(Soft, ControlShape)
                .border(1.5.dp, Ink, ControlShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("$first × $second = ?", Modifier.clearAndSetSemantics {
                contentDescription = "$first nhân $second bằng bao nhiêu?"
            }, style = MaterialTheme.typography.headlineMedium, fontSize = 28.sp, color = Ink)
        }
        Box(
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(if (wrong) PinkBg else Card, ControlShape)
                .border(1.5.dp, if (wrong) Danger else Line, ControlShape)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clearAndSetSemantics {
                    contentDescription = when {
                        wrong -> "Thử phép tính mới nhé."
                        answer.isEmpty() -> "Chưa nhập kết quả"
                        else -> "Kết quả: $answer"
                    }
                    liveRegion = LiveRegionMode.Polite
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                answer.ifEmpty { "…" },
                style = MaterialTheme.typography.titleLarge,
                color = if (answer.isEmpty()) Muted else Ink
            )
        }
        if (wrong) {
            Text("Thử phép tính mới nhé.", style = MaterialTheme.typography.bodySmall, color = Danger,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        repeat(3) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..3).forEach { column ->
                    val number = row * 3 + column
                    GateKey(number.toString(), Modifier.weight(1f)) { digit(number) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Spacer(Modifier.weight(1f))
            GateKey("0", Modifier.weight(1f)) { digit(0) }
            GateKey(null, Modifier.weight(1f), enabled = answer.isNotEmpty()) {
                answer = answer.dropLast(1)
            }
        }
        Text("Mở trong $unlockMinutes phút", style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}


@Composable
private fun GateKey(digit: String?, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        onClick = onClick, modifier = modifier, enabled = enabled, color = Card,
        shape = ControlShape, border = BorderStroke(1.5.dp, Ink)
    ) {
        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            if (digit == null) {
                Box(Modifier.semantics { contentDescription = "Xoá chữ số" }) {
                    LineIcon(Mark.CLOSE, Modifier.size(20.dp), color = if (enabled) Ink else Muted)
                }
            } else {
                Text(digit, style = MaterialTheme.typography.titleLarge, fontSize = 21.sp, color = Ink)
            }
        }
    }
}

@Preview(showBackground = true, name = "Adult Gate")
@Composable
private fun AdultGateViewportPreview() {
    PreviewScreen {
        AdultGateViewport(unlockMinutes = 10, onPass = {}, modifier = Modifier.fillMaxSize().padding(16.dp))
    }
}
