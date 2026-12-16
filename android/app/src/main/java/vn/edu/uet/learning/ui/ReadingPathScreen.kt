package vn.edu.uet.learning.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import kotlinx.coroutines.delay
import vn.edu.uet.learning.ui.components.*
import vn.edu.uet.learning.ui.path.*

private enum class PathPage { INTRO, CHECK, REVIEW, REVIEW_REPORT, REPORT }
private val ReportBlue = Color(0xFFDDEEF6)
private val ReportBlueOutline = Color(0xFFAFCEDC)

@Composable
internal fun ReadingPathScreen(
    vm: LearningViewModel,
    scope: String,
    adult: (() -> Unit) -> Unit,
    play: (List<String>) -> Unit,
    stop: () -> Unit,
    effect: (Effect) -> Unit,
    onBack: () -> Unit,
    onFocusSelected: (Focus) -> Unit,
    modifier: Modifier = Modifier,
    showAssessmentReport: Boolean = false,
    reportBackLabel: String = "Về khu vực người lớn",
    startFollowUp: Boolean = false
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(ReadingPlanPreferences, 0) }
    val gson = remember { Gson() }
    val assessments = remember(context, gson) {
        context.assets.open("path/assessments.json").bufferedReader().use {
            gson.fromJson(it, ReadingAssessments::class.java)
        }
    }
    var plan by remember(scope) {
        mutableStateOf(runCatching { gson.fromJson(prefs.getString(scope, null), ReadingPlan::class.java) }.getOrNull())
    }
    fun save(value: ReadingPlan) {
        prefs.edit().putString(scope, gson.toJson(value)).apply()
        plan = value
    }

    var page by rememberSaveable(scope, showAssessmentReport, startFollowUp) {
        mutableStateOf(if (showAssessmentReport) PathPage.REPORT else PathPage.INTRO)
    }
    var first by rememberSaveable(scope, startFollowUp) { mutableStateOf(!startFollowUp || plan?.baseline.isNullOrEmpty()) }
    var introAllowed by rememberSaveable(scope) { mutableStateOf(false) }
    var returnToReport by rememberSaveable(scope) { mutableStateOf(false) }
    var answers by rememberSaveable(scope) { mutableStateOf(arrayListOf<String>()) }
    var savedFocus by rememberSaveable(scope) { mutableStateOf<Focus?>(null) }
    var placementFocus by rememberSaveable(scope) { mutableStateOf<Focus?>(null) }
    fun home() {
        stop()
        onBack()
    }
    fun openIntro() = adult { introAllowed = true }
    LaunchedEffect(scope) {
        if (page == PathPage.INTRO && !introAllowed) openIntro()
    }
    fun begin(initial: Boolean) = adult {
        returnToReport = page == PathPage.REPORT
        first = initial
        answers = arrayListOf()
        introAllowed = true
        page = PathPage.INTRO
    }
    fun leaveAssessment() {
        stop()
        when (page) {
            PathPage.REVIEW_REPORT -> page = PathPage.REVIEW
            PathPage.CHECK -> page = PathPage.INTRO
            PathPage.INTRO, PathPage.REVIEW -> if (returnToReport) page = PathPage.REPORT else home()
            PathPage.REPORT -> home()
        }
    }

    BackHandler { if (savedFocus == null) leaveAssessment() }
    val confirmedFocus = savedFocus
    LaunchedEffect(confirmedFocus) {
        if (confirmedFocus != null) {
            delay(1100L)
            onFocusSelected(confirmedFocus)
        }
    }
    DisposableEffect(Unit) { onDispose { stop() } }
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (confirmedFocus != null) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                AssessmentSuccess("Đã lưu lộ trình cho con.")
            }
        } else key(page, if (page == PathPage.CHECK) answers.size else 0) {
            val current = plan
            when (page) {
                PathPage.INTRO -> {
                    AdultPathBar(if (first) "Bài kiểm tra đầu vào" else "Bài kiểm tra lại",
                        "Quay lại", ::leaveAssessment, showLock = false)
                    if (introAllowed) {
                        AssessmentIntro(Modifier.weight(1f))
                        AdultPageFooter {
                            PrimaryButton("Bắt đầu kiểm tra") {
                                stop()
                                answers = arrayListOf()
                                page = PathPage.CHECK
                            }
                        }
                    } else {
                        AdultPageBody(Modifier.weight(1f)) {
                            SecondaryButton("Mở cổng người lớn", onClick = ::openIntro)
                        }
                    }
                }
                PathPage.CHECK -> {
                    val items = if (first) assessments.placement else assessments.followUp
                    val item = items.getOrNull(answers.size)
                    if (item != null) CheckItem(
                        item, answers.size, vm.textSize, assessments.readInstruction, vm.ttsEnabled,
                        play, stop, ::leaveAssessment, banner = { ErrorBanner(vm) }
                    ) { observation ->
                        stop()
                        answers = ArrayList(answers).apply { add(observation.name) }
                        if (answers.size == items.size) {
                            if (first) placementFocus = suggestPath(answers.map(Observation::valueOf)).first
                            effect(Effect.CHEER)
                            page = PathPage.REVIEW
                        }
                    }
                }
                PathPage.REVIEW -> {
                    val results = remember(answers) { answers.map(Observation::valueOf) }
                    val (suggested, reason) = remember(results) { suggestPath(results) }
                    AdultPathBar(if (first) "Lộ trình gợi ý" else "Báo cáo kiểm tra", "Quay lại",
                        ::leaveAssessment, showLock = !first)
                    AdultPageBody(Modifier.weight(1f)) {
                        ErrorBanner(vm)
                        if (first) {
                            AdultPanel {
                                PathHeading("Con đã làm xong!")
                                Text("Kết quả bài đầu vào từ hai mẫu.", style = MaterialTheme.typography.bodySmall, color = Muted)
                            }
                            PathHeading("Chọn mục tiêu cùng con")
                            Text(reason, color = Ink, style = MaterialTheme.typography.bodyMedium)
                            FocusOptions(suggested, placementFocus) { placementFocus = it }
                            SecondaryButton("Xem báo cáo") { page = PathPage.REVIEW_REPORT }
                        } else {
                            Report(current?.baseline.orEmpty(), results, current?.baselineDate(), assessmentToday())
                        }
                    }
                    AdultPageFooter {
                        if (first) {
                            PrimaryButton("Lưu và về lộ trình", enabled = placementFocus != null) {
                                placementFocus?.let {
                                    val today = assessmentToday()
                                    save(ReadingPlan(it, baseline = results, assessedOn = today, baselineOn = today))
                                    savedFocus = it
                                }
                            }
                        } else if (current != null) {
                            PrimaryButton("Lưu lần kiểm tra") {
                                save(current.copy(followUp = results, assessedOn = assessmentToday(), baselineOn = current.baselineDate()))
                                page = PathPage.REPORT
                            }
                        }
                    }
                }
                PathPage.REVIEW_REPORT, PathPage.REPORT -> {
                    val preview = page == PathPage.REVIEW_REPORT
                    AdultPathBar("Báo cáo kiểm tra", if (preview) "Về lộ trình gợi ý" else reportBackLabel,
                        if (preview) ::leaveAssessment else ::home, showLock = !preview)
                    AdultPageBody(Modifier.weight(1f)) {
                        ErrorBanner(vm)
                        if (preview) {
                            Report(answers.map(Observation::valueOf), emptyList(), assessmentToday(), null)
                        } else {
                            Report(current?.baseline.orEmpty(), current?.followUp.orEmpty(), current?.baselineDate(), current?.assessedOn)
                        }
                    }
                    if (!preview) AdultPageFooter {
                        PrimaryButton(if (current?.baseline.isNullOrEmpty()) "Làm bài đầu vào" else "Kiểm tra lại") {
                            begin(current?.baseline.isNullOrEmpty())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssessmentSuccess(message: String) {
    InfoCard(color = GrnBg) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LineIcon(Mark.CHECK, Modifier.size(30.dp), color = Grn)
            PathHeading(message)
        }
    }
}

@Composable
private fun AssessmentIntro(modifier: Modifier = Modifier) {
    AdultPageBody(modifier, spacing = 12.dp) {
        val invitation = "Mời người lớn ngồi cạnh con. Có hai mẫu ngắn, mỗi mẫu quan sát năm kỹ năng."
        Column(
            Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MayCloud(diameter = 110.dp, line = invitation)
            Text("Tìm điểm bắt đầu cho con", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, color = Ink)
            Text(invitation, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = Ink)
        }
        AdultPanel {
            PathHeading("Quan sát cách con đọc")
            Text("Ghi lại lúc con tự làm, cần hỗ trợ hoặc chưa làm được.", style = MaterialTheme.typography.bodySmall, color = Muted)
            HorizontalDivider(color = Line)
            PathHeading("Chọn mục tiêu cùng con")
            Text("Dựa vào hai mẫu để tìm bài luyện vừa sức.", style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

@Composable
private fun PathHeading(text: String) = Text(text, style = MaterialTheme.typography.titleMedium, color = Ink)

@Composable
private fun ReadingBox(text: String, size: TextSize, singleWord: Boolean, modifier: Modifier = Modifier) {
    InkCard(modifier = modifier, color = Color(0xFFFFF6D6)) {
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            fontSize = if (singleWord) 60.sp else size.prompt,
            lineHeight = if (singleWord) 69.sp else size.promptLine,
            textAlign = TextAlign.Center,
            style = LearnText,
            color = Ink
        )
    }
}

@Composable
private fun FocusOptions(suggested: Focus?, selection: Focus?, action: (Focus) -> Unit) {
    val shape = RoundedCornerShape(17.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Card).border(1.5.dp, Ink, shape).selectableGroup()) {
        Focus.entries.forEachIndexed { index, focus ->
            if (index > 0) HorizontalDivider(color = Line)
            Column(
                Modifier.fillMaxWidth().selectable(focus == selection, role = Role.RadioButton) { action(focus) }
                    .heightIn(min = 44.dp).padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                PathHeading(focus.title + if (focus == selection) " (đang chọn)" else "")
                Text((if (focus == suggested) "Gợi ý: " else "") + focus.description,
                    style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}

@Composable
private fun AssessmentOption(
    label: String,
    selected: Boolean,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    onClick: () -> Unit
) {
    val playEffect = LocalPlayEffect.current
    val shape = ControlShape
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .selectable(selected, role = Role.RadioButton, onClick = {
                playEffect(Effect.SELECT)
                onClick()
            })
            .background(if (selected) Color(0xFFFFF0DA) else Card)
            .border(1.5.dp, if (selected) OrgDark else Ink, shape)
            .heightIn(min = 44.dp).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Ink, style = style)
    }
}

@Composable
private fun AssessmentTray(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(ControlShape).background(Card).drawBehind {
            drawRoundRect(
                color = Muted, cornerRadius = CornerRadius(16.dp.toPx()),
                style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
            )
        }.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text("Người lớn chấm", style = MaterialTheme.typography.labelMedium, color = Muted)
        content()
    }
}

@Composable
private fun ColumnScope.CheckItem(
    item: PathItem,
    index: Int,
    size: TextSize,
    readInstruction: String,
    audioEnabled: Boolean,
    play: (List<String>) -> Unit,
    stop: () -> Unit,
    onExit: () -> Unit,
    banner: @Composable () -> Unit,
    record: (Observation) -> Unit
) {
    var pause by rememberSaveable { mutableStateOf(false) }
    var script by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var support by rememberSaveable { mutableStateOf(false) }
    val options = item.options.orEmpty()
    val count = Skill.entries.size
    AdultPathBar("Câu kiểm tra", "Quay lại", onExit, showLock = false)
    AdultPageBody(Modifier.weight(1f), spacing = 10.dp) {
        banner()
        Text("Mẫu ${index / count + 1}, mục ${index % count + 1}/$count", style = MaterialTheme.typography.labelMedium, color = Muted)
        Text(item.skill.title, style = MaterialTheme.typography.headlineSmall, color = Ink)
        if (audioEnabled) {
            val label = when (item.skill) {
                Skill.LISTEN -> "Nghe đoạn và câu hỏi"
                Skill.VOCAB -> "Nghe câu hỏi và lựa chọn"
                else -> "Nghe hướng dẫn"
            }
            InkCard(onClick = { play(item.listeningSegments(readInstruction)) }) {
                Row(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LineIcon(Mark.AUDIO, Modifier.size(20.dp), color = Ink)
                    Text(label, style = MaterialTheme.typography.labelLarge, color = Ink)
                }
            }
        }
        if (item.skill == Skill.LISTEN) {
            if (!audioEnabled) Text("Người lớn đọc đoạn và câu hỏi cho con nghe.", color = Muted)
            TextButton(onClick = { stop(); script = !script }) {
                Text(if (script) "Cất đoạn nghe" else "Mở đoạn cho người lớn đọc")
            }
            if (script) ReadingBox(item.passage.orEmpty(), size, singleWord = false)
        } else if (item.passage != null) {
            if (item.skill == Skill.READ) Text(readInstruction, color = Muted, style = MaterialTheme.typography.bodySmall)
            val picture = pathPictureResource(item.picture)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (picture != 0) {
                    Image(painterResource(picture), contentDescription = null, modifier = Modifier.size(68.dp))
                }
                ReadingBox(item.passage.forAssessment(), size, singleWord = item.skill == Skill.WORD, modifier = Modifier.weight(1f))
            }
        }
        Text(item.prompt.forAssessment(), style = if (options.isEmpty()) MaterialTheme.typography.bodyMedium
            else LearnText.copy(fontSize = size.prompt, lineHeight = size.promptLine), color = Ink)
        if (options.isEmpty()) {
            AssessmentTray {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    (ReportObservations + Observation.SKIP).forEachIndexed { choice, observation ->
                        AssessmentOption(observation.label, selected == choice) { selected = choice }
                    }
                }
            }
        } else {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { choice, label ->
                    AssessmentOption(label.forAssessment(), selected == choice,
                        LearnText.copy(fontSize = size.body, lineHeight = size.bodyLine)) { selected = choice }
                }
            }
            AssessmentTray {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(support, { support = it })
                    Text("Có gợi ý thêm hoặc đọc hộ ngoài yêu cầu", Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall, color = Ink)
                }
            }
        }
        SecondaryButton("Nghỉ một chút") { stop(); pause = true }
    }
    AdultPageFooter {
        PrimaryButton("Lưu và tiếp tục", enabled = selected >= 0) {
            record(
                if (options.isEmpty()) (ReportObservations + Observation.SKIP)[selected]
                else scoreAssessmentChoice(selected, item.answer, support)
            )
        }
    }
    if (pause) {
        BookBottomSheet(onDismissRequest = { pause = false }, containerColor = Paper) { closeThen ->
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PathHeading("Nghỉ một chút")
                Text("Mây giữ nguyên câu con đang làm.", color = Ink)
                PrimaryButton("Tiếp tục") { closeThen { pause = false } }
                AdultFlatButton("Bỏ qua mục này") { closeThen { pause = false; record(Observation.SKIP) } }
                AdultFlatButton("Rời bài kiểm tra") { closeThen { pause = false; onExit() } }
            }
        }
    }
}

private fun String.forAssessment() = replace("Người lớn nghe trẻ", "Người lớn nghe con")
    .replace("cách trẻ", "cách con").replace('\u00b7', ',')

@Composable
private fun Report(
    baseline: List<Observation>,
    followUp: List<Observation>,
    baselineOn: String?,
    followUpOn: String?
) {
    var showLatest by rememberSaveable(baseline.size, followUp.size) { mutableStateOf(followUp.isNotEmpty()) }
    val results = if (showLatest) followUp else baseline
    val (focus, reason) = remember(baseline) { suggestPath(baseline) }
    val date = if (showLatest) followUpOn else baselineOn
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text(if (showLatest) "Kiểm tra lại" else "Bài đầu vào", Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium, color = Ink)
        Text(if (results.isEmpty()) "Chưa kiểm tra" else assessmentDateLabel(date, prefix = ""),
            style = MaterialTheme.typography.bodySmall, color = Muted)
    }
    InfoCard(color = ReportBlue, outline = ReportBlueOutline) {
        Skill.entries.forEach { skill ->
            Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(skill.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Ink)
                repeat(2) { sample ->
                    val observation = results.getOrElse(sample * Skill.entries.size + skill.ordinal) { Observation.SKIP }
                    ObservationDot(observation, "${skill.title}, mẫu ${sample + 1}, ${observation.label}")
                }
            }
        }
    }
    ObservationLegend(includeSkipped = results.size < 2 * Skill.entries.size || Observation.SKIP in results, fullLabels = true)
    InfoCard(color = GrnBg) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(30.dp).background(Color(0xFFC5E7CD), CircleShape), contentAlignment = Alignment.Center) {
                LineIcon(Mark.CHECK, Modifier.size(18.dp), color = Grn)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                PathHeading("Kết luận")
                Text(if (baseline.isEmpty()) "Chưa có kết quả đầu vào để đưa ra nhận xét." else reason, color = Ink)
                Text("Trọng tâm gợi ý: ${focus?.title ?: "Cần quan sát thêm"}",
                    style = MaterialTheme.typography.labelLarge, color = Ink)
            }
        }
    }
    if (followUp.isNotEmpty()) {
        AdultFlatButton(if (showLatest) "Xem bài đầu vào" else "Xem lần kiểm tra lại") { showLatest = !showLatest }
    }
}

@Preview(showBackground = true, name = "Reading Path Assessment")
@Composable
private fun ReadingPathScreenPreview() {
    PreviewScreen {
        ReadingPathScreen(
            vm = remember { previewParentViewModel() },
            scope = PreviewScope,
            adult = { it() },
            play = {},
            stop = {},
            effect = {},
            onBack = {},
            onFocusSelected = {}
        )
    }
}
