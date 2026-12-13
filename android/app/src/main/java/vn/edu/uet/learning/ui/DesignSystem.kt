package vn.edu.uet.learning.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.data.ProfileSettings

internal enum class Mark { HOME, BOOK, CHART, PERSON, ADULT, LOCK, AUDIO, PAUSE, HELP, CHECK, ARROW, BACK, SETTINGS, EXIT, CLOSE, PATH, GAME, REFRESH, CLOUD }

@Composable
internal fun LineIcon(mark: Mark, modifier: Modifier = Modifier, color: Color = Purple) {
    Canvas(modifier.size(24.dp)) {
        withTransform({ scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) }) {
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, Offset(x1,y1), Offset(x2,y2), 1.8f, StrokeCap.Round)
            fun outline(points: List<Offset>, closed: Boolean = false) {
                drawPath(Path().apply { moveTo(points[0].x, points[0].y); points.drop(1).forEach { lineTo(it.x,it.y) }; if (closed) close() }, color, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            when (mark) {
                Mark.CLOUD -> {
                    drawPath(Path().apply {
                        moveTo(7f, 18f)
                        cubicTo(1f, 18f, 1f, 9f, 7f, 9f)
                        cubicTo(8f, 2f, 17f, 3f, 18f, 9f)
                        cubicTo(24f, 9f, 24f, 18f, 18f, 18f)
                        close()
                    }, color, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                Mark.HOME -> { outline(listOf(Offset(3f,10f),Offset(12f,3f),Offset(21f,10f))); outline(listOf(Offset(5f,9f),Offset(5f,21f),Offset(10f,21f),Offset(10f,15f),Offset(14f,15f),Offset(14f,21f),Offset(19f,21f),Offset(19f,9f))) }
                Mark.BOOK -> { outline(listOf(Offset(12f,6f),Offset(4f,4f),Offset(4f,19f),Offset(12f,21f),Offset(20f,19f),Offset(20f,4f),Offset(12f,6f)), closed=true); line(12f,6f,12f,21f); line(7f,9f,9f,9.5f); line(15f,9.5f,17f,9f) }
                Mark.CHART -> { line(4f,20f,21f,20f); line(6f,15f,6f,17f); line(12f,10f,12f,17f); line(18f,4f,18f,17f) }
                Mark.ADULT -> {
                    drawCircle(color, 3.2f, Offset(9f, 6f), style = Stroke(1.8f))
                    drawArc(color, 180f, 180f, false, Offset(2f, 12f), Size(14f, 14f), style = Stroke(1.8f))
                    drawRoundRect(color, Offset(13f, 15f), Size(9f, 7f), CornerRadius(1.5f), style = Stroke(1.8f))
                    drawArc(color, 180f, 180f, false, Offset(15f, 11f), Size(5f, 8f), style = Stroke(1.8f))
                }
                Mark.LOCK -> {
                    drawRoundRect(color, Offset(5f, 11f), Size(14f, 10f), CornerRadius(2f), style = Stroke(1.8f))
                    drawArc(color, 180f, 180f, false, Offset(8f, 4f), Size(8f, 13f), style = Stroke(1.8f))
                }
                Mark.PERSON -> { drawCircle(color,3.5f,Offset(12f,7f),style=Stroke(1.8f)); drawArc(color,180f,180f,false,Offset(5f,14f),Size(14f,13f),style=Stroke(1.8f)) }
                Mark.AUDIO -> { outline(listOf(Offset(4f,9f),Offset(8f,9f),Offset(12f,5f),Offset(12f,19f),Offset(8f,15f),Offset(4f,15f)), closed=true); drawArc(color,-60f,120f,false,Offset(10f,4f),Size(12f,16f),style=Stroke(1.8f)); line(16f,10f,16f,14f) }
                Mark.PAUSE -> { line(8f,5f,8f,19f); line(16f,5f,16f,19f) }
                Mark.HELP -> { drawCircle(color,9f,Offset(12f,12f),style=Stroke(1.8f)); drawArc(color,190f,250f,false,Offset(9f,6f),Size(6f,6f),style=Stroke(1.8f)); line(12f,12f,12f,14f); drawCircle(color,1f,Offset(12f,17f)) }
                Mark.CHECK -> outline(listOf(Offset(5f,12f),Offset(10f,17f),Offset(20f,7f)))
                Mark.ARROW -> { line(4f,12f,20f,12f); outline(listOf(Offset(14f,6f),Offset(20f,12f),Offset(14f,18f))) }
                Mark.BACK -> { line(4f,12f,20f,12f); outline(listOf(Offset(10f,6f),Offset(4f,12f),Offset(10f,18f))) }
                Mark.SETTINGS -> { drawCircle(color,7f,Offset(12f,12f),style=Stroke(1.8f)); drawCircle(color,2.5f,Offset(12f,12f),style=Stroke(1.8f)); line(12f,2f,12f,5f);line(12f,19f,12f,22f);line(2f,12f,5f,12f);line(19f,12f,22f,12f) }
                Mark.EXIT -> { outline(listOf(Offset(10f,4f),Offset(4f,4f),Offset(4f,20f),Offset(10f,20f)));line(9f,12f,21f,12f);outline(listOf(Offset(16f,7f),Offset(21f,12f),Offset(16f,17f))) }
                Mark.CLOSE -> { line(6f,6f,18f,18f); line(18f,6f,6f,18f) }
                Mark.GAME -> {
                    outline(
                        listOf(Offset(7f, 6f), Offset(17f, 6f), Offset(20f, 8f), Offset(22f, 16f),
                            Offset(20f, 19f), Offset(17f, 18f), Offset(15f, 15f), Offset(9f, 15f),
                            Offset(7f, 18f), Offset(4f, 19f), Offset(2f, 16f), Offset(4f, 8f)),
                        closed = true
                    )
                    line(6.5f, 10.5f, 10.5f, 10.5f)
                    line(8.5f, 8.5f, 8.5f, 12.5f)
                    drawCircle(color, 1f, Offset(16f, 10f))
                    drawCircle(color, 1f, Offset(18f, 12f))
                }
                Mark.REFRESH -> {
                    drawArc(
                        color, -35f, 305f, false, Offset(4f, 4f), Size(16f, 16f),
                        style = Stroke(1.8f, cap = StrokeCap.Round)
                    )
                    outline(listOf(Offset(18f, 3f), Offset(18f, 8f), Offset(13f, 8f)))
                }
                Mark.PATH -> {
                    drawCircle(color,2f,Offset(6f,5f),style=Stroke(1.8f))
                    drawCircle(color,2f,Offset(18f,19f),style=Stroke(1.8f))
                    outline(listOf(Offset(8f,5f),Offset(16f,5f),Offset(19f,8f),Offset(16f,12f),
                        Offset(8f,12f),Offset(5f,15f),Offset(8f,19f),Offset(16f,19f)))
                }
            }
        }
    }
}

@Composable
internal fun SoftCard(
    modifier: Modifier = Modifier,
    color: Color = Card,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(modifier.fillMaxWidth(), shape = CardShape, color = color,
        border = if (color == Card || color == Color.White) BorderStroke(1.dp, Line) else null) {
        Column(Modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

// Sentence case, no tracking: spaced capitals with Vietnamese diacritics are hard for early readers.
@Composable internal fun Eyebrow(text: String, color: Color = Purple) {
    Text(text, color = color, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
}

// Filter/choice chip whose selected state does not rely on colour alone: it also shows a tick.
@Composable internal fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) }, shape = RoundedCornerShape(14.dp),
        leadingIcon = if (selected) {{ LineIcon(Mark.CHECK, Modifier.size(16.dp), Purple) }} else null,
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Lilac, selectedLabelColor = Purple),
        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected, borderColor = Muted.copy(alpha = .5f),
            selectedBorderColor = Purple, selectedBorderWidth = 1.5.dp))
}

