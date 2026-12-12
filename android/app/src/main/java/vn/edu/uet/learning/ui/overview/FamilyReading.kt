package vn.edu.uet.learning.ui.overview

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import vn.edu.uet.learning.R
import vn.edu.uet.learning.ui.*
import vn.edu.uet.learning.ui.components.BookBackButton
import vn.edu.uet.learning.ui.components.InfoCard
import vn.edu.uet.learning.ui.components.InkCard
import vn.edu.uet.learning.ui.components.PrimaryButton
import vn.edu.uet.learning.ui.components.SecondaryButton
import kotlin.math.roundToInt

private data class SharedScene(
    val passage: String,
    val invitation: String,
    val parentPrompt: String,
    val label: String = "Trích thơ"
)

private data class SharedReading(
    val id: String,
    val title: String,
    val author: String,
    val source: String,
    @param:DrawableRes val illustration: Int,
    val imageDescription: String,
    val scenes: List<SharedScene>
) {
    val endStep get() = scenes.size * 2
}

private val sharedReadings = listOf(
    SharedReading(
        "dat-nuoc", "Đất Nước", "Nguyễn Khoa Điềm",
        "https://www.thivien.net/Nguy%E1%BB%85n-Khoa-%C4%90i%E1%BB%81m/%C4%90%E1%BA%A5t-n%C6%B0%E1%BB%9Bc/poem-xjjaVXQQZ3ITuOrC_B4tag",
        R.drawable.family_dat_nuoc,
        "Các bạn nhỏ mặc nhiều trang phục khác nhau đứng cạnh hình bản đồ Việt Nam.",
        listOf(
            SharedScene(
                passage = """
                    Khi ta lớn lên Đất Nước đã có rồi
                    Đất Nước có trong những cái “ngày xửa ngày xưa...” mẹ thường hay kể
                    Đất Nước bắt đầu với miếng trầu bây giờ bà ăn
                    Đất Nước lớn lên khi dân mình biết trồng tre mà đánh giặc
                    Tóc mẹ thì bới sau đầu
                    Cha mẹ thương nhau bằng gừng cay muối mặn
                    Cái kèo, cái cột thành tên
                    Hạt gạo phải một nắng hai sương xay, giã, giần, sàng
                    Đất Nước có từ ngày đó...
                """.trimIndent(),
                invitation = "Con thử kể về một điều con biết về đất nước mình nào?",
                parentPrompt = "Gợi ý cho con kể một kỷ niệm gia đình hoặc một câu chuyện dân gian gắn với đất nước Việt Nam."
            )
        )
    ),
    SharedReading(
        "thu-hoc-sinh", "Thư gửi các học sinh", "Hồ Chí Minh",
        "https://loigiaihay.com/bai-2-thu-gui-cac-hoc-sinh-trang-50-sgk-tieng-viet-lop-5-tap-1-chan-troi-sang-tao-a157409.html",
        R.drawable.family_thu_hoc_sinh,
        "Tranh Bác Hồ mỉm cười và ôm một em nhỏ, xung quanh là các bạn thiếu nhi.",
        listOf(
            SharedScene(
                passage = """
                    Bác mong các cháu chăm ngoan
                    Mai sau gìn giữ giang sơn Lạc Hồng
                    Sao cho nổi tiếng Tiên Rồng
                    Sao cho tỏ mặt nhi đồng Việt Nam.
                """.trimIndent(),
                invitation = "Bác mong các bạn nhỏ làm gì?",
                parentPrompt = "Nếu con hỏi, giải thích rằng “giang sơn” ở đây chỉ đất nước Việt Nam. Rồi cùng con chọn một việc tốt vừa sức để làm trong tuần này.",
                label = "Thơ khởi động"
            )
        )
    ),
    SharedReading(
        "que-huong", "Quê hương", "Đỗ Trung Quân",
        "https://loigiaihay.com/doc-hieu-que-huong-do-trung-quan-luyen-de-doc-hieu-van-8-a193100.html",
        R.drawable.family_que_huong,
        "Làng quê Việt Nam với cây đa, con đường đất, chiếc cầu, dòng nước và những mái nhà.",
        listOf(
            SharedScene(
                passage = """
                    Quê hương là chùm khế ngọt
                    Cho con trèo hái mỗi ngày
                    Quê hương là đường đi học
                    Con về rợp bướm vàng bay.

                    Quê hương là con diều biếc
                    Tuổi thơ con thả trên đồng
                    Quê hương là con đò nhỏ
                    Êm đềm khua nước ven sông
                """.trimIndent(),
                invitation = "Hình ảnh nào trong đoạn thơ làm con nhớ đến một nơi con yêu?",
                parentPrompt = "Mời con kể hoặc vẽ nơi con nhớ. Sau đó bố mẹ kể về một hình ảnh, âm thanh hoặc mùi vị gợi nhớ tuổi thơ của mình."
            )
        )
    )
)

