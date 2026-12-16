package vn.edu.uet.learning.ui.games

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import vn.edu.uet.learning.ui.PreviewScope
import vn.edu.uet.learning.ui.PreviewScreen
import vn.edu.uet.learning.ui.previewPronunciationSamples
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.gson.JsonParseException
import java.io.IOException
import java.io.Reader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.uet.learning.ui.Card
import vn.edu.uet.learning.ui.ControlShape
import vn.edu.uet.learning.ui.Effect
import vn.edu.uet.learning.ui.Grn
import vn.edu.uet.learning.ui.Ink
import vn.edu.uet.learning.ui.LearnText
import vn.edu.uet.learning.ui.Line
import vn.edu.uet.learning.ui.LocalPlayEffect
import vn.edu.uet.learning.ui.Muted
import vn.edu.uet.learning.ui.Org
import vn.edu.uet.learning.ui.OrgDark
import vn.edu.uet.learning.ui.Paper
import vn.edu.uet.learning.ui.Soft
import vn.edu.uet.learning.ui.TextSize
import vn.edu.uet.learning.ui.Yel
import vn.edu.uet.learning.ui.components.InkCard
import vn.edu.uet.learning.ui.components.PrimaryButton
import vn.edu.uet.learning.ui.components.SegmentedControl
import vn.edu.uet.learning.ui.components.rememberMotionEnabled
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

private val ModeOptions = PronunciationMode.entries.map { it to it.label }
private val FeedbackShape = RoundedCornerShape(12.dp)

private data class NonLaContent(
    val samples: List<PronunciationSample>,
    val reviewContexts: Map<String, String>
)

private fun <T> readGameAsset(context: Context, path: String, parse: (Reader) -> T): T? = try {
    context.assets.open(path).bufferedReader().use(parse)
} catch (_: IOException) {
    null
} catch (_: IllegalArgumentException) {
    null
} catch (_: JsonParseException) {
    null
}

@Composable
internal fun NonLaGameScreen(
    scope: String,
    active: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    readingSize: TextSize = TextSize.MEDIUM
) {
    val scroll = rememberScrollState()
    val loaded = if (LocalInspectionMode.current) {
        remember { NonLaContent(previewPronunciationSamples(), emptyMap()) }
    } else {
        val context = LocalContext.current.applicationContext
        produceState<NonLaContent?>(initialValue = null, key1 = context) {
            value = withContext(Dispatchers.IO) {
                val samples = readGameAsset(context, PronunciationDataset.ASSET_PATH, PronunciationDataset::parse)
                val reviewContexts = readGameAsset(
                    context, PronunciationDataset.REVIEW_ASSET_PATH, PronunciationDataset::parseReviewContexts
                )
                NonLaContent(samples.orEmpty(), reviewContexts.orEmpty())
            }
        }.value
    }

    Column(
        modifier.fillMaxSize().background(Paper).verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 580.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Text(
                "Nón lá vượt từ",
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                color = Ink
            )
            Text("Đọc theo nhịp của con để đưa nón lá qua từng chướng ngại vật.",
                style = MaterialTheme.typography.bodyMedium, color = Muted)
            when {
                loaded == null -> InkCard { Text("Đang mở trò chơi…", color = Muted) }
                loaded.samples.isEmpty() -> InkCard { Text("Chưa mở được bộ từ luyện đọc.", color = Ink) }
                else -> NonLaBoard(scope, active, loaded, readingSize, scroll, onDone)
            }
        }
    }
}

