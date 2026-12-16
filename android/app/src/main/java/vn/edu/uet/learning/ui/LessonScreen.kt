package vn.edu.uet.learning.ui

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vn.edu.uet.learning.ui.components.BookBottomSheet
import vn.edu.uet.learning.ui.path.PictureSlot
import vn.edu.uet.learning.ui.path.SessionCornerMay
import vn.edu.uet.learning.ui.components.MayBubble

// Focus layout: the lesson fills the screen with its own bar (exit, progress, pause) and a pinned action bar.
// Steps: 0 = read the story, 1..n = one question each, n+1 = review before sending. Nothing else from the app shows.
@Composable internal fun LessonScreen(vm:LearningViewModel,onRead:(List<String>)->Unit,onStopReading:()->Unit,onPause:()->Unit,onExit:()->Unit,requireAdult:(()->Unit)->Unit,returnLabel:String,onEffect:(Effect)->Unit) {
    val lesson=vm.lesson ?: return
    val assignedPractice = lesson.status != null
    val playEffect = LocalPlayEffect.current
    val count=lesson.questions.size
    var savedStep by rememberSaveable(lesson.id) { mutableIntStateOf(0) }
    var showStory by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var showAssistance by rememberSaveable(lesson.id) { mutableStateOf(false) }
    // A sent attempt without a confirmed save can only be re-sent unchanged, so it stays on the review step.
    val step=if(vm.locked) count+1 else savedStep
    val size=vm.textSize.body
    val line=vm.textSize.bodyLine
    val reading=!vm.paused && vm.result==null
    // Keep the screen awake while the child reads or answers; a pause or the result lets it sleep again.
    val view=LocalView.current
    DisposableEffect(view,reading) { view.keepScreenOn=reading; onDispose { view.keepScreenOn=false } }

    // The device back key walks back through the steps; on the first step it asks before leaving, like ✕.
    BackHandler(enabled=reading && !vm.locked && step>0 && !vm.busy) { savedStep=step-1 }

    val viewport = if (assignedPractice) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier
    Column(Modifier.fillMaxSize().then(viewport)) {
        FocusBar(vm,stepLabel(vm,step,count),step,count,onPause,onExit)
        if (vm.busy) Text("Đang xử lý…", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Muted)
        Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.TopCenter) {
            key(step,vm.paused,vm.result?.submissionId) {
                Column(Modifier.widthIn(max=840.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=12.dp),
                    verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    when {
                        vm.paused -> SoftCard(color=Mint) {
                            StudyArtwork(Modifier.height(145.dp))
                            Text("Nghỉ một chút nhé!",style=MaterialTheme.typography.headlineSmall)
                            Text("Khi quay lại, con có thể tiếp tục từ chỗ đang làm.",fontSize=size,lineHeight=line)
                        }
                        vm.result!=null -> ResultBody(vm.result!!, lesson.id, size, line, onEffect)
                        step==0 -> {
                            if (assignedPractice) Pill("Bài người lớn giao", Soft, OrgDark)
                            else Pill("${skillName(lesson.skill) ?: lesson.skillLabel}, ${levelLabel(lesson.level)}",skillColor(lesson.skill),skillInk(lesson.skill))
                            Text(lesson.title,Modifier.semantics{heading()},style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                            SoftCard {
                                Text(lesson.content, style = LearnText.copy(fontSize = size, lineHeight = line))
                                if(vm.ttsEnabled) ListenButton("Nghe bài đọc",Modifier.fillMaxWidth()) { onRead(listOf(lesson.content)) }
                            }
                        }
                        step<=count -> {
                            val question=lesson.questions[step-1]
                            val hints = lesson.approvedHints(question)
                            val level = vm.lessonSupport[question].hintLevel
                            var showHelp by rememberSaveable(question.id, question.version) { mutableStateOf(false) }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    question.prompt, Modifier.weight(1f).semantics { heading() },
                                    style = LearnText.copy(fontSize = vm.textSize.prompt, lineHeight = vm.textSize.promptLine)
                                )
                                SessionCornerMay(listOf("Con chọn câu trả lời.", "Con thử đọc lại nhé."))
                            }
                            if(vm.ttsEnabled) ListenButton("Nghe câu hỏi") {
                                // Same segments as scripts/create_audio.py: the prompt, then each option as "A. text".
                                onRead(listOf(question.prompt)+question.options.mapIndexed{i,o->"${'A'+i}. $o"})
                            }
                            question.options.forEachIndexed { index,text -> OptionRow(index,text,vm.choices[question.id]==index,!vm.locked && !vm.busy,size,line) { vm.choose(question.id,index) } }
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick={showStory=true},modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(15.dp),contentPadding=PaddingValues(horizontal=10.dp)) {
                                    LineIcon(Mark.BOOK,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Đọc lại bài")
                                }
                                OutlinedButton(onClick={
                                    if (hints.isNotEmpty() && level == 0) vm.revealHint(question)
                                    showHelp = true
                                },enabled=!vm.locked && !vm.busy,modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(15.dp),contentPadding=PaddingValues(horizontal=10.dp)) {
                                    LineIcon(Mark.HELP,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text(if (level > 0) "Xem gợi ý" else "Em cần giúp")
                                }
                            }
                            if (showHelp && level in 1..hints.size) {
                                HintSheet(
                                    hints, level, vm.textSize,
                                    onListen = if (vm.ttsEnabled) { text -> onRead(listOf(text)) } else null,
                                    onStopReading = onStopReading,
                                    onNext = { vm.revealHint(question) },
                                    onClose = { showHelp = false }
                                )
                            } else if (showHelp) {
                                MayBubble(
                                    "Con thử đọc lại nhé.",
                                    spoken = "Con đọc lại đoạn văn rồi chọn đáp án. Có thể nhờ người lớn đọc cùng.",
                                    showMay = false
                                )
                            }
                        }
                        else -> {
                            Text("Xem lại câu trả lời",Modifier.semantics{heading()},style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                            lesson.questions.forEachIndexed { i,q ->
                                val chosen=vm.choices[q.id]
                                ReviewRow(i,q.prompt,chosen?.let{"${'A'+it}. ${q.options[it]}"} ?: "Chưa chọn",!vm.locked && !vm.busy) { savedStep=i+1 }
                            }
                            SoftCard {
                                Text(
                                    if (assignedPractice) "Ghi nhận trợ giúp (không bắt buộc)" else "Người lớn xác nhận",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                val supported = lesson.questions.mapIndexedNotNull { index, q ->
                                    if (vm.lessonSupport[q].hintLevel > 0) index + 1 else null
                                }
                                if (supported.isNotEmpty()) {
                                    Text("Mây đã gợi ý ở câu ${supported.joinToString(", ")}. Các câu này sẽ được ghi nhận có trợ giúp.", color = Ink)
                                }
                                Text(if (supported.isEmpty()) "Con có được trợ giúp nội dung khi trả lời không?" else "Ngoài Mây, con có được giúp thêm không?",color=Muted)
                                OutlinedButton(onClick={if(showAssistance) showAssistance=false else requireAdult{showAssistance=true}},enabled=!vm.locked && !vm.busy,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(15.dp)) {
                                    Text(assistanceLabel(vm.assistance))
                                }
                                if(showAssistance) {
                                    listOf("UNKNOWN","NONE","HINT","ADULT").forEach { value ->
                                        Row(Modifier.fillMaxWidth().selectable(selected=vm.assistance==value,enabled=!vm.locked && !vm.busy,role=Role.RadioButton,
                                            onClick={vm.confirmAssistance(value);showAssistance=false}).heightIn(min=52.dp).padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                                            RadioButton(selected=vm.assistance==value,onClick=null)
                                            Text(assistanceLabel(value),Modifier.weight(1f).padding(start=10.dp))
                                        }
                                    }
                                    Text("Dùng chữ lớn, TalkBack hoặc nút nghe vẫn được tính là tự làm.",style=MaterialTheme.typography.bodySmall,color=Muted)
                                }
                            }
                        }
                    }
                }
            }
        }
        // Errors sit right above the action that caused them instead of at the top of a long page.
        Surface(color=Color.White,shadowElevation=8.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal=22.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Column(Modifier.widthIn(max=796.dp).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    vm.error?.let { message ->
                        Surface(color=MaterialTheme.colorScheme.errorContainer,shape=RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(start=14.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically) {
                                Text(message,Modifier.weight(1f).padding(vertical=10.dp),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodyMedium)
                                TextButton(onClick=vm::dismissError) { Text("Đóng") }
                            }
                        }
                    }
                    when {
                        vm.paused -> PrimaryAction("Em sẵn sàng rồi",!vm.busy,onPause)
                        vm.result!=null -> PrimaryAction(returnLabel,onClick=vm::closeLesson)
                        step==0 -> PrimaryAction("Em đọc xong rồi") {
                            playEffect(Effect.WHOOSH)
                            savedStep = 1
                        }
                        step<=count -> {
                            val answered=vm.choices.containsKey(lesson.questions[step-1].id)
                            val back=@Composable { modifier:Modifier ->
                                OutlinedButton(onClick={savedStep=step-1},enabled=!vm.busy,modifier=modifier.heightIn(min=56.dp),shape=RoundedCornerShape(18.dp)) {
                                    LineIcon(Mark.BACK,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Quay lại")
                                }
                            }
                            val next=@Composable { modifier:Modifier ->
                                Button(onClick={
                                    playEffect(Effect.WHOOSH)
                                    savedStep = step + 1
                                },enabled=answered && !vm.busy,modifier=modifier.heightIn(min=56.dp),shape=RoundedCornerShape(18.dp)) {
                                    Text(if(step==count) "Xem lại bài" else "Câu tiếp")
                                }
                            }
                            // With very large system text two buttons side by side wrap their labels, so stack them, forward first.
                            if(LocalDensity.current.fontScale>=1.5f) Column(verticalArrangement=Arrangement.spacedBy(8.dp)) { next(Modifier.fillMaxWidth());back(Modifier.fillMaxWidth()) }
                            else Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) { back(Modifier.weight(1f));next(Modifier.weight(1f)) }
                        }
                        else -> {
                            if(vm.locked) Text("Chưa nhận được xác nhận lưu. Gửi lại sẽ giữ nguyên lượt gửi trước.",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodyMedium)
                            PrimaryAction(if(vm.locked) "Gửi lại lượt trước" else "Gửi bài của em",vm.canSubmit,vm::submit)
                        }
                    }
                }
            }
        }
    }
    if (showStory) StorySheet(lesson.title, lesson.content, size, line, if (vm.ttsEnabled) {{ onRead(listOf(lesson.content)) }} else null) { showStory = false }
}