// Switch with a visible off state; the theme outline is too faint on white cards.
@Composable internal fun ContrastSwitch(checked: Boolean) {
    Switch(checked = checked, onCheckedChange = null, colors = SwitchDefaults.colors(
        checkedTrackColor = Purple, uncheckedTrackColor = Color.White, uncheckedThumbColor = Muted, uncheckedBorderColor = Muted))
}

@Composable internal fun Heading(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
}

@Composable internal fun Pill(text: String, color: Color = Lilac, ink: Color = Purple) {
    Surface(shape = RoundedCornerShape(50), color = color) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.bodySmall, color = ink, fontWeight = FontWeight.Medium)
    }
}

@Composable internal fun PrimaryAction(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    vn.edu.uet.learning.ui.components.PrimaryButton(text, enabled = enabled, onClick = onClick)
}

@Composable internal fun Avatar(index: Int, modifier: Modifier = Modifier) {
    val colors = listOf(Lilac, Mint, Peach)
    val inks = listOf(Purple, Leaf, Ochre)
    Box(modifier.size(56.dp).clip(RoundedCornerShape(19.dp)).background(colors[index % 3]), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(36.dp)) {
            val ink = inks[index % 3]
            drawCircle(ink.copy(alpha=.15f), size.width*.46f, center)
            val y = size.height*.46f
            drawCircle(ink,2.2f,Offset(size.width*.35f,y)); drawCircle(ink,2.2f,Offset(size.width*.65f,y))
            drawArc(ink,10f,160f,false,Offset(size.width*.34f,size.height*.51f),Size(size.width*.32f,size.height*.22f),style=Stroke(2.5f,cap=StrokeCap.Round))
        }
    }
}