@Composable
private fun NonLaBoard(
    scope: String,
    active: Boolean,
    content: NonLaContent,
    readingSize: TextSize,
    scroll: ScrollState,
    onDone: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val isPreview = LocalInspectionMode.current
    val mic = remember(context, scope, isPreview) {
        OnDeviceGameMic(context, enabled = !isPreview)
    }
    val tabActive by rememberUpdatedState(active)
    val motionEnabled = rememberMotionEnabled()
    val playEffect = LocalPlayEffect.current
    val coroutineScope = rememberCoroutineScope()
    val jump = remember { Animatable(0f) }
    var mode by rememberSaveable(scope) { mutableStateOf(PronunciationMode.WORD) }
    var seed by rememberSaveable(scope) { mutableLongStateOf(Random.nextLong()) }
    var completed by rememberSaveable(scope) { mutableIntStateOf(0) }
    var selectedReviewIds by rememberSaveable(scope) { mutableStateOf<List<String>>(emptyList()) }
    var reviewIndex by rememberSaveable(scope) { mutableIntStateOf(-1) }
    var paused by rememberSaveable(scope) { mutableStateOf(false) }
    // Entry requires a tap even when a previous round was saved after leaving the tab.
    var started by remember(scope) { mutableStateOf(false) }
    var feedback by remember(scope) { mutableStateOf<String?>(null) }
    var jumpingPrompt by remember(scope) { mutableStateOf<PronunciationSample?>(null) }
    var foreground by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var permissionGranted by remember(context) {
        mutableStateOf(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var permissionRequested by rememberSaveable(scope) { mutableStateOf(false) }
    var permissionInFlight by remember(scope) { mutableStateOf(false) }
    var micUnavailable by remember(scope) { mutableStateOf(false) }
    var retry by remember(scope) { mutableIntStateOf(0) }
    var busyRetries by remember(scope) { mutableIntStateOf(0) }
    val round = remember(content.samples, mode, seed) {
        PronunciationDataset.round(content.samples, mode, Random(seed))
    }
    val reviewOptions = remember(round, content.reviewContexts) {
        round.mapNotNull { sample ->
            content.reviewContexts[sample.id]?.let { PronunciationDataset.reviewPrompt(sample, it) }
        }
    }
    val reviewQueue = remember(reviewOptions, selectedReviewIds) {
        reviewOptions.filter { it.sample.id in selectedReviewIds }.take(MAX_REVIEW_WORDS)
    }
    val reviewing = reviewIndex >= 0 && reviewQueue.isNotEmpty()
    val total = if (reviewing) reviewQueue.size else round.size
    val progress = if (reviewing) reviewIndex else completed
    val jumping = jumpingPrompt != null
    val displayCompleted = if (jumping) progress - 1 else progress
    val done = progress >= total && !jumping
    val reviewPrompt = if (reviewing) reviewQueue.getOrNull(displayCompleted) else null
    val prompt = jumpingPrompt ?: if (reviewing) reviewPrompt?.sample else round.getOrNull(completed)
    val canPlay = started && active && foreground && !paused && !jumping && !done
    val manualMode = !mic.available || micUnavailable ||
        (permissionRequested && !permissionGranted && !permissionInFlight)

    fun reset(nextMode: PronunciationMode) {
        mic.stop()
        mode = nextMode
        seed = Random.nextLong()
        completed = 0
        reviewIndex = -1
        selectedReviewIds = emptyList()
        paused = false
        feedback = null
        micUnavailable = false
        retry = 0
        busyRetries = 0
    }

    fun leaveGame() {
        started = false
        reset(mode)
        onDone()
    }

    fun advance() {
        if (!started || !tabActive || !foreground || paused || jumpingPrompt != null) return
        val previous = prompt ?: return
        mic.stop()
        feedback = null
        retry = 0
        busyRetries = 0
        if (motionEnabled) jumpingPrompt = previous
        if (reviewing) reviewIndex++ else completed++
        playEffect(if (!reviewing && completed == round.size) Effect.CHEER else Effect.MAY_BOING)
        if (motionEnabled) {
            coroutineScope.launch {
                try {
                    jump.animateTo(1f, tween(440, easing = LinearEasing))
                } finally {
                    jumpingPrompt = null
                    jump.snapTo(0f)
                }
            }
        }
    }

    LaunchedEffect(seed, started, reviewing, done) { scroll.scrollTo(0) }

    val requestMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        permissionInFlight = false
    }
    LaunchedEffect(canPlay, permissionGranted, permissionRequested) {
        if (canPlay && mic.available && !permissionGranted && !permissionRequested) {
            permissionRequested = true
            permissionInFlight = true
            requestMic.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val shouldListen = canPlay && mic.available && permissionGranted && !permissionInFlight && !micUnavailable
    LaunchedEffect(shouldListen, seed, reviewing, prompt?.id, retry) {
        if (!shouldListen) {
            mic.stop()
            return@LaunchedEffect
        }
        val sample = prompt ?: return@LaunchedEffect
        // Give the recognizer time to release the previous session and keep the jump sound out of its input.
        delay(if (retry == 0) 230.milliseconds else 650.milliseconds)
        if (!started || !tabActive || !foreground || paused || jumpingPrompt != null) return@LaunchedEffect
        mic.start(
            onResult = { alternatives ->
                busyRetries = 0
                val matched = reviewPrompt?.matches(alternatives) ?: matchesPronunciation(sample.text, alternatives)
                if (matched) {
                    advance()
                } else {
                    feedback = "Mây chưa nhận ra. Con thử đọc lại nhé."
                    retry++
                }
            },
            onUnavailable = { error ->
                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY && busyRetries < 2) {
                    busyRetries++
                    retry++
                } else {
                    micUnavailable = true
                }
            }
        )
    }

    DisposableEffect(lifecycle, mic) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    permissionGranted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    foreground = true
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    foreground = false
                    mic.stop()
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mic.stop()
        }
    }

    InkCard {
        SegmentedControl(ModeOptions, mode, enabled = active && !jumping) {
            if (it != mode) {
                started = false
                reset(it)
            }
        }
        if (round.isEmpty()) {
            Text("Chưa có mục đọc ở chế độ này.", color = Muted)
            return@InkCard
        }
        if (!started) {
            val resuming = completed > 0
            RiceFieldScene(0f)
            Text(
                when {
                    done -> "Lượt trước đã hoàn thành"
                    resuming -> "Lượt chơi đang dở"
                    else -> "Sẵn sàng chưa?"
                },
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge, color = Ink
            )
            val taskLabel = if (mode == PronunciationMode.WORD) "từ" else "cụm từ"
            Text(
                "Mỗi lượt có ${round.size} $taskLabel. Con đọc theo nhịp của mình.",
                style = MaterialTheme.typography.bodyMedium, color = Muted
            )
            PrimaryButton(
                when {
                    done -> "Xem kết quả"
                    resuming -> "Tiếp tục"
                    else -> "Bắt đầu"
                },
                Modifier.fillMaxWidth(), enabled = active && foreground
            ) {
                paused = false
                started = true
            }
            return@InkCard
        }
        if (done) {
            if (reviewing) {
                NonLaReviewComplete(count = total, onReplay = { reset(mode) }, onDone = ::leaveGame)
            } else {
                NonLaGameEnding(
                    roundSize = round.size,
                    reviewOptions = reviewOptions.map { it.sample },
                    selectedReviewIds = selectedReviewIds,
                    onToggleReview = { id ->
                        selectedReviewIds = toggleReviewWord(selectedReviewIds, id)
                    },
                    onReview = {
                        if (reviewQueue.isNotEmpty()) {
                            feedback = null
                            retry = 0
                            busyRetries = 0
                            reviewIndex = 0
                        }
                    },
                    onReplay = { reset(mode) },
                    onDone = ::leaveGame
                )
            }
            return@InkCard
        }
        RiceFieldScene(jump.value)
        Row(
            Modifier.fillMaxWidth().semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(displayCompleted.toFloat(), 0f..total.toFloat())
            },
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(total) { index ->
                val segmentColor = when {
                    index < displayCompleted -> Org
                    index == displayCompleted -> Yel
                    else -> Soft
                }
                Box(Modifier.weight(1f).height(7.dp).background(segmentColor, FeedbackShape))
            }
        }
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                when {
                    paused -> "Đang nghỉ"
                    reviewing -> "Luyện lại · ${displayCompleted + 1}/$total"
                    else -> "Đọc thành tiếng · Lượt ${displayCompleted + 1}/$total"
                },
                style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = Muted
            )
            if (reviewPrompt != null) {
                Text(
                    "Đọc từ được tô màu hoặc đọc cả câu.",
                    style = MaterialTheme.typography.bodySmall, color = Muted, textAlign = TextAlign.Center
                )
                val sentence = remember(reviewPrompt) {
                    buildAnnotatedString {
                        append(reviewPrompt.sentence.substring(0, reviewPrompt.highlight.first))
                        withStyle(SpanStyle(color = OrgDark, background = Soft, fontWeight = FontWeight.Bold)) {
                            append(reviewPrompt.sentence.substring(reviewPrompt.highlight))
                        }
                        append(reviewPrompt.sentence.substring(reviewPrompt.highlight.last + 1))
                    }
                }
                Text(
                    sentence,
                    Modifier.fillMaxWidth().semantics { heading(); liveRegion = LiveRegionMode.Polite },
                    style = LearnText.copy(fontSize = readingSize.prompt, lineHeight = readingSize.promptLine),
                    color = Ink, textAlign = TextAlign.Center
                )
            } else {
                Text(
                    prompt?.text.orEmpty(),
                    Modifier.fillMaxWidth().semantics { heading(); liveRegion = LiveRegionMode.Polite },
                    style = LearnText.copy(
                        fontSize = (readingSize.prompt.value + 8).sp,
                        lineHeight = (readingSize.promptLine.value + 8).sp
                    ),
                    color = Ink, textAlign = TextAlign.Center
                )
            }
            Text(
                when {
                    paused -> "Nón lá đang đợi con."
                    jumping -> "Nón lá nhảy qua rồi!"
                    permissionInFlight -> "Cho phép micro để Mây nghe con đọc."
                    micUnavailable || !mic.available -> "Thiết bị chưa nhận diện được tiếng Việt. Con có thể đọc rồi bấm bên dưới."
                    manualMode -> "Micro chưa được cấp quyền. Con có thể đọc rồi bấm bên dưới."
                    feedback != null -> feedback.orEmpty()
                    mic.listening -> "Mây đang nghe…"
                    else -> "Mây đang chuẩn bị nghe."
                },
                Modifier.heightIn(min = 28.dp).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                color = when {
                    jumping -> Grn
                    mic.listening -> OrgDark
                    else -> Muted
                }
            )
        }
        if (paused) {
            PrimaryButton("Tiếp tục chơi", Modifier.fillMaxWidth(), enabled = active) { paused = false }
        } else if (manualMode) {
            PrimaryButton("Con đã đọc xong", Modifier.fillMaxWidth(), enabled = canPlay) { advance() }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            if (!paused) {
                TextButton(
                    onClick = { mic.stop(); feedback = null; paused = true },
                    enabled = canPlay
                ) { Text("Tạm dừng", color = if (canPlay) OrgDark else Muted) }
            }
            TextButton(onClick = { reset(mode) }, enabled = active && !jumping) {
                Text("Chơi lại", color = if (active && !jumping) OrgDark else Muted)
            }
        }
    }
}

