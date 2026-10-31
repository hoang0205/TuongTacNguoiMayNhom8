package vn.edu.uet.learning.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val Ink = Color(0xFF292742)
internal val Muted = Color(0xFF716F81)
internal val Purple = Color(0xFF6854CB)
internal val Lilac = Color(0xFFEFEBFF)
internal val Mint = Color(0xFFE3F3EB)
internal val Peach = Color(0xFFFFEEE3)
internal val Line = Color(0xFFEAE7F1)
internal val Paper = Color(0xFFFAF9FD)

@Composable
fun LearningTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Purple, onPrimary = Color.White, primaryContainer = Lilac,
            onPrimaryContainer = Ink, secondary = Color(0xFF35765F), secondaryContainer = Mint,
            background = Paper, onBackground = Ink, surface = Color.White, onSurface = Ink,
            onSurfaceVariant = Muted, outline = Line, outlineVariant = Line,
            error = Color(0xFFB4454A), errorContainer = Color(0xFFFFECEC)
        ),
        typography = Typography(
            headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 43.sp, letterSpacing = (-1).sp),
            headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 37.sp, letterSpacing = (-.5).sp),
            headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
            titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
            titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 25.sp),
            bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 27.sp),
            bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 24.sp),
            bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 20.sp),
            labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp)
        ),
        shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp)),
        content = content
    )
}
