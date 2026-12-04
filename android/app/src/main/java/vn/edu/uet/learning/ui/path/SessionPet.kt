package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.BookBottomSheet
import vn.edu.uet.learning.ui.components.MayCloud

internal data class PetHelp(val instruction: String, val hint: String, val sample: String? = null)

internal val LocalPetInstruction = compositionLocalOf<(String?) -> Unit> { {} }
internal val LocalPetSample = compositionLocalOf<(String?) -> Unit> { {} }
internal val LocalPetNextQuestion = compositionLocalOf<(String?) -> Unit> { {} }

internal val LocalSessionMayHints = compositionLocalOf { emptyList<String>() }
internal val LocalSessionPlaybackBlocked = compositionLocalOf { false }

internal fun SessionTask.petHelp(pkg: PathPackage): PetHelp {
    fun direction(key: String) = pkg.instructions.getValue(key)
    fun cue(key: String) = pkg.pet.getValue(key)
    fun listen(item: ListenSetItem) = PetHelp(
        direction("H05"), cue("listenHint"),
        item.options[item.answer]
    )
    return when (this) {
        is SessionTask.Count -> PetHelp(
            direction("H01"), cue("countHint"),
            item.sentence
        )
        is SessionTask.BoxItem -> PetHelp(
            direction("H02"), cue("boxHint"),
            item.word
        )
        is SessionTask.ListenPick -> listen(item)
        is SessionTask.ReviewListen -> listen(item)
        is SessionTask.ReadCheck -> PetHelp(
            direction(instructionKey),
            if (singleWord) cue("wordHint")
            else cue("lineHint"),
            text.takeUnless { transfer }
        )
        is SessionTask.ChangeChain -> PetHelp(direction("H06"), cue("chainHint"))
        is SessionTask.GridBuild -> PetHelp(direction("H07"), cue("gridHint"))
        is SessionTask.FluencyEcho -> PetHelp(direction("H08"), cue("fluencyHint"))
        is SessionTask.FocusStoryListenOnly -> PetHelp(
            direction("H12"), cue("storyHint"),
            story.sentences.joinToString(" ")
        )
        is SessionTask.KeyWordCards -> PetHelp(
            cue("keywordGuide"),
            cue("keywordHint")
        )
        is SessionTask.PictureMatch -> PetHelp(direction("H11"), cue("pictureHint"))
        is SessionTask.StoryQuestionTask, is SessionTask.ReviewQuestion -> PetHelp(
            cue("questionGuide"),
            cue("questionHint")
        )
        is SessionTask.Dialogic -> PetHelp(
            cue("dialogueGuide"),
            cue("dialogueHint")
        )
        SessionTask.FinishTask -> PetHelp(direction("H15"), direction("H15"))
    }
}

@Composable
internal fun SessionCornerMay(lines: List<String>) {
    MayCloud(diameter = 56.dp, lines = lines)
}

@Composable
internal fun SessionCloseButton(label: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = label }
            .sessionSurface().size(56.dp)
    ) {
        LineIcon(Mark.CLOSE, Modifier.size(22.dp), Ink)
    }
}

@Composable
internal fun SessionSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BookBottomSheet(onDismissRequest = onDismiss, containerColor = Paper) { closeThen ->
        SessionScroll(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(start = 15.dp, end = 15.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold)
                SessionCloseButton("Đóng") { closeThen(onDismiss) }
            }
            content()
        }
    }
}

@Composable
internal fun SessionSkipConfirmation(onDismiss: () -> Unit, onSkip: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bỏ qua bài này?", color = Ink) },
        text = { Text("Con sẽ chuyển sang bài tiếp theo.", color = Ink) },
        confirmButton = {
            TextButton(onClick = onSkip) { Text("Bỏ qua bài này", color = Danger) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Ở lại") }
        },
        containerColor = Card
    )
}