// Decorative vector artwork scales with the screen and is deliberately absent from TalkBack.
@Composable internal fun StudyArtwork(modifier: Modifier = Modifier, celebration: Boolean = false) {
    Canvas(modifier.fillMaxWidth().height(170.dp)) {
        val s = minOf(size.width / 320f, size.height / 175f)
        withTransform({ translate((size.width - 320f*s)/2f, 0f); scale(s,s,pivot=Offset.Zero) }) {
            drawOval(Color(0xFFDED5F9), Offset(64f,143f), Size(195f,18f))
            drawCircle(Color.White.copy(alpha=.55f),66f,Offset(162f,83f))
            drawCircle(Color(0xFFFFDA91),16f,Offset(262f,39f))
            fun cloud(x: Float,y: Float) { drawRoundRect(Color.White,Offset(x,y),Size(68f,20f),androidx.compose.ui.geometry.CornerRadius(12f));drawCircle(Color.White,16f,Offset(x+25f,y));drawCircle(Color.White,12f,Offset(x+45f,y+1f)) }
            cloud(35f,49f);cloud(219f,106f)
            val left=Path().apply { moveTo(84f,55f);quadraticTo(127f,42f,160f,65f);lineTo(160f,145f);quadraticTo(121f,125f,84f,138f);close() }
            val right=Path().apply { moveTo(160f,65f);quadraticTo(195f,42f,236f,55f);lineTo(236f,138f);quadraticTo(195f,125f,160f,145f);close() }
            drawPath(left,Color(0xFFB7A3E9));drawPath(right,Purple)
            val paperL=Path().apply { moveTo(91f,49f);quadraticTo(127f,40f,158f,61f);lineTo(158f,133f);quadraticTo(127f,114f,91f,126f);close() }
            val paperR=Path().apply { moveTo(162f,61f);quadraticTo(195f,40f,229f,49f);lineTo(229f,126f);quadraticTo(195f,114f,162f,133f);close() }
            drawPath(paperL,Color(0xFFFFFEFA));drawPath(paperR,Color(0xFFF4EFFF))
            for(i in 0..2) {
                val y=84f+i*13f
                drawLine(Color(0xFFDBD2EF),Offset(104f,y),Offset(142f,y+4f),3f,StrokeCap.Round)
                drawLine(Color(0xFFCEC2E8),Offset(179f,y+4f),Offset(215f,y),3f,StrokeCap.Round)
            }
            drawCircle(Purple,2.1f,Offset(146f,66f));drawCircle(Purple,2.1f,Offset(174f,66f))
            drawArc(Purple,0f,180f,false,Offset(153f,69f),Size(14f,8f),style=Stroke(2f,cap=StrokeCap.Round))
            fun sparkle(x:Float,y:Float,r:Float,color:Color) {
                val p=Path().apply { moveTo(x,y-r);quadraticTo(x+2f,y-2f,x+r,y);quadraticTo(x+2f,y+2f,x,y+r);quadraticTo(x-2f,y+2f,x-r,y);quadraticTo(x-2f,y-2f,x,y-r) }
                drawPath(p,color)
            }
            sparkle(61f,112f,9f,Color(0xFFE6A957));sparkle(248f,77f,8f,Purple)
            drawCircle(Color(0xFF77AC94),4f,Offset(78f,22f));drawCircle(Color(0xFFB4A0DD),3f,Offset(216f,19f))
            if(celebration) { sparkle(133f,18f,10f,Color(0xFFE6A957));sparkle(191f,27f,7f,Color(0xFF77AC94));drawCircle(Purple,3f,Offset(44f,82f)) }
        }
    }
}

internal fun levelLabel(level: String) = if (level == "BASIC") "Cơ bản" else "Mở rộng"
// The one set of skill names used on every screen; matches the backend's labels.
internal val SKILL_NAMES = listOf("DETAIL" to "Tìm thông tin", "SEQUENCE" to "Nhận biết trình tự", "MAIN_IDEA" to "Xác định ý chính")
internal fun skillName(skill: String?) = SKILL_NAMES.firstOrNull { it.first == skill }?.second
internal fun skillColor(skill: String) = when(skill) { "DETAIL" -> Lilac; "SEQUENCE" -> Mint; else -> Peach }
internal fun skillInk(skill: String) = when(skill) { "DETAIL" -> Purple; "SEQUENCE" -> Leaf; else -> Ochre }

// Reading text sizes a parent picks in the profile settings: the story, the question and the home message.
internal enum class TextSize(val label: String, val body: TextUnit, val bodyLine: TextUnit, val prompt: TextUnit, val promptLine: TextUnit, val message: TextUnit) {
    SMALL("Nhỏ", 17.sp, 27.sp, 19.sp, 28.sp, 15.sp),
    MEDIUM("Vừa", 20.sp, 32.sp, 23.sp, 32.sp, 17.sp),
    LARGE("Lớn", 25.sp, 38.sp, 26.sp, 38.sp, 22.sp);
    companion object {
        fun of(key: String?) = entries.find { it.name == key } ?: MEDIUM
        // A server without textSize only has largeText.
        fun of(s: ProfileSettings) = s.textSize?.let(::of) ?: if (s.largeText) LARGE else MEDIUM
    }
}

@Composable internal fun ErrorBanner(vm: LearningViewModel) {
    vm.error?.let { message ->
        vn.edu.uet.learning.ui.components.InfoCard(color = PinkBg, outline = Danger.copy(alpha = .4f)) {
            Text(message, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = vm::dismissError) { Text("Đóng thông báo") }
        }
    }
}
