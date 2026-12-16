package vn.edu.uet.learning.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import vn.edu.uet.learning.ui.PreviewScreen
import vn.edu.uet.learning.ui.previewPronunciationSamples
import kotlin.math.PI
import kotlin.math.sin
import vn.edu.uet.learning.ui.Card
import vn.edu.uet.learning.ui.ControlShape
import vn.edu.uet.learning.ui.Grn
import vn.edu.uet.learning.ui.GrnBg
import vn.edu.uet.learning.ui.Ink
import vn.edu.uet.learning.ui.LearnText
import vn.edu.uet.learning.ui.Line
import vn.edu.uet.learning.ui.LineIcon
import vn.edu.uet.learning.ui.Mark
import vn.edu.uet.learning.ui.Meadow
import vn.edu.uet.learning.ui.Muted
import vn.edu.uet.learning.ui.Org
import vn.edu.uet.learning.ui.OrgDark
import vn.edu.uet.learning.ui.Soft
import vn.edu.uet.learning.ui.Yel
import vn.edu.uet.learning.ui.components.PrimaryButton
import vn.edu.uet.learning.ui.components.SecondaryButton
import vn.edu.uet.learning.ui.components.rememberMotionEnabled

@Composable
internal fun NonLaGameEnding(
    roundSize: Int,
    reviewOptions: List<PronunciationSample>,
    selectedReviewIds: List<String>,
    onToggleReview: (String) -> Unit,
    onReview: () -> Unit,
    onReplay: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motionEnabled = rememberMotionEnabled()
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (played || !motionEnabled) 1f else 0f) }
    LaunchedEffect(motionEnabled) {
        if (!motionEnabled || played) {
            progress.snapTo(1f)
        } else {
            played = true
            progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        }
    }

    Column(
        modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FinishArtwork(progress.value)
        Column(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Về đích rồi!", Modifier.semantics { heading() }, color = Ink,
                style = LearnText, textAlign = TextAlign.Center)
            Text("Con đã hoàn thành $roundSize mục đọc!", color = Muted,
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
        if (reviewOptions.isNotEmpty()) {
            ReviewWordPicker(reviewOptions, selectedReviewIds, onToggleReview)
            PrimaryButton(
                "Luyện lại", Modifier.fillMaxWidth(), enabled = selectedReviewIds.isNotEmpty(), onClick = onReview
            )
        }
        FinishActions(onReplay, onDone)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewWordPicker(
    options: List<PronunciationSample>,
    selectedIds: List<String>,
    onToggle: (String) -> Unit
) {
    val atLimit = selectedIds.size >= MAX_REVIEW_WORDS
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Chọn tối đa 2 từ muốn luyện lại", Modifier.semantics { heading() },
            color = Ink, style = MaterialTheme.typography.titleMedium)
        Text(
            if (atLimit) "Đã chọn 2/2 từ. Bỏ chọn một từ để đổi." else "Đã chọn ${selectedIds.size}/2 từ.",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = Muted, style = MaterialTheme.typography.bodySmall
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in options) {
                val selected = option.id in selectedIds
                val enabled = selected || !atLimit
                FilterChip(
                    selected = selected,
                    onClick = { onToggle(option.id) },
                    label = { Text(option.text) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    enabled = enabled,
                    shape = ControlShape,
                    leadingIcon = if (selected) {
                        { LineIcon(Mark.CHECK, Modifier.size(16.dp), OrgDark) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Card,
                        labelColor = Ink,
                        selectedContainerColor = Soft,
                        selectedLabelColor = OrgDark,
                        disabledLabelColor = Muted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = enabled, selected = selected, borderColor = Line,
                        selectedBorderColor = OrgDark, selectedBorderWidth = 1.5.dp
                    )
                )
            }
        }
    }
}

@Composable
internal fun NonLaReviewComplete(count: Int, onReplay: () -> Unit, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Con đã luyện lại xong!", Modifier.semantics { heading() },
                color = Ink, style = LearnText, textAlign = TextAlign.Center)
            Text("Con đã đọc lại $count từ trong câu mới.", color = Muted,
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
        FinishActions(onReplay, onDone)
    }
}

@Composable
private fun FinishActions(onReplay: () -> Unit, onDone: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SecondaryButton("Chơi lại", Modifier.weight(1f), onClick = onReplay)
        SecondaryButton("Xong", Modifier.weight(1f), onClick = onDone)
    }
}

