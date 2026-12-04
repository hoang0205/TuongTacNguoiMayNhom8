package vn.edu.uet.learning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable internal fun TopBar(spec: TopBarSpec, actions: @Composable () -> Unit) {
    Column {
        Surface(color = Paper) {
            Box(Modifier.fillMaxWidth().statusBarsPadding(), contentAlignment = Alignment.Center) {
                Row(Modifier.widthIn(max = 840.dp).fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        spec.onBack != null -> IconButton(onClick = spec.onBack, modifier = Modifier.semantics { contentDescription = spec.backLabel }) {
                            LineIcon(Mark.BACK)
                        }
                        spec.brand -> Box(Modifier.padding(start = 10.dp).size(40.dp).background(Lilac, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center) { LineIcon(Mark.CLOUD) }
                        else -> Spacer(Modifier.width(10.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 4.dp)) {
                        Text(spec.title, Modifier.semantics { heading() }, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            fontSize = if (spec.brand) 23.sp else 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp)
                        spec.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
                    }
                    actions()
                }
            }
        }
        HorizontalDivider(color = Line)
    }
}