private class OnDeviceGameMic(private val context: Context, enabled: Boolean) {
    val available = enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    private var recognizer by mutableStateOf<SpeechRecognizer?>(null)
    val listening get() = recognizer != null

    fun start(onResult: (List<String>) -> Unit, onUnavailable: (Int?) -> Unit) {
        if (!available || Build.VERSION.SDK_INT < Build.VERSION_CODES.S || listening) return
        val session = try {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } catch (_: RuntimeException) {
            onUnavailable(null)
            return
        }
        recognizer = session
        session.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onResults(results: Bundle?) {
                if (recognizer !== session) return
                val alternatives = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                stop()
                onResult(alternatives)
            }

            override fun onError(error: Int) {
                if (recognizer !== session) return
                stop()
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    onResult(emptyList())
                } else {
                    onUnavailable(error)
                }
            }
        })
        try {
            session.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            })
        } catch (_: RuntimeException) {
            stop()
            onUnavailable(null)
        }
    }

    fun stop() {
        val active = recognizer ?: return
        recognizer = null
        active.destroy()
    }
}

private val SkyWash = Color(0xFFE8F0E1)
private val FarHill = Color(0xFFD3E1C8)
private val NearHill = Color(0xFFBFD4B3)
private val Track = Color(0xFFF2D9A9)
private val TrackMark = Color(0xFF967245)
private val RiceStem = Color(0xFF567151)
private val RiceGrain = Color(0xFFB78444)
private val Stone = Color(0xFFB9AA98)
private val HatGold = Color(0xFFF6CF78)

