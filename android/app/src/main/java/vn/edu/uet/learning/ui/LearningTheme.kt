package vn.edu.uet.learning.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.edu.uet.learning.R

internal val Paper = Color(0xFFFBF3E4)
internal val Ink = Color(0xFF3B2516)
internal val Muted = Color(0xFF7A5A40)
internal val Card = Color(0xFFFFFAF1)
internal val Soft = Color(0xFFF6E2C4)
internal val Org = Color(0xFFC94A20)
internal val OrgDark = Color(0xFF8F3417)
internal val Yel = Color(0xFFFFD66B)
internal val Grn = Color(0xFF3F7D4E)
internal val GrnBg = Color(0xFFE3F1DF)
internal val PinkBg = Color(0xFFFDE7E1)
internal val Sky = Color(0xFFCFE8F3)
internal val Meadow = Color(0xFFDCEDB9)
internal val Danger = Color(0xFF982E25)
internal val Line = Color(0xFFDCC7AA)
internal val ControlShape = RoundedCornerShape(16.dp)
internal val CardShape = RoundedCornerShape(22.dp)

// Existing lesson and progress screens share the palette during the migration.
internal val Purple = OrgDark
internal val Lilac = Soft
internal val Mint = GrnBg
internal val Peach = Yel
internal val Leaf = Grn
internal val Ochre = Muted

@OptIn(ExperimentalTextApi::class)
private val Lexend = FontFamily(
    listOf(400, 600, 700, 800).map { weight ->
        Font(R.font.lexend, weight = FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
    }
)
private val Andika = FontFamily(
    Font(R.font.andika_regular, FontWeight.Normal),
    Font(R.font.andika_bold, FontWeight.Bold)
)
private val OpenDyslexic = FontFamily(
    Font(R.font.opendyslexic_regular, FontWeight.Normal),
    Font(R.font.opendyslexic_bold, FontWeight.Bold)
)
private val LocalReadingFont = staticCompositionLocalOf { Andika }

internal val LearnText: TextStyle
    @Composable get() = TextStyle(
        fontFamily = LocalReadingFont.current, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 39.sp
    )

private fun appTypography(family: FontFamily): Typography {
    fun uiStyle(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
        TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

    return Typography(
            displayLarge = uiStyle(57, 64, FontWeight.ExtraBold), displayMedium = uiStyle(45, 52, FontWeight.ExtraBold),
            displaySmall = uiStyle(36, 44, FontWeight.ExtraBold), headlineLarge = uiStyle(32, 40, FontWeight.ExtraBold),
            headlineMedium = uiStyle(27, 35, FontWeight.Bold), headlineSmall = uiStyle(24, 32, FontWeight.Bold),
            titleLarge = uiStyle(20, 28, FontWeight.Bold), titleMedium = uiStyle(17, 25, FontWeight.SemiBold),
            titleSmall = uiStyle(15, 22, FontWeight.SemiBold), bodyLarge = uiStyle(17, 27),
            bodyMedium = uiStyle(16, 24), bodySmall = uiStyle(14, 20), labelLarge = uiStyle(16, 22, FontWeight.SemiBold),
            labelMedium = uiStyle(14, 20, FontWeight.SemiBold), labelSmall = uiStyle(13, 18, FontWeight.SemiBold)
    )
}

private val DefaultTypography = appTypography(Lexend)
private val OpenDyslexicTypography = appTypography(OpenDyslexic)

@Composable
fun LearningTheme(openDyslexic: Boolean = false, content: @Composable () -> Unit) {
    val readingFont = if (openDyslexic) OpenDyslexic else Andika
    CompositionLocalProvider(LocalReadingFont provides readingFont) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = Org, onPrimary = Color.White, primaryContainer = Soft, onPrimaryContainer = Ink,
                secondary = Grn, secondaryContainer = GrnBg, background = Paper, onBackground = Ink,
                surface = Card, surfaceVariant = Soft, onSurface = Ink, onSurfaceVariant = Muted, outline = Muted,
                outlineVariant = Line, error = Danger, onError = Color.White, errorContainer = PinkBg, onErrorContainer = Ink
            ),
            typography = if (openDyslexic) OpenDyslexicTypography else DefaultTypography,
            shapes = Shapes(small = ControlShape, medium = CardShape, large = CardShape),
            content = content
        )
    }
}
