package vn.edu.uet.learning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// brand: top-level screens show the app mark instead of a back arrow.
// adult: screens for caregivers and teachers get a different bar colour and label, so the switch of mode is visible.
internal data class TopBarSpec(
    val title: String,
    val onBack: (() -> Unit)?,
    val adult: Boolean,
    val brand: Boolean = false,
    val subtitle: String? = null,
    val backLabel: String = "Quay lại"
)

internal val AccountTitleBarHeight = 60.dp
internal val ProfileCreatedBarHeight = 40.dp

@Composable
internal fun TopBar(spec: TopBarSpec, actions: @Composable () -> Unit) {
    val account = spec.adult && spec.title != "Cổng người lớn"
    val created = spec.title == "Hồ sơ đã tạo"
    val minHeight = when {
        created -> ProfileCreatedBarHeight
        account -> AccountTitleBarHeight
        else -> 64.dp
    }
    Column {
        Surface(color = Paper) {
            Box(Modifier.fillMaxWidth().statusBarsPadding(), contentAlignment = Alignment.Center) {
                Row(
                    Modifier.widthIn(max = 840.dp).fillMaxWidth().heightIn(min = minHeight)
                        .padding(horizontal = 12.dp, vertical = if (created) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when {
                        spec.onBack != null && account ->
                            AccountIconButton(Mark.BACK, spec.backLabel, onClick = spec.onBack)
                        spec.onBack != null ->
                            IconButton(onClick = spec.onBack, modifier = Modifier.semantics { contentDescription = spec.backLabel }) {
                                LineIcon(Mark.BACK)
                            }
                        spec.brand -> Box(
                            Modifier.padding(start = 10.dp).size(40.dp).background(Lilac, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) { LineIcon(Mark.CLOUD) }
                        !account -> Spacer(Modifier.width(10.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = if (account) 0.dp else 4.dp)) {
                        Text(
                            spec.title, Modifier.semantics { heading() }, color = Ink,
                            maxLines = if (account) 2 else 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (account || spec.brand) 22.sp else 20.sp,
                                lineHeight = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp
                            )
                        )
                        spec.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
                    }
                    actions()
                }
            }
        }
        HorizontalDivider(color = Line)
    }
}

@Composable
internal fun AccountIconButton(mark: Mark, label: String, raised: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(Modifier.padding(end = if (raised) 2.dp else 0.dp, bottom = if (raised) 2.dp else 0.dp)) {
        if (raised) Box(Modifier.matchParentSize().offset(2.dp, 2.dp).background(Ink, shape))
        Box(
            Modifier.size(44.dp).clip(shape).background(Card).border(if (raised) 2.dp else 1.5.dp, Ink, shape)
                .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
            contentAlignment = Alignment.Center
        ) {
            LineIcon(mark, Modifier.size(18.dp), Ink)
        }
    }
}
