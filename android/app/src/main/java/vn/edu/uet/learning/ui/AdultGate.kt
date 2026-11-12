package vn.edu.uet.learning.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.random.Random

private const val MAX_ATTEMPTS = 3

// Prevents accidental taps by a child; it is not access control. The backend still checks every request.
@Composable internal fun AdultGate(onPass:()->Unit,onDismiss:()->Unit) {
    var a by rememberSaveable { mutableIntStateOf(Random.nextInt(12,20)) }
    var b by rememberSaveable { mutableIntStateOf(Random.nextInt(3,10)) }
    var answer by rememberSaveable { mutableStateOf("") }
    var attempts by rememberSaveable { mutableIntStateOf(0) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    val focus=remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    fun check() {
        if(answer.toIntOrNull()==a*b) { onPass(); return }
        attempts++; answer=""
        if(attempts>=MAX_ATTEMPTS) {
            a=Random.nextInt(12,20);b=Random.nextInt(3,10);attempts=0
            message="Đã đổi sang phép tính khác."
        } else message="Chưa đúng. Còn ${MAX_ATTEMPTS-attempts} lần thử."
    }
    AlertDialog(onDismissRequest=onDismiss,title={Text("Dành cho người lớn")},
        text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Phần này để người lớn quản lý. Hãy nhập kết quả phép tính:")
            Text("$a × $b = ?",Modifier.semantics{contentDescription="$a nhân $b bằng bao nhiêu?"},style=MaterialTheme.typography.headlineSmall)
            OutlinedTextField(answer,{value->answer=value.filter(Char::isDigit).take(3)},label={Text("Kết quả")},placeholder={Text("Nhập số")},
                modifier=Modifier.fillMaxWidth().focusRequester(focus),singleLine=true,shape=RoundedCornerShape(16.dp),
                // The theme outline is too faint on the tinted dialog; give the field a visible box.
                colors=OutlinedTextFieldDefaults.colors(unfocusedBorderColor=Muted,focusedBorderColor=Purple,
                    unfocusedContainerColor=Color.White,focusedContainerColor=Color.White),
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.NumberPassword,imeAction=ImeAction.Done),
                keyboardActions=KeyboardActions(onDone={if(answer.isNotEmpty()) check()}))
            message?.let { Text(it,Modifier.semantics{liveRegion=LiveRegionMode.Polite},color=MaterialTheme.colorScheme.error) }
        }},
        confirmButton={TextButton(onClick=::check,enabled=answer.isNotEmpty(),modifier=Modifier.heightIn(min=48.dp)){Text("Xác nhận")}},
        dismissButton={TextButton(onClick=onDismiss,modifier=Modifier.heightIn(min=48.dp)){Text("Quay lại")}})
}