private fun stepLabel(vm:LearningViewModel,step:Int,count:Int)=when {
    vm.result!=null -> "Hoàn thành"
    vm.paused -> "Đang tạm nghỉ"
    step==0 -> "Bài đọc"
    step<=count -> "Câu $step/$count"
    else -> "Xem lại bài"
}

@Composable private fun FocusBar(vm:LearningViewModel,label:String,step:Int,count:Int,onPause:()->Unit,onExit:()->Unit) {
    Surface(color=Paper) {
        Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(horizontal=16.dp,vertical=8.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            OutlinedIconButton(onClick=onExit,enabled=!vm.busy,modifier=Modifier.size(48.dp).semantics{contentDescription="Rời hoạt động"},
                shape=RoundedCornerShape(14.dp),border=BorderStroke(1.dp,Line)) { LineIcon(Mark.CLOSE,Modifier.size(20.dp)) }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                // titleMedium is the app's own scale; "Câu 1/3" is read out as "Câu 1 trên 3".
                Text(label,Modifier.semantics{heading();liveRegion=LiveRegionMode.Polite;contentDescription=label.replace("/"," trên ")},style=MaterialTheme.typography.titleMedium,
                    maxLines=2,textAlign=TextAlign.Center)
                // The story, then one equal segment per question, filled up to the current step; the label above
                // carries the same facts for TalkBack.
                Row(Modifier.fillMaxWidth().clearAndSetSemantics{},horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    (0..count).forEach { i ->
                        val reached=i<=step || vm.result!=null
                        Box(Modifier.weight(1f).height(8.dp).background(if(reached) Purple else Lilac,CircleShape))
                    }
                }
            }
            if(vm.result==null) OutlinedButton(onClick=onPause,enabled=!vm.busy,shape=RoundedCornerShape(14.dp),
                modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription=if(vm.paused) "Tiếp tục học" else "Tạm nghỉ"},
                contentPadding=PaddingValues(start=12.dp,end=14.dp),border=BorderStroke(1.dp,Line)) {
                LineIcon(if(vm.paused) Mark.ARROW else Mark.PAUSE,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text(if(vm.paused) "Tiếp" else "Nghỉ",Modifier.clearAndSetSemantics{})
            }
        }
    }
}

