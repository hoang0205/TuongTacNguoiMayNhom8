package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.ui.LearnText
import vn.edu.uet.learning.ui.Yel
import vn.edu.uet.learning.ui.components.InkCard
import vn.edu.uet.learning.ui.components.MayBubble
import vn.edu.uet.learning.ui.components.PrimaryButton

@Composable
internal fun CurrentSessionCard(
    session: GeneratedSession?,
    story: PathStory?,
    ready: Boolean,
    onAction: () -> Unit
) {
    InkCard(color = Yel) {
        Text("Hôm nay", style = MaterialTheme.typography.titleLarge)
        when {
            !ready -> MayBubble("Mời người lớn làm bài đầu vào", showMay = false)
            session == null -> MayBubble("Con đã học xong chặng này rồi!", showMay = false)
            else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "${session.displayLabel}, vần ${session.unitId}",
                    style = LearnText.copy(fontSize = 23.sp, lineHeight = 30.sp)
                )
                story?.let {
                    Text("Truyện ${it.title}", style = LearnText.copy(fontSize = 18.sp, lineHeight = 24.sp))
                }
            }
        }
        PrimaryButton(
            if (session != null) "Học tiếp" else "Mở lộ trình",
            Modifier.fillMaxWidth(),
            onClick = onAction
        )
    }
}