@Composable
private fun RiceFieldScene(progress: Float) {
    Canvas(Modifier.fillMaxWidth().height(150.dp).clip(ControlShape).border(1.dp, Line, ControlShape)) {
        val ground = size.height * .79f
        val dp = 1.dp.toPx()
        drawRect(SkyWash)
        drawCircle(Yel, 17 * dp, Offset(size.width * .83f, ground * .30f))
        drawCloud(Offset(size.width * .18f, ground * .29f), dp)
        drawCloud(Offset(size.width * .57f, ground * .20f), dp * .62f)
        drawHill(-size.width * .12f, size.width * .65f, ground, 33 * dp, FarHill)
        drawHill(size.width * .29f, size.width * 1.17f, ground, 45 * dp, NearHill)
        drawHill(-size.width * .08f, size.width * .75f, ground, 20 * dp, FarHill)
        drawRect(Track, Offset(0f, ground), Size(size.width, size.height - ground))
        drawLine(Ink, Offset(0f, ground), Offset(size.width, ground), 1.4f * dp)

        val dotSpacing = 14 * dp
        val stride = (size.width * .64f / (dotSpacing * 3)).roundToInt().coerceAtLeast(1) * dotSpacing * 3
        val shift = stride * progress
        repeat(((size.width + stride) / dotSpacing).roundToInt() + 1) { step ->
            drawCircle(TrackMark, .9f * dp, Offset(step * dotSpacing - shift, ground + (5 + step % 3 * 4) * dp))
        }
        val obstacle = size.width * .54f
        for (x in listOf(obstacle - shift, obstacle + stride - shift)) {
            if (x < -26 * dp || x > size.width + 26 * dp) continue
            val rock = Path().apply {
                moveTo(x - 14 * dp, ground)
                lineTo(x - 6 * dp, ground - 8 * dp)
                lineTo(x + 4 * dp, ground - 9 * dp)
                lineTo(x + 15 * dp, ground)
                close()
            }
            drawPath(rock, Stone)
            drawPath(rock, Ink, style = Stroke(1.3f * dp, join = StrokeJoin.Round))
            drawRice(Offset(x + 13 * dp, ground), dp)
        }
        repeat(3) { drawRice(Offset(size.width - (37 - it * 8) * dp, ground), dp * (.7f + it * .1f)) }
        val arc = sin(progress * PI).toFloat()
        val hatX = size.width * .22f + arc * 8 * dp
        val hatY = ground - 3 * dp - arc * 54 * dp
        drawOval(TrackMark.copy(alpha = .34f), Offset(hatX - 19 * dp, ground - 1 * dp), Size(38 * dp, 5 * dp))
        translate(hatX, hatY) { drawHat(dp) }
    }
}