@Composable internal fun ListenButton(text:String,modifier:Modifier=Modifier,onClick:()->Unit) {
    OutlinedButton(onClick=onClick,modifier=modifier.heightIn(min=48.dp),shape=ControlShape) {
        LineIcon(Mark.AUDIO,Modifier.size(20.dp));Spacer(Modifier.width(10.dp));Text(text)
    }
}

@Composable private fun OptionRow(index:Int,text:String,selected:Boolean,enabled:Boolean,size:androidx.compose.ui.unit.TextUnit,line:androidx.compose.ui.unit.TextUnit,onClick:()->Unit) {
    val playEffect = LocalPlayEffect.current
    Surface(shape=ControlShape,color=if(selected) Lilac else Color.White,
        border=BorderStroke(if(selected) 2.dp else 1.dp,if(selected) Purple else Line),modifier=Modifier.fillMaxWidth()) {
        Row(Modifier.selectable(selected=selected,enabled=enabled,role=Role.RadioButton,onClick={
            playEffect(Effect.SELECT)
            onClick()
        }).heightIn(min=64.dp).padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            // The letter grows with the system font size, so the circle grows with it.
            Box(Modifier.size(34.dp*LocalDensity.current.fontScale.times(.75f).coerceAtLeast(1f)).background(if(selected) Purple else Lilac, RoundedCornerShape(11.dp)),contentAlignment=Alignment.Center) {
                Text(('A'+index).toString(),fontWeight=FontWeight.Bold,color=if(selected) Color.White else Muted)
            }
            Text(text, Modifier.weight(1f), style = LearnText.copy(fontSize = size, lineHeight = line), color = if (selected) Purple else Ink)
            if(selected) LineIcon(Mark.CHECK,Modifier.size(20.dp))
        }
    }
}

