package vn.edu.uet.learning.ui.path

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.BookBottomSheet
import vn.edu.uet.learning.ui.components.MayBubble
import vn.edu.uet.learning.ui.components.SecondaryButton

internal enum class PathBuddy(val colorLabel: String, val backdrop: Color) {
    MAY("Kem", Card),
    BONG("Xanh ngọc", Color(0xFFDCF3EE)),
    DOM("Hồng", Color(0xFFFDE7EF));

    companion object {
        private const val PREFS = "path_companion"

        fun preferenceKey(scope: String, session: GeneratedSession): String =
            "$scope/${session.baseNumber}/${session.isInserted}"

        fun load(context: Context, key: String): PathBuddy {
            val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, null)
            return entries.firstOrNull { it.name == stored } ?: MAY
        }

        fun save(context: Context, key: String, buddy: PathBuddy) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, buddy.name).apply()
        }
    }
}

internal data class PetPrompt(val action: String, val speech: String)
internal data class PetHelp(val instruction: String, val hint: String, val sample: PetPrompt? = null)

internal val LocalPetInstruction = compositionLocalOf<(String?) -> Unit> { {} }
internal val LocalPetSample = compositionLocalOf<(PetPrompt?) -> Unit> { {} }
internal val LocalPetNextQuestion = compositionLocalOf<(String?) -> Unit> { {} }

internal val LocalSessionBuddy = compositionLocalOf { PathBuddy.MAY }
internal val LocalOpenSessionHelp = compositionLocalOf<(() -> Unit)?> { null }
internal val LocalSessionOverlay = compositionLocalOf { false }

internal fun SessionTask.petHelp(pkg: PathPackage): PetHelp {
    fun direction(key: String) = pkg.instructions.getValue(key)
    fun cue(key: String) = pkg.pet.getValue(key)
    fun listen(item: ListenSetItem) = PetHelp(
        direction("H05"), cue("listenHint"),
        PetPrompt("Nghe tiếng mẫu", item.options[item.answer])
    )
    return when (this) {
        is SessionTask.Count -> PetHelp(
            direction("H01"), "Nghe câu mẫu rồi chạm một chấm cho mỗi tiếng.",
            PetPrompt("Nghe câu mẫu", item.sentence)
        )
        is SessionTask.BoxItem -> PetHelp(
            direction("H02"), cue("boxHint"),
            PetPrompt("Nghe tiếng mẫu", item.word)
        )
        is SessionTask.ListenPick -> listen(item)
        is SessionTask.ReviewListen -> listen(item)
        is SessionTask.ReadCheck -> PetHelp(
            direction(instructionKey),
            if (singleWord) cue("wordHint")
            else cue("lineHint"),
            if (transfer) null else PetPrompt(if (singleWord) "Nghe tiếng mẫu" else "Nghe câu mẫu", text)
        )
        is SessionTask.ChangeChain -> PetHelp(direction("H06"), cue("chainHint"))
        is SessionTask.GridBuild -> PetHelp(direction("H07"), cue("gridHint"))
        is SessionTask.FluencyEcho -> PetHelp(direction("H08"), cue("fluencyHint"))
        is SessionTask.FocusStoryListenOnly -> PetHelp(
            direction("H12"), cue("storyHint"),
            PetPrompt("Nghe lại truyện", story.sentences.joinToString(" "))
        )
        is SessionTask.KeyWordCards -> PetHelp(
            cue("keywordGuide"),
            cue("keywordHint")
        )
        is SessionTask.PictureMatch -> PetHelp(direction("H11"), cue("pictureHint"))
        is SessionTask.StoryQuestionTask, is SessionTask.ReviewQuestion -> PetHelp(
            cue("questionGuide"),
            "Con tìm câu nói về người hoặc việc được hỏi."
        )
        is SessionTask.Dialogic -> PetHelp(
            cue("dialogueGuide"),
            "Con kể tên nhân vật hoặc một việc trong truyện."
        )
        SessionTask.FinishTask -> PetHelp(direction("H15"), direction("H15"))
    }
}

@Composable
internal fun SessionSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BookBottomSheet(onDismissRequest = onDismiss, containerColor = Paper) {
        SessionScroll(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp).semantics { contentDescription = "Đóng" }
                ) { LineIcon(Mark.CLOSE, Modifier.size(24.dp), Ink) }
            }
            content()
        }
    }
}

@Composable
internal fun SessionHelpSheet(
    hint: String,
    voiceEnabled: Boolean,
    onReplay: () -> Unit,
    onHint: () -> Unit,
    onDismiss: () -> Unit,
    onSkip: () -> Unit
) {
    var revealHint by rememberSaveable { mutableStateOf(false) }
    var confirmSkip by rememberSaveable { mutableStateOf(false) }
    SessionSheet("Mây giúp con", onDismiss) {
        SecondaryButton("Nghe lại", enabled = voiceEnabled, minHeight = 56.dp, onClick = onReplay)
        SecondaryButton("Gợi ý", minHeight = 56.dp) {
            revealHint = true
            onHint()
        }
        if (revealHint) MayBubble(hint)
        TextButton(onClick = { confirmSkip = true }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Bỏ qua bài này", color = Muted)
        }
    }
    if (confirmSkip) {
        AlertDialog(
            onDismissRequest = { confirmSkip = false },
            title = { Text("Bỏ qua bài này?", color = Ink) },
            text = { Text("Con sẽ chuyển sang bài tiếp theo.", color = Ink) },
            confirmButton = {
                TextButton(onClick = onSkip) { Text("Bỏ qua bài này", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSkip = false }) { Text("Ở lại") }
            },
            containerColor = Card
        )
    }
}

@Composable
internal fun SessionBuddyPicker(buddy: PathBuddy, onPickBuddy: (PathBuddy) -> Unit) {
    val playEffect = LocalPlayEffect.current
    SessionBuddyPreview(buddy, Modifier.size(104.dp, 80.dp))
    Row(
        Modifier.fillMaxWidth().selectableGroup().semantics { contentDescription = "Màu của Mây" },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PathBuddy.entries.forEach { color ->
            val selected = color == buddy
            Column(
                Modifier.weight(1f).selectable(selected, role = Role.RadioButton, onClick = {
                    playEffect(Effect.SELECT)
                    onPickBuddy(color)
                })
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    Modifier.size(44.dp).background(color.backdrop, CircleShape)
                        .border(2.dp, if (selected) Org else Ink, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) LineIcon(Mark.CHECK, Modifier.size(20.dp), Ink)
                }
                Text(color.colorLabel, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
    }
}
