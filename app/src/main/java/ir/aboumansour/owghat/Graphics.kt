package ir.aboumansour.owghat

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private fun DrawScope.rays(c: Offset, r0: Float, r1: Float, n: Int, color: Color, w: Float, from: Double = 0.0, to: Double = 2 * PI) {
    val full = to - from >= 2 * PI - 0.01
    val steps = if (full) n else n - 1
    for (i in 0 until n) {
        val a = from + (to - from) * i / steps
        drawLine(color, Offset(c.x + (r0 * cos(a)).toFloat(), c.y + (r0 * sin(a)).toFloat()),
            Offset(c.x + (r1 * cos(a)).toFloat(), c.y + (r1 * sin(a)).toFloat()), w, StrokeCap.Round)
    }
}

fun crescentPath(c: Offset, r: Float): Path {
    val a = Path().apply { addOval(Rect(c, r)) }
    val b = Path().apply { addOval(Rect(Offset(c.x + r * 0.55f, c.y - r * 0.3f), r * 0.85f)) }
    return Path().apply { op(a, b, PathOperation.Difference) }
}

private fun DrawScope.star4(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r); quadraticTo(c.x, c.y, c.x + r, c.y); quadraticTo(c.x, c.y, c.x, c.y + r)
        quadraticTo(c.x, c.y, c.x - r, c.y); quadraticTo(c.x, c.y, c.x, c.y - r); close()
    }
    drawPath(p, color)
}

private fun DrawScope.halfSun(cx: Float, hy: Float, r: Float, color: Color) {
    drawArc(color, 180f, 180f, true, Offset(cx - r, hy - r), Size(2 * r, 2 * r))
}

private fun DrawScope.arrow(x: Float, y0: Float, y1: Float, color: Color, w: Float) {
    drawLine(color, Offset(x, y0), Offset(x, y1), w, StrokeCap.Round)
    val d = if (y1 < y0) 1f else -1f
    val h = w * 2f
    drawLine(color, Offset(x, y1), Offset(x - h, y1 + d * h), w, StrokeCap.Round)
    drawLine(color, Offset(x, y1), Offset(x + h, y1 + d * h), w, StrokeCap.Round)
}

/** آیکن هر وقت شرعی، کاملاً با Canvas رسم می‌شود */
@Composable
fun PrayerIcon(idx: Int, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = min(size.width, size.height)
        val ox = (size.width - s) / 2; val oy = (size.height - s) / 2
        val w = s * 0.075f
        fun o(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
        val hy = oy + s * 0.7f
        fun horizon() = drawLine(color, o(0.12f, 0.7f), o(0.88f, 0.7f), w, StrokeCap.Round)
        when (idx) {
            0 -> { // امساک: هلال و ستاره
                drawPath(crescentPath(o(0.42f, 0.55f), s * 0.28f), color)
                star4(o(0.74f, 0.26f), s * 0.12f, color)
            }
            1 -> { // اذان صبح: سپیده
                horizon(); halfSun(ox + s * 0.5f, hy - w, s * 0.17f, color.copy(alpha = 0.55f))
                rays(o(0.5f, 0.7f), s * 0.27f, s * 0.38f, 5, color, w * 0.8f, PI * 1.1, PI * 1.9)
            }
            2 -> { // طلوع
                horizon(); halfSun(ox + s * 0.5f, hy - w, s * 0.2f, color)
                arrow(ox + s * 0.5f, oy + s * 0.36f, oy + s * 0.1f, color, w * 0.8f)
            }
            3 -> { // ظهر: خورشید کامل
                drawCircle(color, s * 0.17f, o(0.5f, 0.5f))
                rays(o(0.5f, 0.5f), s * 0.26f, s * 0.4f, 8, color, w)
            }
            4 -> { // عصر: خورشید مایل
                drawCircle(color, s * 0.14f, o(0.62f, 0.4f))
                rays(o(0.62f, 0.4f), s * 0.21f, s * 0.31f, 8, color, w * 0.8f)
                drawLine(color, o(0.1f, 0.82f), o(0.9f, 0.82f), w, StrokeCap.Round)
                drawLine(color.copy(alpha = 0.45f), o(0.2f, 0.82f), o(0.42f, 0.66f), w, StrokeCap.Round)
            }
            5 -> { // غروب
                horizon(); halfSun(ox + s * 0.5f, hy - w, s * 0.2f, color)
                arrow(ox + s * 0.5f, oy + s * 0.1f, oy + s * 0.36f, color, w * 0.8f)
            }
            6 -> { // مغرب: هلال بر افق
                horizon()
                drawPath(crescentPath(o(0.45f, 0.42f), s * 0.2f), color)
                star4(o(0.76f, 0.24f), s * 0.08f, color.copy(alpha = 0.7f))
            }
            else -> { // نیمه‌شب: ماه کامل و ستاره‌ها
                drawCircle(color, s * 0.22f, o(0.46f, 0.55f))
                drawCircle(color.copy(alpha = 0.35f), s * 0.06f, o(0.4f, 0.5f))
                star4(o(0.78f, 0.2f), s * 0.1f, color)
                star4(o(0.2f, 0.2f), s * 0.06f, color.copy(alpha = 0.7f))
            }
        }
    }
}