@Composable private fun ReviewRow(index:Int,prompt:String,answer:String,enabled:Boolean,onEdit:()->Unit) {
    Surface(shape=RoundedCornerShape(18.dp),color=Color.White,border=BorderStroke(1.dp,Line),modifier=Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start=16.dp,end=10.dp,top=12.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Text("Câu ${index+1}, $prompt",style=MaterialTheme.typography.bodyMedium)
                Text(answer,style=MaterialTheme.typography.titleMedium,color=Purple)
            }
            OutlinedButton(onClick=onEdit,enabled=enabled,modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription="Sửa câu ${index+1}"},
                shape=RoundedCornerShape(14.dp),contentPadding=PaddingValues(horizontal=14.dp)) { Text("Sửa") }
        }
    }
}

// A cheer for finishing (whatever the score), then each question's card appears in turn with its own sound.
// Saved per submission, so rotating the screen neither replays the sounds nor hides the cards again. With
// "Remove animations" on, every card shows at once and only the cheer plays.
@Composable private fun ResultBody(result:vn.edu.uet.learning.data.SubmitResult,lessonId:String,size:androidx.compose.ui.unit.TextUnit,line:androidx.compose.ui.unit.TextUnit,onEffect:(Effect)->Unit) {
    val context=LocalContext.current
    val still=remember { Settings.Global.getFloat(context.contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f }
    var cheered by rememberSaveable(result.submissionId) { mutableStateOf(false) }
    var shown by rememberSaveable(result.submissionId) { mutableIntStateOf(if(still) result.feedback.size else 0) }
    LaunchedEffect(result.submissionId) {
        if(!cheered) { cheered=true; onEffect(Effect.CHEER); delay(1500) }
        while(shown<result.feedback.size) { onEffect(if(result.feedback[shown].correct) Effect.CORRECT else Effect.RETRY); shown++; delay(800) }
    }
    SoftCard(color=Mint) {
        when (lessonId) {
            "detail-basic-1" -> PictureSlot("chiec_o", "Chiếc ô")
            "detail-basic-2" -> PictureSlot("rau_cai", "Rau cải")
            else -> StudyArtwork(Modifier.height(155.dp),celebration=true)
        }
        Text("Con đã làm xong!",style=MaterialTheme.typography.headlineMedium)
        Text("Kết quả đã được lưu.",fontSize=size,lineHeight=line)
        Surface(color=Color.White.copy(alpha=.8f),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    Text("${result.correct}/${result.total}",style=MaterialTheme.typography.headlineLarge,color=skillInk("SEQUENCE"))
                    Text("câu trả lời đúng",style=MaterialTheme.typography.titleMedium)
                }
                // One badge per question, lit in step with its sound, so the reveal is seen even when the cards
                // below are off screen. The cards carry the same news in words, so TalkBack skips the badges.
                Row(Modifier.clearAndSetSemantics{},horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    result.feedback.forEachIndexed { index,f ->
                        val lit=index<shown
                        val ink=if(f.correct) skillInk("SEQUENCE") else Purple
                        Box(Modifier.size(40.dp).background(if(!lit) Color.Transparent else if(f.correct) Mint else Lilac,CircleShape)
                            .border(if(lit) 2.dp else 1.dp,if(lit) ink else Line,CircleShape),contentAlignment=Alignment.Center) {
                            if(lit) LineIcon(if(f.correct) Mark.CHECK else Mark.BOOK,Modifier.size(20.dp),ink)
                            else Text("${index+1}",color=Muted)
                        }
                    }
                }
            }
        }
    }
    result.feedback.forEachIndexed { index,f ->
        AnimatedVisibility(index<shown,enter=fadeIn()+expandVertically()) { SoftCard {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                LineIcon(if(f.correct) Mark.CHECK else Mark.BOOK,color=if(f.correct) skillInk("SEQUENCE") else Purple)
                Text("Câu ${index+1}, ${if(f.correct) "Đúng rồi!" else "Cùng đọc lại nhé"}",style=MaterialTheme.typography.titleMedium)
            }
            Text(f.explanation,fontSize=size,lineHeight=line)
        } }
    }
}

