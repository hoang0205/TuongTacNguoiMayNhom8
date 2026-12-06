package vn.edu.uet.learning.ui.overview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.*

internal val OverviewBannerHeight = 200.dp
private val BannerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
private val Weekdays = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật")

@Composable
internal fun OverviewBanner(learnerName: String, rhyme: String?, entrance: Animatable<Float, AnimationVector1D>) {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay((60 - value.second) * 1000L)
        }
    }
    val greeting = when {
        now.hour < 11 -> "Chào buổi sáng"
        now.hour < 18 -> "Chào buổi chiều"
        else -> "Chào buổi tối"
    }
    val welcome = "$greeting, ${learnerName.trim().ifEmpty { "con" }}!"
    val date = "${Weekdays[now.dayOfWeek.ordinal]}, ${now.dayOfMonth} tháng ${now.monthValue}"
    val motion = rememberMotionEnabled()

    MotionViewport(Modifier.fillMaxWidth().height(OverviewBannerHeight).clip(BannerShape)) {
        val animate = rememberDecorationMotion()
        LaunchedEffect(motion, animate) {
            if (!motion) entrance.snapTo(1f)
            else if (animate && entrance.value < 1f) entrance.animateTo(1f, Motion.tweenSpec(300))
        }
        OverviewGardenScene(Modifier.matchParentSize(), entrance.asState(), animate, motion)
        Row(
            Modifier.widthIn(max = 680.dp).fillMaxWidth().fillMaxHeight()
                .padding(start = 21.dp, top = 36.dp, end = 15.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(
                Modifier.weight(1f).graphicsLayer {
                    val progress = if (motion) entrance.value else 1f
                    alpha = progress
                    translationY = (1f - progress) * 8.dp.toPx()
                },
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    welcome, Modifier.semantics { heading() }, color = Ink,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 3, overflow = TextOverflow.Ellipsis
                )
                Text(date, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            MayLetterCloud(rhyme ?: "a", "$greeting, con!", diameter = 96.dp)
        }
    }
}
