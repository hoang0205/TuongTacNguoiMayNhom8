package vn.edu.uet.learning

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.edu.uet.learning.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle=SystemBarStyle.light(android.graphics.Color.TRANSPARENT,android.graphics.Color.TRANSPARENT),
            navigationBarStyle=SystemBarStyle.light(android.graphics.Color.TRANSPARENT,android.graphics.Color.TRANSPARENT)
        )
        setContent { LearningTheme { LearningApp() } }
    }
}

private enum class Page(val label:String,val mark:Mark) {
    HOME("Trang chủ",Mark.HOME), LIBRARY("Khám phá",Mark.BOOK),
    GAMES("Trò chơi",Mark.GAME), PROGRESS("Tiến độ",Mark.CHART)
}

@Composable private fun LearningApp(vm:LearningViewModel=viewModel()) {
    val context=LocalContext.current
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    val speech=remember(context) { ReadAloud(context) }
    val effects=remember(context) { Effects(context) }
    DisposableEffect(speech,effects,lifecycle) {
        val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_STOP) speech.stop() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer);speech.shutdown();effects.release() }
    }
    LaunchedEffect(vm.paused,vm.lesson?.id,vm.loggedIn,vm.result?.submissionId,vm.editorOpen) { speech.stop() }
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var gameTopic by rememberSaveable { mutableIntStateOf(0) }
    var activeGame by rememberSaveable { mutableStateOf<GameKind?>(null) }
    val inGame = vm.loggedIn && !vm.isTeacher && vm.profile != null && !vm.editorOpen &&
        vm.lesson == null && page == Page.GAMES && activeGame != null
    // Go home only when the profile really changes. Resetting on every recreation (e.g. rotation) changed the
    // content key and threw away the lesson's current question.
    var pageProfile by rememberSaveable { mutableStateOf(vm.profile?.id) }
    LaunchedEffect(vm.profile?.id) {
        if (vm.profile?.id != pageProfile) {
            pageProfile = vm.profile?.id
            page = Page.HOME
            gameTopic = 0
            activeGame = null
        }
    }
    var confirmClose by remember { mutableStateOf(false) }
    var confirmAdvance by remember { mutableStateOf(false) }
    var childWants by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var gatedAction by remember { mutableStateOf<(()->Unit)?>(null) }

    // The teacher view has no child mode, so it needs no gate.
    fun requireAdult(action:()->Unit) { if(vm.isTeacher || vm.adultUnlocked()) action() else gatedAction=action }
    fun openRecommendation() {
        val recommendation=vm.progress?.recommendation ?: return
        if(recommendation.needsAdultConfirmation) { childWants=false;confirmAdvance=true }
        else vm.lessons.find{it.id==recommendation.lessonId}?.let(vm::openLesson)
    }

    // Every screen states its title, its way back and whether it belongs to the adult area, in one place.
    val bar=when {
        !vm.loggedIn -> TopBarSpec("Mây Học",null,adult=false,brand=true)
        vm.isTeacher -> when {
            vm.student!=null -> TopBarSpec(vm.student!!.name,vm::closeStudent,adult=true)
            vm.openedClass!=null -> TopBarSpec(vm.openedClass!!.name,vm::closeClass,adult=true)
            else -> TopBarSpec("Lớp của bạn",null,adult=true)
        }
        vm.editorOpen -> TopBarSpec(if(vm.editing==null) "Thêm hồ sơ cho con" else "Hồ sơ và cài đặt",vm::closeEditor,adult=true)
        vm.profile==null -> TopBarSpec("Mây Học",null,adult=false,brand=true)
        vm.lesson!=null -> TopBarSpec(vm.lesson!!.title,{ if(!vm.busy) confirmClose=true },adult=false)
        page==Page.HOME -> TopBarSpec("Mây Học",null,adult=false,brand=true)
        page==Page.LIBRARY -> TopBarSpec("Góc khám phá",{ page=Page.HOME },adult=false)
        inGame -> TopBarSpec(activeGame!!.label, { activeGame = null }, adult = false)
        page == Page.GAMES -> TopBarSpec("Trò chơi", { page = Page.HOME }, adult = false)
        else -> TopBarSpec("Tiến độ của ${vm.profile?.name}",{ page=Page.HOME },adult=true)
    }
    BackHandler(enabled=bar.onBack!=null) { bar.onBack?.invoke() }
    // A lesson replaces the whole frame with its own focus bar and action bar.
    val inLesson=vm.loggedIn && !vm.isTeacher && !vm.editorOpen && vm.profile!=null && vm.lesson!=null
    fun read(segments:List<String>) {
        if(speech.speak(segments,speech.choice(vm.profile?.id))) vm.selectPresentationMode("AUDIO")
        else Toast.makeText(context,"Hãy cài giọng đọc tiếng Việt trong cài đặt chuyển văn bản thành giọng nói của thiết bị.",Toast.LENGTH_LONG).show()
    }

    Scaffold(containerColor=Paper,
        topBar={
            if(!inLesson) TopBar(bar) {
                if(vm.loggedIn && !inGame) Box {
                    IconButton(onClick={menu=true},modifier=Modifier.semantics{contentDescription="Tùy chọn tài khoản"}) { LineIcon(Mark.PERSON) }
                    DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
                        if(vm.lesson==null && vm.profile!=null && !vm.editorOpen) {
                            DropdownMenuItem(text={Text("Hồ sơ và cài đặt")},enabled=!vm.busy,onClick={menu=false;requireAdult(vm::openEditProfile)},leadingIcon={LineIcon(Mark.SETTINGS)})
                            DropdownMenuItem(text={Text("Đổi hồ sơ")},enabled=!vm.busy,onClick={menu=false;requireAdult(vm::switchProfile)},leadingIcon={LineIcon(Mark.PERSON)})
                        }
                        DropdownMenuItem(text={Text("Đăng xuất")},enabled=!vm.busy,onClick={menu=false;requireAdult{speech.stop();vm.logout()}},leadingIcon={LineIcon(Mark.EXIT)})
                    }
                }
            }
        },
        bottomBar={
            if(vm.loggedIn && !vm.isTeacher && vm.profile!=null && vm.lesson==null && !vm.editorOpen && !inGame) Surface(color=Color.White) {
                NavigationBar(containerColor=Color.White,tonalElevation=0.dp) {
                    Page.entries.forEach { item ->
                        NavigationBarItem(selected=page==item,onClick={if(item==Page.PROGRESS && page!=item) requireAdult{page=item} else page=item},
                            icon={ if (item == Page.LIBRARY) BookSymbol(BookActivity.READ, Modifier.size(28.dp)) else LineIcon(item.mark,color=if(page==item) Purple else Muted) },label={Text(item.label)},
                            colors=NavigationBarItemDefaults.colors(indicatorColor=Lilac,selectedTextColor=Purple,unselectedTextColor=Muted))
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding),contentAlignment=Alignment.TopCenter) {
            // The profile form scrolls on its own so its save button can stay pinned at the bottom.
            if(vm.loggedIn && !vm.isTeacher && vm.editorOpen) Box(Modifier.widthIn(max=840.dp)) { ProfileEditorScreen(vm,speech,effects) }
            else if(inLesson) LessonScreen(vm,speech=speech,onRead=::read,onPause={speech.stop();vm.togglePause()},onExit={ if(!vm.busy) confirmClose=true },requireAdult=::requireAdult,
                onEffect={ if(effects.enabled(vm.profile?.id)) effects.play(it) })
            else if (inGame) GameScreen(gameTopics[gameTopic], activeGame!!, vm.textSize, vm.reduceMotion) { activeGame = null }
            else key(vm.loggedIn,vm.profile?.id,vm.lesson?.id,page,vm.result?.submissionId,vm.openedClass?.id,vm.student?.id) {
                Column(Modifier.widthIn(max=840.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=16.dp),
                    verticalArrangement=Arrangement.spacedBy(18.dp)) {
                    if(vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth(),color=Purple,trackColor=Lilac)
                    ErrorBanner(vm)
                    when {
                        !vm.loggedIn -> LoginScreen(vm)
                        vm.isTeacher -> TeacherScreen(vm)
                        vm.profile==null -> ProfilesScreen(vm) { requireAdult(vm::openNewProfile) }
                        page==Page.HOME -> HomeScreen(vm,::openRecommendation) { page=Page.LIBRARY }
                        page==Page.LIBRARY -> ExploreLibrary(vm, speech)
                        page==Page.GAMES -> GamesLobby(gameTopic, { gameTopic = it }, { activeGame = it })
                        else -> ProgressScreen(vm.progress,vm.busy,vm::refresh,onSettings={requireAdult(vm::openEditProfile)})
                    }
                    Text("Bản mẫu nhóm 8 · Dữ liệu mô phỏng",Modifier.align(Alignment.CenterHorizontally).padding(top=6.dp,bottom=12.dp),style=MaterialTheme.typography.bodySmall,color=Muted)
                }
            }
        }
    }
    if(confirmClose) AlertDialog(onDismissRequest={confirmClose=false},title={Text("Rời hoạt động?")},
        text={Text(if(vm.result!=null) "Kết quả đã được máy chủ xác nhận lưu." else if(vm.locked)
            "Lượt gửi chưa nhận được xác nhận. Nên ở lại và gửi lại để biết kết quả. Rời đi sẽ xóa bản nháp trên thiết bị."
            else "Câu trả lời chưa gửi sẽ bị xóa. Em có thể chọn tạm nghỉ để giữ lại.")},
        confirmButton={TextButton(onClick={speech.stop();vm.closeLesson();confirmClose=false}){Text("Rời hoạt động")}},
        dismissButton={TextButton(onClick={confirmClose=false}){Text("Ở lại")}})
    if(confirmAdvance) AlertDialog(onDismissRequest={confirmAdvance=false},title={Text("Cùng chọn bước tiếp theo")},
        text={Column {
            Text("Em vẫn có thể tiếp tục ở mức hiện tại hoặc tạm nghỉ.")
            CheckRow("Trẻ muốn tiếp tục",childWants){childWants=!childWants}
            Text("Sau đó người lớn xác nhận thử mức mở rộng.",style=MaterialTheme.typography.bodySmall,color=Muted)
        }},
        confirmButton={TextButton(enabled=childWants,onClick={
            confirmAdvance=false
            requireAdult{vm.lessons.find{it.id==vm.progress?.recommendation?.lessonId}?.let(vm::openLesson)}
        }){Text("Thử bài mới")}},
        dismissButton={TextButton(onClick={confirmAdvance=false}){Text("Để sau")}})
    gatedAction?.let { action ->
        AdultGate(onPass={vm.unlockAdult();gatedAction=null;action()},onDismiss={gatedAction=null})
    }
}

@Composable private fun CheckRow(text:String,checked:Boolean,onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().toggleable(value=checked,role=Role.Checkbox,onValueChange={onClick()}).heightIn(min=52.dp).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
        Checkbox(checked=checked,onCheckedChange=null);Text(text,Modifier.weight(1f).padding(start=10.dp))
    }
}
