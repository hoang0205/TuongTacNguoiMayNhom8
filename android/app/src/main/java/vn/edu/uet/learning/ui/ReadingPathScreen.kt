package vn.edu.uet.learning.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import kotlinx.coroutines.delay
import vn.edu.uet.learning.ui.components.InfoCard
import vn.edu.uet.learning.ui.components.MayBubble
import vn.edu.uet.learning.ui.components.PrimaryButton
import vn.edu.uet.learning.ui.components.SegmentedControl
import vn.edu.uet.learning.ui.path.AdultPathBar
import vn.edu.uet.learning.ui.path.AdultPageBody
import vn.edu.uet.learning.ui.path.AdultPageFooter
import vn.edu.uet.learning.ui.path.pathPictureResource

private enum class PathPage { CHECK, REVIEW, REPORT }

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
        mutableStateOf(
            when {
                startFollowUp && plan != null -> PathPage.CHECK
                showAssessmentReport -> PathPage.REPORT
                else -> PathPage.CHECK
            }
        )
    }
    var first by rememberSaveable(scope, startFollowUp) { mutableStateOf(!startFollowUp || plan?.baseline.isNullOrEmpty()) }
    var returnToReport by rememberSaveable(scope) { mutableStateOf(false) }
    var answers by rememberSaveable(scope) { mutableStateOf(arrayListOf<String>()) }
    var savedFocus by rememberSaveable(scope) { mutableStateOf<Focus?>(null) }
    fun home() {
        stop()
        onBack()
    }
    fun begin(initial: Boolean) = adult {
        returnToReport = page == PathPage.REPORT
        first = initial
        answers = arrayListOf()
        page = PathPage.CHECK
    }

    fun leaveAssessment() {
        stop()
        if (returnToReport && page != PathPage.REPORT) page = PathPage.REPORT else home()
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
    val isAdultReport = (showAssessmentReport || startFollowUp) && page == PathPage.REPORT
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (confirmedFocus != null) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                AssessmentSuccess("Đã lưu lộ trình cho con.")
            }
        } else key(page, if (page == PathPage.CHECK) answers.size else 0) {
            val current = plan
            when (page) {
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
                            effect(Effect.CHEER)
                            page = PathPage.REVIEW
                        }
                    }
                }
                PathPage.REVIEW -> {
                    val results = remember(answers) { answers.map(Observation::valueOf) }
                    val (suggested, reason) = remember(results) { suggestPath(results) }
                    var focus by rememberSaveable { mutableStateOf(suggested) }
                    var showDetails by rememberSaveable { mutableStateOf(!first) }
                    AdultPathBar("Kết quả kiểm tra", "Quay lại", ::leaveAssessment)
                    AdultPageBody(Modifier.weight(1f), spacing = 8.dp) {
                        ErrorBanner(vm)
                        if (results.any { it != Observation.SKIP }) {
                            AssessmentSuccess("Con đã làm xong bài kiểm tra!")
                        }
                        if (first) {
                            PathHeading("Chọn mục tiêu cùng con")
                            Text(reason, color = Muted, style = MaterialTheme.typography.bodyMedium)
                            FocusOptions(suggested, focus) { focus = it }
                            TextButton(onClick = { showDetails = !showDetails }) {
                                Text(if (showDetails) "Ẩn kết quả từng mục" else "Xem kết quả từng mục")
                            }
                        }
                        if (showDetails) {
                            Report(if (first) results else current?.baseline.orEmpty(), if (first) emptyList() else results)
                        }
                    }
                    if (first) {
                        AdultPageFooter {
                            PrimaryButton("Lưu lộ trình", enabled = focus != null) {
                                focus?.let {
                                    save(ReadingPlan(it, baseline = results, assessedOn = assessmentToday()))
                                    savedFocus = it
                                }
                            }
                        }
                    } else if (current != null) {
                        AdultPageFooter {
                            PrimaryButton("Lưu lần kiểm tra") {
                                save(current.copy(followUp = results, assessedOn = assessmentToday()))
                                if (showAssessmentReport || startFollowUp) page = PathPage.REPORT else leaveAssessment()
                            }
                        }
                    }
                }
                PathPage.REPORT -> {
                    if (isAdultReport) AdultPathBar("Báo cáo kiểm tra", reportBackLabel, ::home)
                    AdultPageBody(Modifier.weight(1f)) {
                        ErrorBanner(vm)
                        if (current != null) {
                            Text(assessmentDateLabel(current.assessedOn), style = MaterialTheme.typography.bodyMedium, color = Muted)
                        }
                        Report(current?.baseline.orEmpty(), current?.followUp.orEmpty())
                    }
                    AdultPageFooter {
                        if (isAdultReport) {
                            PrimaryButton(if (current?.baseline.isNullOrEmpty()) "Làm bài đầu vào" else "Kiểm tra lại") {
                                begin(current?.baseline.isNullOrEmpty())
                            }
                        } else Secondary("Về lộ trình", ::home)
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
private fun PathHeading(text: String) = Text(text, style = MaterialTheme.typography.titleLarge, color = Ink)

@Composable
private fun Secondary(text: String, action: () -> Unit) {
    OutlinedButton(
        action, Modifier.fillMaxWidth().heightIn(min = 48.dp),
        border = BorderStroke(1.dp, Purple.copy(alpha = .60f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ReadingBox(text: String, size: TextSize, singleWord: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Line)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            fontSize = if (singleWord) 32.sp else size.prompt,
            lineHeight = if (singleWord) 40.sp else size.promptLine,
            style = LearnText,
            color = Ink
        )
    }
}

@Composable
private fun FocusOptions(suggested: Focus?, selection: Focus?, action: (Focus) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Focus.entries.forEach { focus ->
            AssessmentOption(
                if (focus == suggested) "${focus.title} (gợi ý)" else focus.title,
                selected = focus == selection
            ) { action(focus) }
        }
    }
}

@Composable
private fun AssessmentOption(
    label: String,
    selected: Boolean,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    onClick: () -> Unit
) {
    val playEffect = LocalPlayEffect.current
    val shape = ControlShape
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = if (selected) GrnBg else Card,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Grn else Line)
    ) {
        Row(
            Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = {
                playEffect(Effect.SELECT)
                onClick()
            })
                .heightIn(min = 44.dp).padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Grn))
            Text(label, color = Ink, style = style)
        }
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
    val scrollState = remember { ScrollState(0) }
    if (pause) {
        AdultPageBody(Modifier.weight(1f)) {
            PathHeading("Mình nghỉ một chút nhé")
            Text("Mây giữ nguyên câu con đang làm.")
            PrimaryButton("Tiếp tục") { pause = false }
            Secondary("Rời bài kiểm tra", onExit)
        }
        return
    }

    val count = Skill.entries.size
    TopBar(TopBarSpec(
        item.skill.title, onBack = onExit, adult = true, backLabel = "Rời bài kiểm tra",
        subtitle = "Mẫu ${index / count + 1}, Mục ${index % count + 1}/$count"
    )) {
        TextButton(onClick = { stop(); pause = true }) { Text("Nghỉ", color = Ink) }
    }
    AdultPageBody(
        Modifier.weight(1f), scrollState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), spacing = 6.dp
    ) {
        banner()
        if (audioEnabled) {
            val label = when (item.skill) {
                Skill.LISTEN -> "Nghe đoạn và câu hỏi"
                Skill.VOCAB -> "Nghe câu hỏi và lựa chọn"
                else -> "Nghe hướng dẫn"
            }
            ListenButton(label, Modifier.fillMaxWidth()) { play(item.listeningSegments(readInstruction)) }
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
        Text(item.prompt.forAssessment(), fontSize = size.message, color = Ink)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val choices = if (options.isEmpty()) ReportObservations.map { it.label } else options
            val style = if (options.isEmpty()) MaterialTheme.typography.bodyMedium
                else LearnText.copy(fontSize = size.body, lineHeight = size.bodyLine)
            choices.forEachIndexed { choice, label ->
                AssessmentOption(label.forAssessment(), selected == choice, style) { selected = choice }
            }
        }
        if (options.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(support, { support = it })
                Text("Có gợi ý thêm hoặc đọc hộ ngoài yêu cầu", Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall, color = Ink)
            }
        }
    }
    AdultPageFooter {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton("Lưu và tiếp tục", Modifier.weight(1.25f), enabled = selected >= 0) {
                record(
                    if (options.isEmpty()) ReportObservations[selected]
                    else if (support) Observation.HELP
                    else if (selected == item.answer) Observation.YES
                    else Observation.NO
                )
            }
            TextButton(onClick = { record(Observation.SKIP) }, modifier = Modifier.weight(1f)) {
                Text("Bỏ qua", maxLines = 1)
            }
        }
    }
}