// The story stays one tap away from every question; closing it returns to the same question with its choice kept.
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun StorySheet(title:String,content:String,size:androidx.compose.ui.unit.TextUnit,line:androidx.compose.ui.unit.TextUnit,onListen:(()->Unit)?,onClose:()->Unit) {
    BookBottomSheet(onDismissRequest = onClose, containerColor = Color.White) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start=22.dp,end=22.dp,bottom=24.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(title,Modifier.weight(1f).semantics{heading()},style=MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick=onClose,modifier=Modifier.heightIn(min=48.dp),shape=RoundedCornerShape(14.dp)) { Text("Đóng") }
            }
            Text(content, style = LearnText.copy(fontSize = size, lineHeight = line))
            if(onListen!=null) ListenButton("Nghe bài đọc",Modifier.fillMaxWidth(),onListen)
        }
    }
}

@Composable
private fun HintSheet(
    hints: List<String>,
    level: Int,
    textSize: TextSize,
    onListen: ((String) -> Unit)?,
    onStopReading: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    val text = hints[level - 1]
    DisposableEffect(level) { onDispose { onStopReading() } }
    BookBottomSheet(onDismissRequest = onClose) { closeThen ->
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Gợi ý của Mây", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Text(
                text, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = LearnText.copy(fontSize = textSize.body, lineHeight = textSize.bodyLine), color = Ink
            )
            if (onListen != null) ListenButton("Nghe gợi ý", Modifier.fillMaxWidth()) { onListen(text) }
            if (level < hints.size) {
                OutlinedButton(onClick = onNext, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("Gợi ý tiếp")
                }
            }
            PrimaryAction("Con thử trả lời") { closeThen(onClose) }
        }
    }
}

private fun assistanceLabel(value:String)=when(value) {
    "NONE" -> "Không có gợi ý nội dung"
    "HINT" -> "Có gợi ý nội dung"
    "ADULT" -> "Người lớn giúp trả lời"
    else -> "Chưa rõ / chưa xác nhận"
}

@Preview(showBackground = true, name = "Lesson Screen")
@Composable
private fun LessonScreenPreview() {
    PreviewScreen {
        LessonScreen(
            vm = remember { previewParentViewModel(lesson = PreviewLesson) },
            onRead = {},
            onStopReading = {},
            onPause = {},
            onExit = {},
            requireAdult = { it() },
            returnLabel = "Về bài luyện thêm",
            onEffect = {}
        )
    }
}
