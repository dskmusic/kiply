package com.dskmusic.kiply.mascot

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** Estados de Kip, la mascota de Kiply (un zorrito). */
enum class MascotPose { WAVE, THINK, CELEBRATE, OOPS, SLEEP, LOADING, TOOLS }

private val ORANGE = Color(0xFFFF8A3D)
private val ORANGE_D = Color(0xFFC9531A)
private val CREAM = Color(0xFFFFF1D6)
private val INK = Color(0xFF2B2140)
private val PINK = Color(0xFFFF9EB5)
private val WHITE = Color.White
private val CONFETTI = listOf(Color(0xFFFFD60A), Color(0xFFFF4FA3), Color(0xFF3DA5FF), Color(0xFF4CD964), Color(0xFF9B5CFF))

/**
 * Kip, dibujado por código (sin imágenes). Parpadea solo y se mueve ligeramente; con [animated] = false queda quieto
 * (útil en listas o con la animación del sistema desactivada).
 */
@Composable
fun MascotView(pose: MascotPose, modifier: Modifier = Modifier.size(160.dp), animated: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "kip")
    val periodMs = if (pose == MascotPose.SLEEP) 4200 else 2000
    val tState = transition.animateFloat(0f, 1f, infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart), label = "kipT")
    var blink by remember { mutableStateOf(false) }
    if (animated) LaunchedEffect(pose) {
        while (true) {
            delay(2200L + Random.nextLong(2400L))
            blink = true
            delay(130L)
            blink = false
        }
    }
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = android.graphics.Paint.Align.CENTER } }
    Canvas(modifier.semantics { contentDescription = "Kip" }) {
        drawKip(pose, if (animated) tState.value else 0f, blink, paint)
    }
}

