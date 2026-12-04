package vn.edu.uet.learning.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.ui.*

@Composable
private fun InkSurface(
    modifier: Modifier,
    color: Color,
    shape: Shape,
    shadow: Color,
    shadowX: Dp,
    shadowY: Dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.padding(end = shadowX, bottom = shadowY)) {
        Box(Modifier.matchParentSize().offset(x = shadowX, y = shadowY).background(shadow, shape))
        Box(Modifier.fillMaxWidth().clip(shape).background(color).border(2.5.dp, Ink, shape), content = content)
    }
}

@Composable
internal fun InkCard(
    modifier: Modifier = Modifier,
    color: Color = Card,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val playEffect = LocalPlayEffect.current
    val interaction = if (onClick == null) null else remember { MutableInteractionSource() }
    val action = if (onClick == null) Modifier else Modifier.clickable(
        interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button,
        onClick = {
            playEffect(Effect.TAP)
            onClick()
        }
    )
    Box(modifier.then(action)) {
        val visual = if (interaction == null) Modifier else Modifier.pressScale(interaction, enabled)
        InkSurface(visual, color, CardShape, Ink, 4.dp, 4.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
    }
}

@Composable
internal fun BookBackButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier.width(47.dp).clickable(
            interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick
        ).semantics { contentDescription = "Quay lại" }
    ) {
        InkSurface(Modifier.pressScale(interaction), Card, ControlShape, Ink, 3.dp, 3.dp) {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                LineIcon(Mark.BACK, color = Ink)
            }
        }
    }
}

@Composable
internal fun InfoCard(
    modifier: Modifier = Modifier,
    color: Color = GrnBg,
    outline: Color = Color(0xFFB9D4B6),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().background(color, shape).border(1.5.dp, outline, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
internal fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Org,
    onClick: () -> Unit
) {
    BookButton(text, modifier, enabled, if (enabled) color else Soft, if (enabled) Color.White else Muted,
        if (enabled) OrgDark else Line, 0.dp, 4.dp, 56.dp, onClick)
}

@Composable
internal fun SecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    onClick: () -> Unit
) {
    BookButton(text, modifier, enabled, Card, if (enabled) Ink else Muted, Ink, 3.dp, 3.dp, minHeight, onClick)
}

@Composable
private fun BookButton(
    text: String, modifier: Modifier, enabled: Boolean, background: Color, foreground: Color,
    shadow: Color, shadowX: Dp, shadowY: Dp, minHeight: Dp, onClick: () -> Unit
) {
    val playEffect = LocalPlayEffect.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier.clickable(
            interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button,
            onClick = {
                playEffect(Effect.TAP)
                onClick()
            }
        )
    ) {
        InkSurface(Modifier.pressScale(interaction, enabled), background, ControlShape, shadow, shadowX, shadowY) {
            Box(
                Modifier.fillMaxWidth().heightIn(min = minHeight).padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text, color = foreground, style = MaterialTheme.typography.labelLarge, fontSize = 18.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
internal fun <T> SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSelect: (T) -> Unit
) {
    Row(modifier.fillMaxWidth().selectableGroup().background(Soft, ControlShape).border(1.dp, Line, ControlShape).padding(3.dp)) {
        options.forEach { (value, label) ->
            val active = value == selected
            val shape = RoundedCornerShape(13.dp)
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp)
                    .selectable(
                        active, interactionSource = interaction, indication = null,
                        enabled = enabled, role = Role.RadioButton, onClick = { onSelect(value) }
                    )
                    .pressScale(interaction, enabled).clip(shape)
                    .background(if (active) Card else Color.Transparent)
                    .then(if (active) Modifier.border(1.dp, Ink, shape) else Modifier)
                    .padding(horizontal = 3.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = if (active) Ink else Muted)
            }
        }
    }
}

@Composable
internal fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    control: @Composable RowScope.() -> Unit
) {
    val action = if (onClick == null) Modifier else Modifier.bookClickable(enabled = enabled, onClick = onClick)
    Row(
        modifier.fillMaxWidth().clip(ControlShape).background(Card).border(1.dp, Line, ControlShape)
            .then(action).heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        control()
    }
}
