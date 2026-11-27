package es.vidacontigo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

/* ---------- formas base ---------- */

private fun heartPath(ox: Float, oy: Float, s: Float): Path = Path().apply {
    moveTo(ox + 0.50f * s, oy + 0.92f * s)
    cubicTo(ox + 0.05f * s, oy + 0.60f * s, ox - 0.02f * s, oy + 0.25f * s, ox + 0.22f * s, oy + 0.12f * s)
    cubicTo(ox + 0.38f * s, oy + 0.04f * s, ox + 0.48f * s, oy + 0.16f * s, ox + 0.50f * s, oy + 0.24f * s)
    cubicTo(ox + 0.52f * s, oy + 0.16f * s, ox + 0.62f * s, oy + 0.04f * s, ox + 0.78f * s, oy + 0.12f * s)
    cubicTo(ox + 1.02f * s, oy + 0.25f * s, ox + 0.95f * s, oy + 0.60f * s, ox + 0.50f * s, oy + 0.92f * s)
    close()
}

/** Hoja desde la base (bx,by) hasta la punta (tx,ty) con anchura w. */
private fun leafPath(bx: Float, by: Float, tx: Float, ty: Float, w: Float): Path {
    val dx = tx - bx
    val dy = ty - by
    val len = sqrt(dx * dx + dy * dy)
    val nx = -dy / len * w
    val ny = dx / len * w
    return Path().apply {
        moveTo(bx, by)
        cubicTo(bx + dx * 0.2f + nx, by + dy * 0.2f + ny, tx - dx * 0.25f + nx * 0.9f, ty - dy * 0.25f + ny * 0.9f, tx, ty)
        cubicTo(tx - dx * 0.25f - nx * 0.9f, ty - dy * 0.25f - ny * 0.9f, bx + dx * 0.2f - nx, by + dy * 0.2f - ny, bx, by)
        close()
    }
}

private fun DrawScope.clockFace(c: Offset, r: Float, ring: Color) {
    drawCircle(Color.White, r, c)
    drawCircle(ring, r * 0.86f, c, style = Stroke(r * 0.26f))
    drawLine(ring, c, Offset(c.x, c.y - r * 0.5f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
    drawLine(ring, c, Offset(c.x + r * 0.36f, c.y + r * 0.2f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
}

private fun diag(a: Color, b: Color, s: Float): Brush = Brush.linearGradient(listOf(a, b), Offset(0f, 0f), Offset(s, s))
private fun vert(a: Color, b: Color, y0: Float, y1: Float): Brush = Brush.linearGradient(listOf(a, b), Offset(0f, y0), Offset(0f, y1))

/* ---------- ilustraciones grandes ---------- */

/** Logotipo: dos hojas que forman un corazón. */
@Composable fun LogoMark(sz: Dp = 52.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        val left = leafPath(s * 0.54f, s * 0.94f, s * 0.07f, s * 0.20f, s * 0.20f)
        val right = leafPath(s * 0.46f, s * 0.94f, s * 0.93f, s * 0.20f, s * 0.20f)
        drawPath(left, diag(Color(0xFF0F5E45), Color(0xFF1E8A5F), s))
        drawPath(right, diag(Color(0xFF52C58F), Color(0xFF1E8A5F), s))
        drawPath(heartPath(s * 0.33f, s * 0.14f, s * 0.34f), Color(0xFFE5484D))
        drawLine(Color.White.copy(alpha = 0.55f), Offset(s * 0.52f, s * 0.88f), Offset(s * 0.18f, s * 0.34f), strokeWidth = s * 0.02f, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.55f), Offset(s * 0.48f, s * 0.88f), Offset(s * 0.82f, s * 0.34f), strokeWidth = s * 0.02f, cap = StrokeCap.Round)
    }
}

@Composable fun SmileIcon(sz: Dp = 34.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        val ink = Color(0xFF5A3A00)
        drawCircle(diag(Color(0xFFFFE066), Color(0xFFFFB400), s), s / 2)
        drawCircle(ink, s * 0.07f, Offset(s * 0.35f, s * 0.40f))
        drawCircle(ink, s * 0.07f, Offset(s * 0.65f, s * 0.40f))
        drawArc(ink, 25f, 130f, false, Offset(s * 0.25f, s * 0.30f), Size(s * 0.5f, s * 0.45f), style = Stroke(s * 0.07f, cap = StrokeCap.Round))
    }
}

/** Píldora con reloj: medicación. */
@Composable fun PillArt(sz: Dp = 64.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        drawCircle(diag(Color(0xFFC9E0FF), Color(0xFF93BCF7), s), s / 2)
        val w = s * 0.62f
        val h = s * 0.26f
        val pivot = Offset(s * 0.48f, s * 0.44f)
        val tl = Offset(pivot.x - w / 2, pivot.y - h / 2)
        rotate(-40f, pivot) {
            drawRoundRect(Color.White, tl, Size(w, h), CornerRadius(h / 2))
            clipRect(tl.x, tl.y, tl.x + w / 2, tl.y + h) {
                drawRoundRect(Color(0xFF2E6BE6), tl, Size(w, h), CornerRadius(h / 2))
            }
        }
        clockFace(Offset(s * 0.70f, s * 0.72f), s * 0.20f, Color(0xFF1C7C8C))
    }
}