@Composable
private fun FinishArtwork(progress: Float) {
    Canvas(Modifier.fillMaxWidth().height(150.dp).clip(ControlShape).border(1.dp, Line, ControlShape)) {
        val ground = size.height * .81f
        val unit = minOf(1.dp.toPx(), size.width / 180f)
        drawRect(GrnBg)
        drawCircle(Yel, 17 * unit, Offset(size.width * .77f, size.height * .22f))
        drawPath(Path().apply {
            moveTo(0f, ground)
            quadraticTo(size.width * .22f, ground - 85 * unit, size.width * .51f, ground)
            quadraticTo(size.width * .78f, ground - 70 * unit, size.width, ground - 5 * unit)
            lineTo(size.width, ground)
            close()
        }, Meadow)
        drawRect(Soft, Offset(0f, ground), Size(size.width, size.height - ground))
        drawLine(Ink, Offset(0f, ground), Offset(size.width, ground), 1.5f * unit)

        val pole = size.width * .64f
        val flagTop = ground - (28f + 43f * progress) * unit
        drawLine(Ink, Offset(pole, ground), Offset(pole, flagTop), 2 * unit, StrokeCap.Round)
        for (row in 0..1) {
            for (column in 0..2) {
                val color = if ((row + column) % 2 == 0) Org else Card
                drawRect(color, Offset(pole + column * 9 * unit, flagTop + row * 9 * unit), Size(9 * unit, 9 * unit))
            }
        }
        drawRect(Ink, Offset(pole, flagTop), Size(27 * unit, 18 * unit), style = Stroke(unit))

        val arc = sin(progress * PI).toFloat()
        val hatX = size.width * (.21f + .51f * progress)
        val hatY = ground - (4f + arc * 32f) * unit
        drawOval(Ink.copy(alpha = .17f), Offset(hatX - 19 * unit, ground - 2 * unit), Size(38 * unit, 5 * unit))
        drawFinishHat(Offset(hatX, hatY), unit)
        drawSparkles(progress, unit)
    }
}

private fun DrawScope.drawFinishHat(at: Offset, unit: Float) {
    val hat = Path().apply {
        moveTo(at.x - 25 * unit, at.y)
        lineTo(at.x, at.y - 24 * unit)
        lineTo(at.x + 25 * unit, at.y)
        quadraticTo(at.x, at.y + 8 * unit, at.x - 25 * unit, at.y)
        close()
    }
    drawPath(hat, Yel)
    drawPath(hat, Ink, style = Stroke(1.7f * unit, join = StrokeJoin.Round))
    drawLine(Muted, at + Offset(0f, -22 * unit), at + Offset(11 * unit, 0f), 1.1f * unit)
    drawLine(Muted, at + Offset(0f, -22 * unit), at + Offset(-10 * unit, -1 * unit), 1.1f * unit)
    drawCircle(Ink, 1.2f * unit, at + Offset(-5 * unit, -1 * unit))
    drawCircle(Ink, 1.2f * unit, at + Offset(5 * unit, -1 * unit))
}

private val FinishSparkles = listOf(
    Triple(.16f, .34f, Org), Triple(.28f, .22f, Grn),
    Triple(.44f, .32f, Yel), Triple(.59f, .20f, Org),
    Triple(.82f, .50f, Grn), Triple(.91f, .34f, Org)
)

private fun DrawScope.drawSparkles(progress: Float, unit: Float) {
    val reveal = ((progress - .36f) / .64f).coerceIn(0f, 1f)
    if (reveal == 0f) return
    for ((x, y, color) in FinishSparkles) {
        val center = Offset(size.width * x, size.height * y + (1f - reveal) * 10 * unit)
        val radius = (2f + 3f * reveal) * unit
        val sparkle = color.copy(alpha = reveal)
        drawLine(sparkle, center - Offset(radius, 0f), center + Offset(radius, 0f), unit, StrokeCap.Round)
        drawLine(sparkle, center - Offset(0f, radius), center + Offset(0f, radius), unit, StrokeCap.Round)
    }
}

@Preview(showBackground = true, name = "Non La Game Ending")
@Composable
private fun NonLaGameEndingPreview() {
    PreviewScreen {
        val samples = remember { previewPronunciationSamples() }
        NonLaGameEnding(
            roundSize = samples.size,
            reviewOptions = samples,
            selectedReviewIds = listOf(samples.first().id),
            onToggleReview = {},
            onReview = {},
            onReplay = {},
            onDone = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
