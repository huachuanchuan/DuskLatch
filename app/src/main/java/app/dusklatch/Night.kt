package app.dusklatch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF0D1020)
val Panel = Color(0xFF191D33)
val Iris = Color(0xFFC3B6FF)
val Mist = Color(0xFFAEB4D0)
val Peach = Color(0xFFFFCA9D)
val Night = darkColorScheme(
    primary = Iris, onPrimary = Color(0xFF241755),
    secondary = Peach, surface = Panel, background = Ink,
    onSurface = Color(0xFFF4F3FF), onBackground = Color(0xFFF4F3FF),
    onSurfaceVariant = Mist, outline = Color(0xFF717895)
)

@Composable
fun Sky(label: String, title: String, detail: String, action: () -> Unit) {
    Surface(onClick = action, shape = RoundedCornerShape(24.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Canvas(Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawRect(Brush.linearGradient(listOf(Color(0xFF2E305D), Color(0xFF4C4787), Color(0xFFAE7FA6))))
                val moon = Offset(w * .82f, h * .36f)
                val r = minOf(w * .084f, h * .19f)
                drawCircle(Brush.radialGradient(listOf(Color(0x44FFD6B5), Color.Transparent), moon, r * 2.7f), r * 2.7f, moon)
                drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFF5DF), Peach), moon.y - r, moon.y + r), r, moon)
                for (i in 1..24) {
                    val x = ((i * 37) % 100) / 100f
                    val y = ((i * 59) % 67) / 100f
                    drawCircle(Color.White.copy(alpha = if (x > .55f) .6f else .18f),
                        if (i % 4 == 0) 1.1.dp.toPx() else .6.dp.toPx(), Offset(w * x, h * y))
                }
                fun ridge(color: Long, vararg heights: Float) {
                    val path = Path().apply {
                        moveTo(0f, h)
                        heights.forEachIndexed { i, y -> lineTo(i * w / heights.lastIndex, y * h) }
                        lineTo(w, h)
                        close()
                    }
                    drawPath(path, Color(color))
                }
                ridge(0xFF71659B, .95f, .89f, .84f, .86f, .72f, .78f, .60f, .69f, .46f)
                ridge(0xFF484477, 1f, .96f, .93f, .86f, .87f, .69f, .80f, .67f, .56f)
                ridge(0xFF272B53, .96f, .92f, .94f, .89f, .95f, .90f, .81f, .86f, .73f)
                drawRect(Brush.horizontalGradient(listOf(Color(0xEF25284F), Color(0x9025284F), Color.Transparent), endX = .8f * w))
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(label, color = Peach, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(title, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                Text(detail, fontSize = 14.sp, lineHeight = 20.sp, color = Color(0xFFE7E6FF))
            }
        }
    }
}