@Composable
internal fun FamilyReadingDialog(
    scope: String,
    size: TextSize,
    onListen: ((String, (Boolean) -> Unit) -> Unit)?,
    onStopListening: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("family_reading", Context.MODE_PRIVATE) }
    var selectedId by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    val selected = sharedReadings.find { it.id == selectedId }
    val storageKey = selected?.let { "$scope/${it.id}" }
    var step by remember(storageKey) {
        val savedStep = if (selected == null || storageKey == null) 0
            else prefs.getInt(storageKey, 0).coerceIn(0, selected.endStep)
        mutableIntStateOf(savedStep)
    }
    val stopListening by rememberUpdatedState(onStopListening)
    DisposableEffect(Unit) { onDispose { stopListening() } }

    fun saveStep(next: Int) {
        if (storageKey == null) return
        onStopListening()
        step = next
        prefs.edit().putInt(storageKey, next).apply()
    }
    fun back() {
        onStopListening()
        if (selected == null) onClose() else selectedId = null
    }

    Dialog(onDismissRequest = ::back, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Surface(Modifier.fillMaxSize(), color = Paper) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BookBackButton(::back)
                    Text("Đọc cùng con", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                }
                if (selected == null) {
                    Column(
                        Modifier.widthIn(max = 680.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Chọn một bài để đọc và kể chuyện cùng bố mẹ.", style = MaterialTheme.typography.bodyLarge)
                        sharedReadings.forEach { reading ->
                            val position = prefs.getInt("$scope/${reading.id}", 0)
                            InkCard(Modifier.fillMaxWidth(), onClick = {
                                if (position >= reading.endStep) prefs.edit().remove("$scope/${reading.id}").apply()
                                selectedId = reading.id
                            }) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val thumbnail = painterResource(reading.illustration)
                                    Image(
                                        thumbnail, contentDescription = null,
                                        Modifier.size(width = 98.dp, height = 68.dp).clip(ControlShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(reading.title, style = MaterialTheme.typography.titleMedium)
                                        Text(reading.author, color = Muted, style = MaterialTheme.typography.bodySmall)
                                        if (position > 0) Text(
                                            if (position >= reading.endStep) "Đọc lại" else "Đọc tiếp",
                                            color = OrgDark, style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    SharedReader(
                        reading = selected,
                        step = step,
                        size = size,
                        onListen = onListen,
                        onStopListening = onStopListening,
                        onStep = ::saveStep,
                        onBack = ::back,
                        modifier = Modifier.weight(1f).widthIn(max = 680.dp).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedReader(
    reading: SharedReading,
    step: Int,
    size: TextSize,
    onListen: ((String, (Boolean) -> Unit) -> Unit)?,
    onStopListening: () -> Unit,
    onStep: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val scene = reading.scenes.getOrNull(step / 2)
    val talking = step % 2 == 1
    var showParentPrompt by rememberSaveable(reading.id, step) { mutableStateOf(false) }
    var listening by remember(reading.id, step) { mutableStateOf(false) }
    var sourceUnavailable by remember(reading.id) { mutableStateOf(false) }
    Column(modifier) {
        key(reading.id, step) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(reading.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                Text(reading.author, color = Muted, style = MaterialTheme.typography.bodyMedium)
                if (scene == null) {
                    InfoCard { Text("Bố mẹ và con đã đọc xong bài này.", style = MaterialTheme.typography.bodyLarge) }
                } else {
                    Text("Phần ${step / 2 + 1}/${reading.scenes.size} · ${if (talking) "Cùng trò chuyện" else "Cùng đọc"}",
                        style = MaterialTheme.typography.labelLarge, color = OrgDark)
                    Image(
                        painterResource(reading.illustration), reading.imageDescription,
                        Modifier.fillMaxWidth().heightIn(max = 280.dp).clip(ControlShape).background(Card),
                        contentScale = ContentScale.Fit
                    )
                    if (talking) {
                        InfoCard {
                            Text(scene.invitation, style = LearnText.copy(fontSize = size.body, lineHeight = size.bodyLine))
                            TextButton(onClick = { showParentPrompt = !showParentPrompt }) {
                                Text(if (showParentPrompt) "Ẩn gợi ý" else "Gợi ý cho bố mẹ")
                            }
                            if (showParentPrompt) Text(scene.parentPrompt, style = MaterialTheme.typography.bodyLarge)
                        }
                        TextButton(onClick = { onStep(step - 1) }) { Text("Xem lại đoạn đọc") }
                    } else {
                        SharedPassageCard(scene, size)
                        onListen?.let { listen ->
                            SecondaryButton(if (listening) "Dừng nghe" else "Nghe đoạn này") {
                                if (listening) onStopListening()
                                else listen(scene.passage) { playing -> listening = playing }
                            }
                        }
                    }
                }
                TextButton(onClick = {
                    onStopListening()
                    sourceUnavailable = try {
                        uriHandler.openUri(reading.source)
                        false
                    } catch (_: IllegalArgumentException) {
                        true
                    }
                }) { Text("Xem bài tại nguồn") }
                if (sourceUnavailable) Text(
                    "Thiết bị chưa mở được nguồn tham khảo.",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = Muted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        val action = when {
            scene == null -> "Về danh sách"
            !talking -> "Cùng trò chuyện"
            step + 1 == reading.endStep -> "Xong bài"
            else -> "Đọc tiếp"
        }
        PrimaryButton(action, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            if (scene == null) onBack() else onStep(step + 1)
        }
    }
}

@Composable
private fun SharedPassageCard(scene: SharedScene, size: TextSize) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    InkCard {
        Text(scene.label, color = Muted, style = MaterialTheme.typography.labelMedium)
        Text(
            scene.passage,
            modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(scroll),
            style = LearnText.copy(fontSize = size.body, lineHeight = size.bodyLine)
        )
        val maxScroll = scroll.maxValue
        if (maxScroll in 1 until Int.MAX_VALUE) {
            Slider(
                value = (scroll.value / maxScroll.toFloat()).coerceIn(0f, 1f),
                onValueChange = { position ->
                    scope.launch { scroll.scrollTo((position * maxScroll).roundToInt()) }
                },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Vị trí trong đoạn đọc" }
            )
        }
    }
}
