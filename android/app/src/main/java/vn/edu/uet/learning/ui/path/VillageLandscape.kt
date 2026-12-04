package vn.edu.uet.learning.ui.path

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import vn.edu.uet.learning.ui.Meadow
import vn.edu.uet.learning.ui.components.GardenScene

private val Grass = Color(0xFFD0DEB7)
private val Sapling = Color(0xFF9EC19B)
private val Foliage = Color(0xFF67947A)
private val Wood = Color(0xFFAA7956)
private val Clay = Color(0xFFC87A62)
private val RoofShadow = Color(0xFFA75A4C)
private val Wall = Color(0xFFFFEAC2)
private val Water = Color(0xFFA2C9CE)
private val Ripple = Color(0xFFF4F9F4)
private val Gold = Color(0xFFF2C556)
private val Stone = Color(0xFFCED3C1)

@Composable
internal fun VillageGarden(modifier: Modifier = Modifier) {
    Box(modifier.background(Meadow)) {
        Box(Modifier.fillMaxWidth().height(136.dp)) {
            GardenScene(Modifier.matchParentSize(), mapBackdrop = true)
            Box(Modifier.matchParentSize().background(
                Brush.verticalGradient(0f to Meadow.copy(alpha = .2f), .65f to Meadow.copy(alpha = .68f), 1f to Meadow)
            ))
        }
        Canvas(Modifier.matchParentSize()) {
            val unit = 1.dp.toPx()
            scale(unit, unit, pivot = Offset.Zero) {
                val width = size.width / unit
                val height = size.height / unit
                sprigs(width * .13f, height * .57f)
                pebble(width * .88f, height * .74f)
                sprigs(width * .15f, height * .9f)
            }
        }
    }
}

internal fun DrawScope.drawStoryVignette(storyId: String, firstVisit: Boolean) {
    when (storyId) {
        "khan-len" -> if (firstVisit) hillsideHome() else orchard()
        "chiec-o" -> if (firstVisit) umbrella() else schoolGate()
        "be-ca" -> pond(firstVisit)
        "vuon-rau" -> vegetableGarden(firstVisit)
        else -> orchard()
    }
}

private fun DrawScope.patch(width: Float = 98f) {
    drawOval(Grass.copy(alpha = .7f), Offset(-width / 2, -4f), Size(width, 29f))
    drawOval(Grass.copy(alpha = .55f), Offset(-width * .33f, 13f), Size(width * .66f, 16f))
}

private fun DrawScope.tree(x: Float, base: Float, fruit: Boolean = false) {
    drawOval(Grass, Offset(x - 19f, base - 5f), Size(39f, 13f))
    drawLine(Wood, Offset(x, base), Offset(x, base - 29f), 4f, StrokeCap.Round)
    drawLine(Wood, Offset(x, base - 10f), Offset(x + 8f, base - 20f), 2f, StrokeCap.Round)
    drawCircle(Foliage, 16f, Offset(x + 6f, base - 23f))
    drawCircle(Sapling, 16f, Offset(x - 9f, base - 24f))
    drawCircle(Sapling, 18f, Offset(x, base - 34f))
    drawOval(Grass, Offset(x - 9f, base - 44f), Size(13f, 6f))
    if (fruit) {
        drawCircle(Clay, 3f, Offset(x - 10f, base - 24f))
        drawCircle(Gold, 3.5f, Offset(x + 4f, base - 34f))
        drawCircle(Clay, 2.8f, Offset(x + 12f, base - 19f))
    }
}

private fun DrawScope.sprigs(x: Float, y: Float) {
    for (stem in listOf(-7f, 5f, 14f)) {
        val root = Offset(x + stem, y + 8f)
        drawLine(Foliage, root, root + Offset(-2f, -10f), 1.4f, StrokeCap.Round)
        drawOval(Sapling, root + Offset(-6f, -8f), Size(7f, 4f))
    }
}

private fun DrawScope.pebble(x: Float, y: Float) {
    drawOval(Stone, Offset(x - 4f, y - 2f), Size(9f, 4f))
    drawOval(Ripple, Offset(x - 3f, y - 1.5f), Size(4.5f, 1.5f))
}

private fun DrawScope.hillsideHome() {
    patch()
    tree(31f, 6f, fruit = true)
    drawRoundRect(Wall, Offset(-33f, -24f), Size(52f, 39f), CornerRadius(4f))
    drawRoundRect(Color(0xFFAD834F), Offset(-10f, -7f), Size(13f, 22f), CornerRadius(3f))
    drawCircle(Wall, 1.4f, Offset(-1f, 5f))
    drawRoundRect(Water, Offset(-28f, -15f), Size(12f, 11f), CornerRadius(2f))
    drawLine(Ripple, Offset(-22f, -15f), Offset(-22f, -4f), 1.2f)
    drawLine(Ripple, Offset(-28f, -9f), Offset(-16f, -9f), 1.2f)
    drawPath(Path().apply {
        moveTo(-41f, -25f)
        lineTo(-17f, -47f)
        quadraticTo(-14f, -49f, -11f, -47f)
        lineTo(25f, -25f)
        quadraticTo(28f, -22f, 23f, -21f)
        lineTo(-40f, -21f)
        close()
    }, Clay)
    drawLine(RoofShadow, Offset(-36f, -25f), Offset(19f, -25f), 2f, StrokeCap.Round)
    pebble(-3f, 21f)
    sprigs(-35f, 17f)
}