enum class Phase { Night, Dawn, Day, Sunset }

fun phaseColors(p: Phase): List<Color> = when (p) {
    Phase.Night -> listOf(Color(0xFF080A26), Color(0xFF1C1A63), Navy)
    Phase.Dawn -> listOf(Color(0xFF2E2A8C), Color(0xFF8A6CC9), Color(0xFFFFB08A))
    Phase.Day -> listOf(Color(0xFF0077C8), Sky, Color(0xFF8FE3FF))
    Phase.Sunset -> listOf(Color(0xFF2E2A8C), Color(0xFFD9577A), Color(0xFFFFA94D))
}

/** ستاره‌های چشمک‌زن آسمان شب */
@Composable
fun NightStars(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "stars")
    val a by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    Canvas(modifier) {
        val pts = listOf(0.08f to 0.12f, 0.22f to 0.3f, 0.35f to 0.08f, 0.5f to 0.22f, 0.64f to 0.1f, 0.78f to 0.28f,
            0.9f to 0.14f, 0.15f to 0.5f, 0.42f to 0.42f, 0.7f to 0.45f, 0.86f to 0.55f, 0.28f to 0.62f, 0.58f to 0.6f)
        pts.forEachIndexed { i, (x, y) ->
            val al = if (i % 2 == 0) a else 1.25f - a
            drawCircle(Color.White.copy(alpha = (al * 0.8f).coerceIn(0.1f, 0.9f)), if (i % 3 == 0) 2.6f else 1.7f,
                Offset(x * size.width, y * size.height))
        }
    }
}

/** کوه‌های پس‌زمینه (هماهنگ با لوگو) */
@Composable
fun Mountains(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val back = Path().apply {
            moveTo(0f, h); lineTo(0f, h * 0.8f); lineTo(w * 0.2f, h * 0.68f); lineTo(w * 0.3f, h * 0.74f)
            lineTo(w * 0.52f, h * 0.55f); lineTo(w * 0.72f, h * 0.72f); lineTo(w * 0.84f, h * 0.66f)
            lineTo(w, h * 0.76f); lineTo(w, h); close()
        }
        drawPath(back, Taupe.copy(alpha = 0.55f))
        val front = Path().apply {
            moveTo(0f, h); lineTo(0f, h * 0.9f); lineTo(w * 0.28f, h * 0.78f); lineTo(w * 0.55f, h * 0.92f)
            lineTo(w * 0.78f, h * 0.82f); lineTo(w, h * 0.9f); lineTo(w, h); close()
        }
        drawPath(front, Color(0xFF5E534E).copy(alpha = 0.75f))
    }
}

/**
 * کمان حرکت خورشید/ماه. frac از ۰ (طلوع/غروب) تا ۱ (غروب/طلوع)؛ در راست‌به‌چپ از راست شروع می‌شود.
 */
@Composable
fun SunArc(frac: Float, isSun: Boolean, modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "glow")
    val g by t.animateFloat(0.85f, 1.15f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "g")
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val left = w * 0.06f; val right = w * 0.94f; val base = h * 0.92f; val ah = h * 0.78f
        val path = Path()
        val n = 48
        for (i in 0..n) {
            val f = i / n.toFloat()
            val x = right - f * (right - left); val y = base - sin(PI * f).toFloat() * ah
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Color.White.copy(alpha = 0.4f), style = Stroke(2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))))
        // بخش طی‌شده
        val done = Path()
        val fc = frac.coerceIn(0f, 1f)
        val m = (n * fc).toInt().coerceAtLeast(1)
        for (i in 0..m) {
            val f = fc * i / m
            val x = right - f * (right - left); val y = base - sin(PI * f).toFloat() * ah
            if (i == 0) done.moveTo(x, y) else done.lineTo(x, y)
        }
        drawPath(done, Color.White.copy(alpha = 0.85f), style = Stroke(3.5f, cap = StrokeCap.Round))
        drawLine(Color.White.copy(alpha = 0.3f), Offset(0f, base), Offset(w, base), 1.5f)
        val cx = right - fc * (right - left); val cy = base - sin(PI * fc).toFloat() * ah
        val c = Offset(cx, cy)
        val r = h * 0.11f
        if (isSun) {
            drawCircle(Brush.radialGradient(listOf(StarYellow.copy(alpha = 0.55f), Color.Transparent), c, r * 3f * g), r * 3f * g, c)
            drawCircle(StarYellow, r, c)
            drawCircle(Color.White.copy(alpha = 0.5f), r * 0.45f, Offset(cx - r * 0.25f, cy - r * 0.25f))
        } else {
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.3f), Color.Transparent), c, r * 2.6f * g), r * 2.6f * g, c)
            drawPath(crescentPath(c, r * 1.05f), Color(0xFFFFF4C2))
        }
    }
}
