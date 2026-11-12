package vn.edu.uet.learning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The lesson title and the way back live in the top bar.
@Composable internal fun LessonScreen(vm:LearningViewModel,onRead:(String)->Unit,onPause:()->Unit,requireAdult:(()->Unit)->Unit) {
    val lesson=vm.lesson ?: return
    var questionIndex by rememberSaveable(lesson.id) { mutableIntStateOf(0) }
    var showAssistance by rememberSaveable(lesson.id) { mutableStateOf(false) }
    val size=if(vm.largeText) 25.sp else 19.sp
    val line=if(vm.largeText) 38.sp else 31.sp
    val question=lesson.questions[questionIndex]
    Pill("${skillName(lesson.skill) ?: lesson.skillLabel} · ${levelLabel(lesson.level)}",skillColor(lesson.skill),skillInk(lesson.skill))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick=vm::toggleLargeText,modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(15.dp)) {
            Text(if(vm.largeText) "Aa  Chữ lớn: bật" else "Aa  Chữ lớn: tắt")
        }
        OutlinedButton(onClick=onPause,enabled=!vm.busy,modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(15.dp)) {
            LineIcon(if(vm.paused) Mark.ARROW else Mark.PAUSE,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text(if(vm.paused) "Tiếp tục" else "Tạm nghỉ")
        }
    }
    when {
        vm.paused -> SoftCard(color=Mint) {
            StudyArtwork(Modifier.height(145.dp))
            Text("Nghỉ một chút nhé!",style=MaterialTheme.typography.headlineSmall)
            Text("Em không cần vội. Các câu đã chọn đang được giữ trong phiên này.",fontSize=size,lineHeight=line)
            PrimaryAction("Em sẵn sàng rồi",!vm.busy,onPause)
        }
        vm.result!=null -> {
            val result=vm.result!!
            SoftCard(color=Mint) {
                Eyebrow("Một bước tiến mới",skillInk("SEQUENCE"))
                StudyArtwork(Modifier.height(155.dp),celebration=true)
                Text("Em đã hoàn thành!",style=MaterialTheme.typography.headlineMedium)
                Text("Kết quả đã được lưu. Mình cùng xem lại những điều vừa khám phá nhé.",fontSize=size,lineHeight=line)
                Surface(color=Color.White.copy(alpha=.8f),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        Text("${result.correct}/${result.total}",style=MaterialTheme.typography.headlineLarge,color=skillInk("SEQUENCE"))
                        Text("câu trả lời đúng",style=MaterialTheme.typography.titleMedium)
                    }
                }
            }
            result.feedback.forEachIndexed { index,f ->
                SoftCard {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        LineIcon(if(f.correct) Mark.CHECK else Mark.BOOK,color=if(f.correct) skillInk("SEQUENCE") else Purple)
                        Text("Câu ${index+1} · ${if(f.correct) "Đúng rồi!" else "Cùng đọc lại nhé"}",style=MaterialTheme.typography.titleMedium)
                    }
                    Text(f.explanation,fontSize=size,lineHeight=line)
                }
            }
            PrimaryAction("Về góc khám phá",onClick=vm::closeLesson)
        }
        else -> {
            SoftCard {
                Eyebrow("Câu chuyện hôm nay")
                Text(lesson.content,fontSize=size,lineHeight=line)
                // Read-aloud can be switched off per profile in the adult settings.
                if(vm.ttsEnabled) {
                    HorizontalDivider(color=Line)
                    OutlinedButton(onClick={onRead(lesson.content+". "+question.prompt+". "+question.options.joinToString(". "))},enabled=!vm.locked && !vm.busy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),shape=RoundedCornerShape(15.dp)) {
                        LineIcon(Mark.AUDIO,Modifier.size(20.dp));Spacer(Modifier.width(10.dp));Text("Nghe đọc")
                    }
                    Text(if(vm.mode=="AUDIO") "Đang học bằng nghe kèm văn bản" else "Em có thể đọc hoặc chọn nghe nội dung.",style=MaterialTheme.typography.bodySmall,color=Muted)
                }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("Câu ${questionIndex+1} / ${lesson.questions.size}",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
                Text("${vm.choices.size} câu đã chọn",style=MaterialTheme.typography.bodySmall,color=Muted)
            }
            // One step per question: filled when answered, wider for the current one. The text row above carries the same facts for TalkBack.
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {},horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                lesson.questions.forEachIndexed { i,q ->
                    val answered=vm.choices.containsKey(q.id)
                    Box(Modifier.weight(if(i==questionIndex) 2f else 1f).height(10.dp)
                        .background(if(answered) Purple else Lilac,RoundedCornerShape(5.dp))
                        .border(if(i==questionIndex) 2.dp else 0.dp,if(i==questionIndex) Purple else Color.Transparent,RoundedCornerShape(5.dp)))
                }
            }
            Text(question.prompt,fontSize=if(vm.largeText) 26.sp else 22.sp,lineHeight=if(vm.largeText) 38.sp else 32.sp,fontWeight=FontWeight.SemiBold)
            question.options.forEachIndexed { index,text ->
                val selected=vm.choices[question.id]==index
                Surface(shape=RoundedCornerShape(20.dp),color=if(selected) Lilac else Color.White,
                    border=BorderStroke(if(selected) 2.dp else 1.dp,if(selected) Purple else Line),modifier=Modifier.fillMaxWidth()) {
                    Row(Modifier.selectable(selected=selected,enabled=!vm.locked && !vm.busy,role=Role.RadioButton,onClick={vm.choose(question.id,index)})
                        .heightIn(min=68.dp).padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(34.dp).background(if(selected) Purple else Paper,CircleShape),contentAlignment=Alignment.Center) {
                            Text(('A'+index).toString(),fontWeight=FontWeight.Bold,color=if(selected) Color.White else Muted)
                        }
                        Text(text,Modifier.weight(1f),fontSize=size,lineHeight=line,color=if(selected) Purple else Ink)
                        if(selected) LineIcon(Mark.CHECK,Modifier.size(20.dp))
                    }
                }
            }
            TextButton(onClick=vm::help,enabled=!vm.locked && !vm.busy) {
                LineIcon(Mark.HELP,Modifier.size(20.dp));Spacer(Modifier.width(8.dp));Text("Em cần giúp")
            }
            if(vm.helped) SoftCard(color=Peach) {
                Text("Mình thử từng bước nhé",style=MaterialTheme.typography.titleMedium)
                Text("Đọc lại câu chuyện, chọn một đáp án cho mỗi câu rồi gửi bài. Em có thể nhờ người lớn đọc lại hướng dẫn.",fontSize=size,lineHeight=line)
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                if(questionIndex>0) OutlinedButton(onClick={questionIndex--},enabled=!vm.busy,modifier=Modifier.weight(1f).heightIn(min=54.dp),shape=RoundedCornerShape(16.dp)) { Text("Câu trước") }
                if(questionIndex<lesson.questions.lastIndex) Button(onClick={questionIndex++},enabled=vm.choices.containsKey(question.id)&&!vm.busy,
                    modifier=Modifier.weight(1f).heightIn(min=54.dp),shape=RoundedCornerShape(16.dp)) {
                    Text("Câu tiếp theo");Spacer(Modifier.width(8.dp));LineIcon(Mark.ARROW,Modifier.size(18.dp),Color.White)
                }
            }
            if(questionIndex==lesson.questions.lastIndex) {
                SoftCard {
                    Text("Người lớn xác nhận",style=MaterialTheme.typography.titleMedium)
                    Text("Con có được trợ giúp nội dung khi trả lời không?",color=Muted)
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
                        Text("Chữ lớn, TalkBack và nghe đọc là phương tiện tiếp cận; không tính là gợi ý nội dung.",style=MaterialTheme.typography.bodySmall,color=Muted)
                    }
                }
                if(vm.locked) Text("Chưa nhận được xác nhận lưu. Gửi lại sẽ giữ nguyên lượt gửi trước.",color=MaterialTheme.colorScheme.error)
                PrimaryAction(if(vm.locked) "Gửi lại lượt trước" else "Gửi bài của em",vm.canSubmit,vm::submit)
            }
        }
    }
}

private fun assistanceLabel(value:String)=when(value) {
    "NONE" -> "Không có gợi ý nội dung"
    "HINT" -> "Có gợi ý nội dung"
    "ADULT" -> "Người lớn giúp trả lời"
    else -> "Chưa rõ / chưa xác nhận"
}