private fun String.forAssessment() = replace("Người lớn nghe trẻ", "Người lớn nghe con")
    .replace("cách trẻ", "cách con").replace('\u00b7', ',')

@Composable
private fun Report(baseline: List<Observation>, followUp: List<Observation>) {
    var showLatest by rememberSaveable(baseline.size, followUp.size) { mutableStateOf(followUp.isNotEmpty()) }
    val results = if (showLatest) followUp else baseline
    val (focus, reason) = remember(results) { suggestPath(results) }

    if (followUp.isNotEmpty()) {
        SegmentedControl(listOf(false to "Bài đầu vào", true to "Kiểm tra lại"), showLatest) { showLatest = it }
    }
    InfoCard(color = Card, outline = Line) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (showLatest) "Kiểm tra lại" else "Bài đầu vào", Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium, color = Ink)
            Text("Mẫu 1", Modifier.width(58.dp), style = MaterialTheme.typography.labelSmall, color = Muted)
            Text("Mẫu 2", Modifier.width(58.dp), style = MaterialTheme.typography.labelSmall, color = Muted)
        }
        Skill.entries.forEach { skill ->
            HorizontalDivider(color = Line)
            Row(Modifier.fillMaxWidth().heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(skill.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                repeat(2) { sample ->
                    val observation = results.getOrElse(sample * Skill.entries.size + skill.ordinal) { Observation.SKIP }
                    Box(Modifier.width(58.dp), contentAlignment = Alignment.Center) {
                        ObservationDot(observation, "${skill.title}, mẫu ${sample + 1}, ${observation.chartLabel}")
                    }
                }
            }
        }
        ObservationLegend(includeSkipped = results.size < 2 * Skill.entries.size || Observation.SKIP in results)
    }
    MayBubble(
        when {
            results.isEmpty() -> "Mây sẽ nhận xét khi con làm xong bài kiểm tra."
            focus == null -> reason
            else -> "$reason Mây gợi ý luyện ${focus.title.lowercase()}."
        }
    )
}