/** Calendario con reloj: agenda. */
@Composable fun CalendarArt(sz: Dp = 64.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        drawCircle(diag(Color(0xFFFFE6B3), Color(0xFFFFC46B), s), s / 2)
        val tl = Offset(s * 0.22f, s * 0.24f)
        val bs = Size(s * 0.52f, s * 0.50f)
        val cr = CornerRadius(s * 0.07f)
        drawRoundRect(Color.White, tl, bs, cr)
        clipRect(tl.x, tl.y, tl.x + bs.width, tl.y + bs.height * 0.28f) {
            drawRoundRect(Color(0xFFE5483B), tl, bs, cr)
        }
        for (x in listOf(0.34f, 0.62f)) {
            drawRoundRect(Color(0xFFB8281F), Offset(s * x - s * 0.015f, s * 0.17f), Size(s * 0.03f, s * 0.11f), CornerRadius(s * 0.015f))
        }
        for (r in 0..1) for (c in 0..2) {
            val col = if (r == 0 && c == 2) Color(0xFFE5483B) else Color(0xFFD9D5CC)
            drawRoundRect(col, Offset(s * (0.28f + c * 0.14f), s * (0.46f + r * 0.12f)), Size(s * 0.10f, s * 0.08f), CornerRadius(s * 0.015f))
        }
        clockFace(Offset(s * 0.72f, s * 0.72f), s * 0.20f, Color(0xFFE28A1D))
    }
}

/** Asistente: robot amable con auriculares. */
@Composable fun RobotArt(w: Dp = 120.dp, h: Dp = 104.dp) {
    Canvas(Modifier.size(w, h)) {
        val cw = size.width
        val ch = size.height
        val cyan = Color(0xFF52E5E8)
        drawRoundRect(vert(Color.White, Color(0xFFD5D0F2), ch * 0.7f, ch), Offset(cw * 0.28f, ch * 0.72f), Size(cw * 0.44f, ch * 0.34f), CornerRadius(cw * 0.14f))
        drawCircle(Color(0xFF5B4BB5), ch * 0.14f, Offset(cw * 0.10f, ch * 0.40f))
        drawCircle(Color(0xFF5B4BB5), ch * 0.14f, Offset(cw * 0.90f, ch * 0.40f))
        drawRoundRect(vert(Color.White, Color(0xFFE1DEF7), ch * 0.08f, ch * 0.7f), Offset(cw * 0.14f, ch * 0.08f), Size(cw * 0.72f, ch * 0.62f), CornerRadius(ch * 0.26f))
        drawRoundRect(Color(0xFF1B2144), Offset(cw * 0.22f, ch * 0.18f), Size(cw * 0.56f, ch * 0.40f), CornerRadius(ch * 0.18f))
        for (x in listOf(0.37f, 0.63f)) {
            drawArc(cyan, 200f, 140f, false, Offset(cw * x - cw * 0.055f, ch * 0.27f), Size(cw * 0.11f, ch * 0.12f), style = Stroke(ch * 0.04f, cap = StrokeCap.Round))
        }
        drawArc(cyan, 20f, 140f, false, Offset(cw * 0.44f, ch * 0.36f), Size(cw * 0.12f, ch * 0.09f), style = Stroke(ch * 0.04f, cap = StrokeCap.Round))
    }
}

