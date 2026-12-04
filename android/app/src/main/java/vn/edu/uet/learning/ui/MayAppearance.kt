package vn.edu.uet.learning.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.edu.uet.learning.ui.components.MayCloud

internal enum class MayColor(val colorLabel: String, val fill: Color) {
    CREAM("Kem", Card),
    MINT("Xanh ngọc", Color(0xFFDCF3EE)),
    PINK("Hồng", Color(0xFFFDE7EF)),
    YELLOW("Vàng nhạt", Color(0xFFFFEBAE));

    companion object {
        private const val PREFS = "may_appearance"

        fun load(context: Context, profileKey: String?): MayColor {
            if (profileKey == null) return CREAM
            val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(profileKey, null)
            return entries.firstOrNull { it.name == stored } ?: legacyColor(context, profileKey)
        }

        private fun legacyColor(context: Context, profileKey: String): MayColor {
            val prefix = "$profileKey/"
            val color = context.getSharedPreferences("path_companion", Context.MODE_PRIVATE).all
                .asSequence()
                .filter { it.key.startsWith(prefix) }
                .mapNotNull { (key, value) ->
                    val session = key.removePrefix(prefix).substringBefore('/').toIntOrNull()
                    val appearance = when (value) {
                        "MAY" -> CREAM
                        "BONG" -> MINT
                        "DOM" -> PINK
                        else -> null
                    }
                    if (session != null && appearance != null) Triple(session, key.endsWith("/true"), appearance)
                    else null
                }.maxWithOrNull(compareBy({ it.first }, { it.second }))?.third ?: return CREAM
            save(context, profileKey, color)
            return color
        }

        fun save(context: Context, profileKey: String, color: MayColor) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(profileKey, color.name).apply()
        }
    }
}

internal val LocalMayColor = compositionLocalOf { MayColor.CREAM }
internal val LocalSetMayColor = compositionLocalOf<(MayColor) -> Unit> { {} }

@Composable
internal fun MayColorPicker(enabled: Boolean) {
    val playEffect = LocalPlayEffect.current
    val selectedColor = LocalMayColor.current
    val setColor = LocalSetMayColor.current
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        MayCloud(diameter = 84.dp, cheerful = true, line = "Học vui nhé!")
    }
    Row(
        Modifier.fillMaxWidth().selectableGroup().semantics { contentDescription = "Màu của Mây" },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MayColor.entries.forEach { color ->
            val selected = color == selectedColor
            Column(
                Modifier.weight(1f).selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = {
                    playEffect(Effect.SELECT)
                    setColor(color)
                })
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    Modifier.size(44.dp).background(color.fill, CircleShape)
                        .border(2.dp, if (selected) Org else Ink, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) LineIcon(Mark.CHECK, Modifier.size(20.dp), Ink)
                }
                Text(color.colorLabel, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
    }
}