/** Kip con un globo de texto: para mensajes amables, estados vacíos y errores sin jerga. */
@Composable
fun KipSays(text: String, pose: MascotPose = MascotPose.WAVE, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 84.dp) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MascotView(pose, Modifier.size(size))
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Text(text, Modifier.padding(horizontal = 14.dp, vertical = 10.dp).widthIn(max = 280.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// --- Trazos en el espacio de 200 x 200 (la transformación de abajo lo escala al tamaño real) ---

private fun DrawScope.oval(c: Color, cx: Float, cy: Float, rx: Float, ry: Float, a: Float = 1f) =
    drawOval(c, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), alpha = a)

private fun DrawScope.dot(c: Color, cx: Float, cy: Float, r: Float, a: Float = 1f) = drawCircle(c, r, Offset(cx, cy), alpha = a)

private fun DrawScope.poly(c: Color, vararg p: Float) {
    val path = Path()
    path.moveTo(p[0], p[1])
    var i = 2
    while (i < p.size) { path.lineTo(p[i], p[i + 1]); i += 2 }
    path.close()
    drawPath(path, c)
}

private fun DrawScope.bez(c: Color, w: Float, x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
    val p = Path()
    p.moveTo(x0, y0)
    p.cubicTo(x1, y1, x2, y2, x3, y3)
    drawPath(p, c, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.limb(c: Color, w: Float, x0: Float, y0: Float, x1: Float, y1: Float) =
    drawLine(c, Offset(x0, y0), Offset(x1, y1), w, StrokeCap.Round)

private fun DrawScope.label(paint: android.graphics.Paint, s: String, x: Float, y: Float, size: Float, c: Color) {
    paint.textSize = size
    paint.color = c.toArgb()
    drawIntoCanvas { it.nativeCanvas.drawText(s, x, y, paint) }
}

private fun DrawScope.drawKip(pose: MascotPose, t: Float, blink: Boolean, paint: android.graphics.Paint) {
    val u = size.minDimension / 200f
    val ox = (size.width - 200f * u) / 2f
    val oy = (size.height - 200f * u) / 2f
    val ph = (t * 2.0 * PI).toFloat()
    val s = sin(ph)
    val bob = when (pose) {
        MascotPose.CELEBRATE -> -abs(sin(ph * 2f)) * 16f
        MascotPose.LOADING -> -abs(sin(ph * 2f)) * 6f
        MascotPose.SLEEP -> s * 2f + 8f
        else -> s * 2.5f
    }
    val tilt = when (pose) {
        MascotPose.THINK -> -9f + s * 2f
        MascotPose.OOPS -> 7f
        MascotPose.CELEBRATE -> sin(ph * 2f) * 6f
        MascotPose.SLEEP -> 12f
        else -> s * 1.5f
    }
    val happyEyes = pose == MascotPose.CELEBRATE
    val closedEyes = pose == MascotPose.SLEEP || blink

    withTransform({ translate(ox, oy); scale(u, u, Offset.Zero) }) {
        // Confeti de fondo al celebrar
        if (pose == MascotPose.CELEBRATE) {
            for (i in 0 until 16) {
                val px = ((i * 37) % 100) / 100f * 200f
                val py = ((t + i * 0.137f) % 1f) * 210f - 5f
                rotate((t * 360f * 2f + i * 40f), Offset(px, py)) {
                    drawRect(CONFETTI[i % CONFETTI.size], Offset(px - 4f, py - 2.5f), Size(8f, 5f))
                }
            }
        }

        // Cola (detrás del cuerpo)
        val wag = when (pose) { MascotPose.LOADING -> sin(ph * 2f) * 14f; MascotPose.WAVE, MascotPose.CELEBRATE -> sin(ph * 2f) * 8f; else -> s * 3f }
        rotate(wag, Offset(128f, 156f)) {
            val tail = Path()
            tail.moveTo(124f, 168f)
            tail.cubicTo(172f, 178f, 196f, 136f, 178f, 92f)
            tail.cubicTo(170f, 124f, 152f, 140f, 124f, 144f)
            tail.close()
            drawPath(tail, ORANGE)
            val tip = Path()
            tip.moveTo(178f, 92f)
            tip.cubicTo(187f, 112f, 184f, 130f, 173f, 140f)
            tip.cubicTo(175f, 124f, 175f, 108f, 178f, 92f)
            tip.close()
            drawPath(tip, WHITE)
        }

        withTransform({ translate(0f, bob) }) {
            // Cuerpo, barriga y patas
            oval(ORANGE, 100f, 152f, 40f, 38f)
            oval(CREAM, 100f, 160f, 24f, 27f)
            oval(ORANGE_D, 78f, 188f, 16f, 8f)
            oval(ORANGE_D, 122f, 188f, 16f, 8f)

            // Brazo izquierdo (el de la derecha del dibujo se hace según la pose, después de la cabeza)
            when (pose) {
                MascotPose.CELEBRATE -> { limb(ORANGE, 18f, 68f, 142f, 44f, 96f + bob * 0.2f); dot(CREAM, 44f, 94f + bob * 0.2f, 11f) }
                MascotPose.THINK -> { limb(ORANGE, 18f, 68f, 142f, 88f, 148f); dot(CREAM, 90f, 150f, 11f) }
                else -> { limb(ORANGE, 18f, 68f, 142f, 56f, 172f); dot(CREAM, 55f, 174f, 11f) }
            }

            // Cabeza inclinada sobre el cuello
            rotate(tilt, Offset(100f, 132f)) {
                // Orejas
                poly(ORANGE, 38f, 40f, 78f, 66f, 44f, 92f)
                poly(ORANGE, 162f, 40f, 122f, 66f, 156f, 92f)
                poly(PINK, 48f, 55f, 68f, 69f, 50f, 83f)
                poly(PINK, 152f, 55f, 132f, 69f, 150f, 83f)
                // Cabeza
                val head = Path()
                head.moveTo(36f, 102f)
                head.cubicTo(36f, 66f, 66f, 52f, 100f, 52f)
                head.cubicTo(134f, 52f, 164f, 66f, 164f, 102f)
                head.cubicTo(164f, 136f, 134f, 152f, 100f, 152f)
                head.cubicTo(66f, 152f, 36f, 136f, 36f, 102f)
                head.close()
                drawPath(head, ORANGE)
                // Hocico y mejillas
                val muzzle = Path()
                muzzle.moveTo(100f, 152f)
                muzzle.cubicTo(70f, 152f, 42f, 136f, 40f, 112f)
                muzzle.cubicTo(58f, 108f, 82f, 114f, 100f, 134f)
                muzzle.cubicTo(118f, 114f, 142f, 108f, 160f, 112f)
                muzzle.cubicTo(158f, 136f, 130f, 152f, 100f, 152f)
                muzzle.close()
                drawPath(muzzle, CREAM)
                // Rubor
                oval(PINK, 58f, 123f, 9f, 6f, 0.7f)
                oval(PINK, 142f, 123f, 9f, 6f, 0.7f)
                // Ojos
                if (happyEyes) {
                    bez(INK, 5f, 62f, 104f, 68f, 90f, 78f, 90f, 84f, 104f)
                    bez(INK, 5f, 116f, 104f, 122f, 90f, 132f, 90f, 138f, 104f)
                } else if (closedEyes) {
                    bez(INK, 4.5f, 62f, 98f, 68f, 108f, 78f, 108f, 84f, 98f)
                    bez(INK, 4.5f, 116f, 98f, 122f, 108f, 132f, 108f, 138f, 98f)
                } else {
                    val look = if (pose == MascotPose.THINK) -3f else 0f
                    val big = if (pose == MascotPose.OOPS) 1.15f else 1f
                    oval(INK, 72f, 100f, 9f * big, 11f * big)
                    oval(INK, 128f, 100f, 9f * big, 11f * big)
                    dot(WHITE, 75f, 96f + look, 3.2f)
                    dot(WHITE, 131f, 96f + look, 3.2f)
                }
                // Nariz y boca
                poly(INK, 93f, 118f, 107f, 118f, 100f, 127f)
                when (pose) {
                    MascotPose.CELEBRATE -> {
                        val mouth = Path()
                        mouth.moveTo(84f, 131f)
                        mouth.cubicTo(88f, 154f, 112f, 154f, 116f, 131f)
                        mouth.close()
                        drawPath(mouth, INK)
                        oval(PINK, 100f, 144f, 8f, 5f)
                    }
                    MascotPose.OOPS -> bez(INK, 3.5f, 86f, 139f, 92f, 131f, 96f, 145f, 100f, 136f).also { bez(INK, 3.5f, 100f, 136f, 104f, 128f, 108f, 144f, 114f, 136f) }
                    MascotPose.SLEEP -> bez(INK, 3.5f, 90f, 134f, 96f, 138f, 104f, 138f, 110f, 134f)
                    else -> { bez(INK, 3.5f, 100f, 127f, 100f, 136f, 92f, 140f, 86f, 134f); bez(INK, 3.5f, 100f, 127f, 100f, 136f, 108f, 140f, 114f, 134f) }
                }
            }

            // Brazo derecho según la pose
            when (pose) {
                MascotPose.WAVE -> {
                    val w = sin(ph * 2f) * 9f
                    limb(ORANGE, 18f, 132f, 142f, 156f + w, 104f)
                    dot(CREAM, 157f + w, 100f, 12f)
                }
                MascotPose.CELEBRATE -> { limb(ORANGE, 18f, 132f, 142f, 156f, 96f + bob * 0.2f); dot(CREAM, 156f, 94f + bob * 0.2f, 11f) }
                MascotPose.TOOLS -> {
                    limb(ORANGE, 18f, 132f, 142f, 150f, 158f)
                    dot(CREAM, 151f, 160f, 11f)
                    // Llave inglesa
                    limb(Color(0xFFB9B4C9), 8f, 152f, 158f, 172f, 120f)
                    dot(Color(0xFFB9B4C9), 174f, 116f, 12f)
                    dot(ORANGE, 178f, 110f, 5f)
                }
                else -> { limb(ORANGE, 18f, 132f, 142f, 144f, 172f); dot(CREAM, 145f, 174f, 11f) }
            }
        }

        // Extras de cada pose
        when (pose) {
            MascotPose.THINK -> {
                dot(WHITE, 150f, 54f, 4f, 0.9f)
                dot(WHITE, 160f, 40f, 6f, 0.9f)
                oval(WHITE, 176f, 20f, 20f, 15f, 0.95f)
                label(paint, "?", 176f, 31f, 28f, INK)
            }
            MascotPose.OOPS -> {
                val drop = Path()
                drop.moveTo(158f, 62f)
                drop.cubicTo(150f, 76f, 150f, 86f, 158f, 86f)
                drop.cubicTo(166f, 86f, 166f, 76f, 158f, 62f)
                drop.close()
                drawPath(drop, Color(0xFF58B7FF))
                label(paint, "!", 40f, 54f, 30f, Color(0xFFFFD60A))
            }
            MascotPose.SLEEP -> {
                for (i in 0 until 3) {
                    val k = (t + i / 3f) % 1f
                    val zx = 140f + k * 30f
                    val zy = 70f - k * 46f
                    label(paint, "Z", zx, zy, 14f + i * 5f, Color(0xFFBFA8FF).copy(alpha = 1f - k * 0.8f))
                }
            }
            MascotPose.LOADING -> {
                for (i in 0 until 3) {
                    val yy = 26f - abs(sin(ph - i * 0.7f)) * 14f
                    dot(CONFETTI[(i * 2) % CONFETTI.size], 76f + i * 24f, yy, 7f)
                }
            }
            MascotPose.WAVE -> label(paint, "✨", 30f, 50f + s * 3f, 22f, Color(0xFFFFD60A))
            else -> {}
        }
    }
}