/** Corazón con pulso: salud. */
@Composable fun HeartPulseArt(sz: Dp = 84.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        drawPath(heartPath(s * 0.04f, s * 0.02f, s * 0.92f), diag(Color(0xFFFF7A7A), Color(0xFFD62839), s))
        val p = Path().apply {
            moveTo(s * 0.16f, s * 0.50f); lineTo(s * 0.34f, s * 0.50f); lineTo(s * 0.42f, s * 0.34f)
            lineTo(s * 0.54f, s * 0.66f); lineTo(s * 0.62f, s * 0.48f); lineTo(s * 0.84f, s * 0.48f)
        }
        drawPath(p, Color.White, style = Stroke(s * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Chincheta de ubicación. */
@Composable fun PinArt(sz: Dp = 56.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        val cx = s * 0.5f
        val cy = s * 0.38f
        val r = s * 0.28f
        val br = diag(Color(0xFF2E9E5B), Color(0xFF0F6B3E), s)
        val tri = Path().apply {
            moveTo(cx - r * 0.9f, cy + r * 0.45f); lineTo(cx, s * 0.94f); lineTo(cx + r * 0.9f, cy + r * 0.45f); close()
        }
        drawPath(tri, br)
        drawCircle(br, r, Offset(cx, cy))
        drawCircle(Color(0xFFEAF6D8), r * 0.42f, Offset(cx, cy))
    }
}

/** Fondo de la tarjeta principal: colinas, sol y hojas. */
@Composable fun HeroArt(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.linearGradient(listOf(Color(0xFF0B5A44), Color(0xFF1C8A62), Color(0xFFB9D96B)), Offset(0f, 0f), Offset(w, h)))
        val sun = Offset(w * 0.80f, h * 0.30f)
        drawCircle(Brush.radialGradient(listOf(Color(0xCCFFF1A8), Color(0x00FFF1A8)), sun, h * 0.9f), h * 0.9f, sun)
        val hill1 = Path().apply {
            moveTo(0f, h * 0.86f); cubicTo(w * 0.25f, h * 0.62f, w * 0.55f, h * 0.98f, w, h * 0.64f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(hill1, Color(0x3320A06E))
        val hill2 = Path().apply {
            moveTo(0f, h * 0.95f); cubicTo(w * 0.30f, h * 0.78f, w * 0.65f, h * 1.02f, w, h * 0.80f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(hill2, Color(0x55104D38))
        drawPath(leafPath(w * 0.84f, h * 1.02f, w * 0.72f, h * 0.30f, w * 0.045f), Color(0xAA2E8B57))
        drawPath(leafPath(w * 0.88f, h * 1.02f, w * 0.97f, h * 0.22f, w * 0.040f), Color(0xAA3FA06A))
        drawPath(leafPath(w * 0.80f, h * 1.02f, w * 0.60f, h * 0.55f, w * 0.040f), Color(0x882E8B57))
        drawPath(heartPath(w * 0.70f, h * 0.20f, h * 0.55f), Color.White.copy(alpha = 0.9f), style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/* ---------- iconos pequeños (un solo color) ---------- */

@Composable fun IcHome(color: Color, cut: Color, sz: Dp = 28.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        val body = Path().apply {
            moveTo(s * 0.5f, s * 0.10f); lineTo(s * 0.94f, s * 0.50f); lineTo(s * 0.82f, s * 0.50f); lineTo(s * 0.82f, s * 0.90f)
            lineTo(s * 0.18f, s * 0.90f); lineTo(s * 0.18f, s * 0.50f); lineTo(s * 0.06f, s * 0.50f); close()
        }
        drawPath(body, color)
        drawRoundRect(cut, Offset(s * 0.42f, s * 0.60f), Size(s * 0.16f, s * 0.30f), CornerRadius(s * 0.04f))
    }
}

@Composable fun IcRobot(color: Color, cut: Color, sz: Dp = 28.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        drawLine(color, Offset(s * 0.5f, s * 0.08f), Offset(s * 0.5f, s * 0.22f), strokeWidth = s * 0.07f, cap = StrokeCap.Round)
        drawRoundRect(color, Offset(s * 0.12f, s * 0.22f), Size(s * 0.76f, s * 0.62f), CornerRadius(s * 0.2f))
        drawRoundRect(color, Offset(s * 0.02f, s * 0.42f), Size(s * 0.08f, s * 0.22f), CornerRadius(s * 0.04f))
        drawRoundRect(color, Offset(s * 0.90f, s * 0.42f), Size(s * 0.08f, s * 0.22f), CornerRadius(s * 0.04f))
        drawCircle(cut, s * 0.07f, Offset(s * 0.36f, s * 0.46f))
        drawCircle(cut, s * 0.07f, Offset(s * 0.64f, s * 0.46f))
        drawArc(cut, 20f, 140f, false, Offset(s * 0.38f, s * 0.50f), Size(s * 0.24f, s * 0.16f), style = Stroke(s * 0.05f, cap = StrokeCap.Round))
    }
}

@Composable fun IcHeart(color: Color, sz: Dp = 28.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        drawPath(heartPath(s * 0.02f, s * 0.04f, s * 0.96f), color)
    }
}

@Composable fun IcCalendar(color: Color, cut: Color, sz: Dp = 28.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        drawRoundRect(color, Offset(s * 0.10f, s * 0.18f), Size(s * 0.80f, s * 0.74f), CornerRadius(s * 0.14f))
        drawRoundRect(color, Offset(s * 0.28f, s * 0.06f), Size(s * 0.08f, s * 0.20f), CornerRadius(s * 0.04f))
        drawRoundRect(color, Offset(s * 0.64f, s * 0.06f), Size(s * 0.08f, s * 0.20f), CornerRadius(s * 0.04f))
        drawRect(cut, Offset(s * 0.10f, s * 0.38f), Size(s * 0.80f, s * 0.04f))
        for (r in 0..1) for (c in 0..2) {
            drawRoundRect(cut, Offset(s * (0.22f + c * 0.22f), s * (0.50f + r * 0.20f)), Size(s * 0.12f, s * 0.11f), CornerRadius(s * 0.02f))
        }
    }
}

@Composable fun IcHelp(color: Color, cut: Color, sz: Dp = 28.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        drawCircle(color, s * 0.46f, Offset(s * 0.5f, s * 0.5f))
        val r = s * 0.15f
        val cy = s * 0.40f
        drawArc(cut, 180f, 270f, false, Offset(s * 0.5f - r, cy - r), Size(r * 2, r * 2), style = Stroke(s * 0.075f, cap = StrokeCap.Round))
        drawLine(cut, Offset(s * 0.5f, cy + r), Offset(s * 0.5f, s * 0.63f), strokeWidth = s * 0.075f, cap = StrokeCap.Round)
        drawCircle(cut, s * 0.045f, Offset(s * 0.5f, s * 0.75f))
    }
}

@Composable fun IcMic(color: Color, sz: Dp = 24.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        drawRoundRect(color, Offset(s * 0.36f, s * 0.06f), Size(s * 0.28f, s * 0.50f), CornerRadius(s * 0.14f))
        drawArc(color, 0f, 180f, false, Offset(s * 0.22f, s * 0.26f), Size(s * 0.56f, s * 0.46f), style = Stroke(s * 0.08f, cap = StrokeCap.Round))
        drawLine(color, Offset(s * 0.5f, s * 0.72f), Offset(s * 0.5f, s * 0.90f), strokeWidth = s * 0.08f, cap = StrokeCap.Round)
        drawLine(color, Offset(s * 0.34f, s * 0.92f), Offset(s * 0.66f, s * 0.92f), strokeWidth = s * 0.08f, cap = StrokeCap.Round)
    }
}

@Composable fun IcCheck(color: Color, sz: Dp = 22.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        val p = Path().apply { moveTo(s * 0.18f, s * 0.54f); lineTo(s * 0.42f, s * 0.76f); lineTo(s * 0.84f, s * 0.26f) }
        drawPath(p, color, style = Stroke(s * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable fun IcChevron(color: Color, sz: Dp = 20.dp, left: Boolean = false) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        val a = if (left) 0.65f else 0.35f
        val b = if (left) 0.32f else 0.68f
        val p = Path().apply { moveTo(s * a, s * 0.2f); lineTo(s * b, s * 0.5f); lineTo(s * a, s * 0.8f) }
        drawPath(p, color, style = Stroke(s * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable fun IcWarning(sz: Dp, fill: Color, mark: Color) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        val tri = Path().apply { moveTo(s * 0.5f, s * 0.10f); lineTo(s * 0.92f, s * 0.84f); lineTo(s * 0.08f, s * 0.84f); close() }
        drawPath(tri, fill)
        drawPath(tri, fill, style = Stroke(s * 0.08f, join = StrokeJoin.Round))
        drawLine(mark, Offset(s * 0.5f, s * 0.36f), Offset(s * 0.5f, s * 0.57f), strokeWidth = s * 0.10f, cap = StrokeCap.Round)
        drawCircle(mark, s * 0.055f, Offset(s * 0.5f, s * 0.71f))
    }
}

@Composable fun IcPhone(color: Color, sz: Dp = 24.dp) {
    Canvas(Modifier.size(sz)) {
        val s = size.minDimension
        drawRoundRect(color, Offset(s * 0.28f, s * 0.06f), Size(s * 0.44f, s * 0.88f), CornerRadius(s * 0.10f), style = Stroke(s * 0.08f))
        drawLine(color, Offset(s * 0.43f, s * 0.80f), Offset(s * 0.57f, s * 0.80f), strokeWidth = s * 0.07f, cap = StrokeCap.Round)
    }
}