private fun DrawScope.orchard() {
    patch(92f)
    tree(-18f, 10f, fruit = true)
    tree(21f, 3f, fruit = true)
    drawLine(Wood, Offset(-34f, 18f), Offset(35f, 16f), 2.2f, StrokeCap.Round)
    for (post in -30..30 step 12) {
        drawLine(Wood, Offset(post.toFloat(), 21f), Offset(post.toFloat(), 10f), 2.3f, StrokeCap.Round)
    }
    pebble(15f, 24f)
}

private fun DrawScope.umbrella() {
    patch(94f)
    drawOval(Water, Offset(-35f, 12f), Size(32f, 10f))
    drawOval(Water.copy(alpha = .65f), Offset(11f, 18f), Size(26f, 7f))
    drawLine(Ripple, Offset(-28f, 16f), Offset(-13f, 16f), 1.3f, StrokeCap.Round)
    drawPath(Path().apply {
        moveTo(3f, -31f)
        lineTo(3f, 11f)
        quadraticTo(3f, 23f, 12f, 18f)
    }, Wood, style = Stroke(3.4f, cap = StrokeCap.Round))
    drawPath(Path().apply {
        moveTo(-36f, -10f)
        cubicTo(-33f, -34f, -14f, -46f, 3f, -45f)
        cubicTo(21f, -44f, 37f, -31f, 43f, -10f)
        quadraticTo(33f, -17f, 24f, -10f)
        quadraticTo(13f, -17f, 3f, -10f)
        quadraticTo(-7f, -17f, -19f, -10f)
        quadraticTo(-26f, -16f, -36f, -10f)
        close()
    }, Gold)
    drawPath(Path().apply {
        moveTo(3f, -44f)
        quadraticTo(-15f, -35f, -19f, -10f)
        quadraticTo(-6f, -16f, 3f, -10f)
        close()
    }, Wall)
    drawCircle(Wood, 2f, Offset(3f, -46f))
}

private fun DrawScope.schoolGate() {
    patch()
    tree(-31f, 8f)
    drawRoundRect(Wall, Offset(-23f, -13f), Size(59f, 30f), CornerRadius(4f))
    drawRoundRect(Foliage, Offset(-7f, -11f), Size(27f, 30f), CornerRadius(4f))
    for (bar in -1..17 step 6) {
        drawLine(Sapling, Offset(bar.toFloat(), -7f), Offset(bar.toFloat(), 15f), 1.5f)
    }
    drawPath(Path().apply {
        moveTo(-30f, -13f)
        lineTo(-19f, -27f)
        lineTo(31f, -27f)
        lineTo(43f, -13f)
        close()
    }, Clay)
    drawLine(RoofShadow, Offset(-27f, -13f), Offset(40f, -13f), 2f, StrokeCap.Round)
    pebble(26f, 21f)
}

private fun DrawScope.pond(withFish: Boolean) {
    patch(105f)
    drawOval(Foliage.copy(alpha = .38f), Offset(-45f, -22f), Size(90f, 49f))
    drawOval(Water, Offset(-43f, -21f), Size(85f, 45f))
    drawArc(Ripple, 120f, 118f, false, Offset(-37f, -17f), Size(72f, 31f), style = Stroke(1.5f, cap = StrokeCap.Round))
    drawArc(Ripple, -34f, 108f, false, Offset(-31f, -11f), Size(65f, 26f), style = Stroke(1.4f, cap = StrokeCap.Round))
    for (x in listOf(-36f, 27f)) {
        drawOval(Foliage, Offset(x, -5f), Size(16f, 7f))
        drawCircle(Clay, 3.6f, Offset(x + 9f, -3f))
        drawCircle(Wall, 2f, Offset(x + 9f, -5f))
    }
    if (withFish) {
        fish(-13f, 7f, Gold)
        fish(10f, -8f, Clay)
    } else {
        fish(3f, 3f, Gold)
    }
    sprigs(-32f, 20f)
    pebble(31f, 19f)
}

private fun DrawScope.fish(x: Float, y: Float, color: Color) {
    drawOval(color, Offset(x - 8f, y - 3f), Size(15f, 7f))
    drawPath(Path().apply {
        moveTo(x - 5f, y)
        lineTo(x - 12f, y - 4f)
        lineTo(x - 12f, y + 4f)
        close()
    }, color)
    drawCircle(RoofShadow, 1.1f, Offset(x + 4f, y - .2f))
}

private fun DrawScope.vegetableGarden(withCan: Boolean) {
    patch()
    for (row in 0..2) {
        val y = row * 12f - 16f
        drawRoundRect(Wood.copy(alpha = .68f), Offset(-43f + row * 4f, y), Size(65f, 9f), CornerRadius(5f))
        for (x in -33..8 step 12) {
            drawOval(if (row == 1) Foliage else Sapling, Offset(x + row * 3f, y - 4f), Size(10f, 8f))
            if (row == 2) drawCircle(Clay, 3f, Offset(x + row * 3f + 7f, y + 1f))
        }
    }
    if (withCan) {
        drawRoundRect(Water, Offset(15f, -26f), Size(25f, 19f), CornerRadius(5f))
        drawArc(Foliage, -130f, 225f, false, Offset(29f, -31f), Size(18f, 18f), style = Stroke(2f))
        drawLine(Foliage, Offset(17f, -14f), Offset(6f, -21f), 3f, StrokeCap.Round)
    } else {
        tree(29f, -5f, fruit = true)
    }
    sprigs(17f, 14f)
}