private fun DrawScope.drawCloud(center: Offset, scale: Float) {
    drawRoundRect(Card, Offset(center.x - 24 * scale, center.y), Size(48 * scale, 11 * scale), CornerRadius(6 * scale))
    drawCircle(Card, 9 * scale, center + Offset(-12 * scale, 0f))
    drawCircle(Card, 13 * scale, center + Offset(2 * scale, -5 * scale))
    drawCircle(Card, 8 * scale, center + Offset(16 * scale, 1 * scale))
}

private fun DrawScope.drawHill(left: Float, right: Float, bottom: Float, rise: Float, color: Color) {
    drawPath(Path().apply {
        moveTo(left, bottom)
        quadraticTo((left + right) / 2, bottom - rise * 2, right, bottom)
        close()
    }, color)
}

private fun DrawScope.drawRice(base: Offset, unit: Float) {
    val tip = base + Offset(5 * unit, -18 * unit)
    drawLine(RiceStem, base, tip, 1.3f * unit, StrokeCap.Round)
    drawLine(RiceStem, base + Offset(2 * unit, -5 * unit), base + Offset(-5 * unit, -12 * unit),
        1.1f * unit, StrokeCap.Round)
    drawLine(RiceStem, base + Offset(3 * unit, -7 * unit), base + Offset(10 * unit, -12 * unit),
        1.1f * unit, StrokeCap.Round)
    drawOval(RiceGrain, tip + Offset(-1.8f * unit, -4 * unit), Size(3.6f * unit, 7 * unit))
}

private fun DrawScope.drawHat(unit: Float) {
    val hat = Path().apply {
        moveTo(-26 * unit, 0f)
        lineTo(1 * unit, -25 * unit)
        lineTo(27 * unit, 0f)
        quadraticTo(0f, 7 * unit, -26 * unit, 0f)
        close()
    }
    drawPath(hat, HatGold)
    drawPath(hat, Ink, style = Stroke(1.8f * unit, join = StrokeJoin.Round))
    drawLine(TrackMark, Offset(1 * unit, -23 * unit), Offset(-9 * unit, -2 * unit), 1.1f * unit)
    drawLine(TrackMark, Offset(1 * unit, -23 * unit), Offset(13 * unit, -2 * unit), 1.1f * unit)
    drawPath(Path().apply {
        moveTo(-24 * unit, -1 * unit)
        quadraticTo(0f, -9 * unit, 24 * unit, -1 * unit)
    }, TrackMark, style = Stroke(1 * unit))
    drawCircle(Ink, 1.3f * unit, Offset(-5 * unit, -1 * unit))
    drawCircle(Ink, 1.3f * unit, Offset(6 * unit, -1 * unit))
}

@Preview(showBackground = true, name = "Non La Game Screen")
@Composable
private fun NonLaGameScreenPreview() {
    PreviewScreen {
        NonLaGameScreen(scope = PreviewScope, active = true, onDone = {})
    }
}
