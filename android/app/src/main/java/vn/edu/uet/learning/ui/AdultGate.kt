package vn.edu.uet.learning.ui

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.random.Random
import vn.edu.uet.learning.ui.components.*

@Composable
internal fun AdultGate(unlockMinutes: Int, onPass: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).widthIn(max = 360.dp).fillMaxWidth(),
            shape = CardShape,
            color = Paper
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BookBackButton(onDismiss)
                    Text("Cổng người lớn", style = MaterialTheme.typography.titleLarge)
                }
                AdultGateViewport(unlockMinutes, onPass, Modifier.fillMaxWidth().weight(1f, fill = false))
            }
        }
    }
}

@Composable
internal fun AdultGateViewport(
    unlockMinutes: Int,
    onPass: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    Box(modifier.bottomScrollFade(Paper) { scroll.canScrollForward }.verticalScroll(scroll),
        contentAlignment = Alignment.TopCenter) {
        AdultGateContent(unlockMinutes, onPass)
    }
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
        Modifier.widthIn(max = 320.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MayCloud(diameter = 72.dp, line = "Nhờ bố mẹ mở nhé.")
            Column {
                Text("Nhờ bố mẹ mở nhé", style = MaterialTheme.typography.bodyMedium)
                Text("$first × $second = ?", Modifier.clearAndSetSemantics {
                    contentDescription = "$first nhân $second bằng bao nhiêu?"
                }, style = MaterialTheme.typography.headlineMedium)
            }
        }
        Box(
            Modifier.fillMaxWidth()
                .background(if (wrong) PinkBg else Soft, ControlShape)
                .border(1.dp, if (wrong) Danger.copy(alpha = .45f) else Line, ControlShape)
                .padding(horizontal = 8.dp, vertical = 4.dp)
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
                if (wrong) "Thử phép tính mới nhé." else answer.ifEmpty { "…" },
                style = MaterialTheme.typography.titleLarge
            )
        }
        repeat(3) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..3).forEach { column ->
                    val number = row * 3 + column
                    SecondaryButton(number.toString(), Modifier.weight(1f), minHeight = 53.dp) { digit(number) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Spacer(Modifier.weight(1f))
            SecondaryButton("0", Modifier.weight(1f), minHeight = 53.dp) { digit(0) }
            SecondaryButton("Xoá", Modifier.weight(1f), enabled = answer.isNotEmpty(), minHeight = 53.dp) {
                answer = answer.dropLast(1)
            }
        }
        Text("Mở trong $unlockMinutes phút", style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}
