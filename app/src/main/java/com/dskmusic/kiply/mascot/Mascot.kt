package com.dskmusic.kiply.mascot

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipPath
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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Estados de Kip, la gatita de Kiply. */
enum class MascotPose { WAVE, THINK, CELEBRATE, OOPS, SLEEP, LOADING, TOOLS }

private val FUR_TOP = Color(0xFFFFD49A)
private val FUR_BOT = Color(0xFFFF9F52)
private val BODY_TOP = Color(0xFFFFB86B)
private val BODY_BOT = Color(0xFFF07F2E)
private val LINE = Color(0xFFB85414)
private val CREAM = Color(0xFFFFF3DF)
private val PINK_IN = Color(0xFFFF9EBF)
private val STRIPE = Color(0xFFE5762E)
private val INK = Color(0xFF2B2140)
private val EYE_INK = Color(0xFF0E1230)
private val LASH = Color(0xFF5A2A10)
private val NOSE = Color(0xFFFF6F9F)
private val WHITE = Color.White
private val CONFETTI = listOf(Color(0xFFFFD60A), Color(0xFFFF4FA3), Color(0xFF3DA5FF), Color(0xFF4CD964), Color(0xFF9B5CFF))

private enum class Eye { OPEN, HAPPY, SLEEP }

/**
 * Kip, dibujada por código (sin imágenes). Parpadea sola y respira; con [animated] = false queda quieta.
 * Con [interactive] reacciona al toque: saludando guiña un ojo y salta; durmiendo se despierta, mira a los lados,
 * bosteza y vuelve a dormirse.
 */
@Composable
fun MascotView(pose: MascotPose, modifier: Modifier = Modifier.size(160.dp), animated: Boolean = true, interactive: Boolean = false) {
    val transition = rememberInfiniteTransition(label = "kip")
    val periodMs = if (pose == MascotPose.SLEEP) 4200 else 2400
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
    // Reacción al toque: progreso 0..1 (-1 = ninguna).
    var react by remember { mutableFloatStateOf(-1f) }
    var taps by remember { mutableIntStateOf(0) }
    var kind by remember { mutableIntStateOf(0) }
    var seed by remember { mutableIntStateOf(0) }
    LaunchedEffect(taps) {
        if (taps > 0) {
            animate(0f, 1f, animationSpec = tween(reactMs(pose, kind), easing = LinearEasing)) { v, _ -> react = v }
            react = -1f
        }
    }
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = android.graphics.Paint.Align.CENTER } }
    var m = modifier.semantics { contentDescription = "Kip" }
    if (interactive) m = m.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (react < 0f) { kind = nextKind(pose, kind); seed = Random.nextInt(1000); taps++ } }
    Canvas(m) {
        drawKip(pose, if (animated) tState.value else 0f, blink, react, kind, seed, paint)
    }
}

private const val WAVE_KINDS = 8
private const val SLEEP_KINDS = 7
private val DREAMS = listOf("🐟", "💖", "⭐", "🎀", "🧶", "🍰")

/** Elige al azar una reacción distinta de la anterior. */
private fun nextKind(pose: MascotPose, last: Int): Int {
    val n = if (pose == MascotPose.SLEEP) SLEEP_KINDS else WAVE_KINDS
    val k = Random.nextInt(n)
    return if (k == last) (k + 1 + Random.nextInt(n - 1)) % n else k
}

private fun reactMs(pose: MascotPose, kind: Int): Int =
    if (pose == MascotPose.SLEEP) intArrayOf(4200, 3600, 3800, 3400, 3200, 3000, 3200)[kind % SLEEP_KINDS]
    else intArrayOf(1000, 1300, 1400, 1800, 1500, 1500, 1800, 1300)[kind % WAVE_KINDS]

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

private fun path(build: Path.() -> Unit) = Path().apply(build)

private fun DrawScope.oval(c: Color, cx: Float, cy: Float, rx: Float, ry: Float, a: Float = 1f) =
    drawOval(c, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), alpha = a)

private fun DrawScope.ovalLine(fill: Color, line: Color, w: Float, cx: Float, cy: Float, rx: Float, ry: Float) {
    oval(fill, cx, cy, rx, ry)
    drawOval(line, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), style = Stroke(w))
}

private fun DrawScope.dot(c: Color, cx: Float, cy: Float, r: Float, a: Float = 1f) = drawCircle(c, r, Offset(cx, cy), alpha = a)

private fun DrawScope.fillStroke(p: Path, brush: Brush, w: Float = 2.4f) {
    drawPath(p, brush)
    drawPath(p, LINE, style = Stroke(w, join = StrokeJoin.Round))
}

private fun DrawScope.line(c: Color, w: Float, x0: Float, y0: Float, x1: Float, y1: Float, a: Float = 1f) =
    drawLine(c, Offset(x0, y0), Offset(x1, y1), w, StrokeCap.Round, alpha = a)

private fun DrawScope.bez(c: Color, w: Float, x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
    val p = Path()
    p.moveTo(x0, y0)
    p.cubicTo(x1, y1, x2, y2, x3, y3)
    drawPath(p, c, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.quad(c: Color, w: Float, x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float) {
    val p = Path()
    p.moveTo(x0, y0)
    p.quadraticTo(cx, cy, x1, y1)
    drawPath(p, c, style = Stroke(w, cap = StrokeCap.Round))
}

private fun DrawScope.star4(c: Color, cx: Float, cy: Float, r: Float) {
    val p = Path()
    p.moveTo(cx, cy - r); p.quadraticTo(cx, cy, cx + r, cy); p.quadraticTo(cx, cy, cx, cy + r); p.quadraticTo(cx, cy, cx - r, cy); p.quadraticTo(cx, cy, cx, cy - r)
    p.close()
    drawPath(p, c)
}

private fun DrawScope.heart(cx: Float, cy: Float, sz: Float, c: Color, a: Float) {
    val p = Path()
    p.moveTo(cx, cy + sz * 0.9f)
    p.cubicTo(cx - sz * 1.6f, cy - sz * 0.1f, cx - sz * 0.9f, cy - sz * 1.3f, cx, cy - sz * 0.45f)
    p.cubicTo(cx + sz * 0.9f, cy - sz * 1.3f, cx + sz * 1.6f, cy - sz * 0.1f, cx, cy + sz * 0.9f)
    p.close()
    drawPath(p, c, alpha = a.coerceIn(0f, 1f))
}

private fun DrawScope.label(paint: android.graphics.Paint, s: String, x: Float, y: Float, size: Float, c: Color) {
    paint.textSize = size
    paint.color = c.toArgb()
    drawIntoCanvas { it.nativeCanvas.drawText(s, x, y, paint) }
}

private val ARM_FILL = Color(0xFFF9A355)   // el color del pelaje del cuerpo a la altura del hombro
private var armBody: Path? = null            // silueta del cuerpo (se dibuja siempre desde un solo hilo)

/**
 * Brazo: sale del hombro (dentro del cuerpo) sin raya en la unión: el contorno solo se pinta FUERA del cuerpo y el relleno
 * tapa el borde del cuerpo, así brazo y cuerpo se funden. Termina en una patita crema.
 */
private fun DrawScope.arm(x0: Float, y0: Float, x1: Float, y1: Float) {
    val b = armBody
    if (b != null) clipPath(b, ClipOp.Difference) { line(LINE, 18f, x0, y0, x1, y1) } else line(LINE, 18f, x0, y0, x1, y1)
    line(ARM_FILL, 13.5f, x0, y0, x1, y1)
    ovalLine(CREAM, LINE, 2f, x1, y1, 10f, 9f)
}

private fun smooth(x: Float) = (x.coerceIn(0f, 1f)).let { it * it * (3f - 2f * it) }

private fun DrawScope.eye(cx: Float, kind: Eye, lookX: Float, lookY: Float, pupilR: Float) {
    when (kind) {
        Eye.OPEN -> {
            ovalLine(WHITE, Color(0xFF8A4A1E), 1.6f, cx, 106f, 16f, 19f)
            val ix = cx + lookX * 3f
            val iy = 108f + lookY * 3f
            drawOval(
                Brush.radialGradient(listOf(Color(0xFF7CF5E8), Color(0xFF19C9B8), Color(0xFF0B7E86)), Offset(ix, iy - 5f), 20f),
                Offset(ix - 12.5f, iy - 15.5f), Size(25f, 31f),
            )
            val px = ix + lookX * 2.5f
            val py = iy + lookY * 2f
            oval(EYE_INK, px, py, pupilR, 11f)
            dot(WHITE, px - 5f, py - 7f, 4.6f)
            dot(WHITE, px + 5f, py + 7f, 2.3f)
        }
        Eye.HAPPY -> quad(LASH, 4.6f, cx - 16f, 108f, cx, 88f, cx + 16f, 108f)
        Eye.SLEEP -> quad(LASH, 4.2f, cx - 15f, 103f, cx, 117f, cx + 15f, 103f)
    }
}

private fun DrawScope.drawKip(pose: MascotPose, t: Float, blink: Boolean, react: Float, kind: Int, seed: Int, paint: android.graphics.Paint) {
    val u = size.minDimension / 200f
    val ox = (size.width - 200f * u) / 2f
    val oy = (size.height - 200f * u) / 2f
    val ph = (t * 2.0 * PI).toFloat()
    val s = sin(ph)
    val reacting = react >= 0f

    // --- Valores por pose / reacción ---
    var bob = when (pose) {
        MascotPose.CELEBRATE -> -abs(sin(ph * 2f)) * 14f
        MascotPose.LOADING -> -abs(sin(ph * 2f)) * 5f
        MascotPose.SLEEP -> s * 1.6f + 8f
        else -> s * 1.6f
    }
    var tilt = when (pose) {
        MascotPose.THINK -> -8f + s * 1.5f
        MascotPose.OOPS -> 6f
        MascotPose.CELEBRATE -> sin(ph * 2f) * 5f
        MascotPose.SLEEP -> 13f
        else -> s * 1.2f
    }
    var leftEye = if (pose == MascotPose.SLEEP) Eye.SLEEP else if (pose == MascotPose.CELEBRATE) Eye.HAPPY else Eye.OPEN
    var rightEye = leftEye
    var lookX = if (pose == MascotPose.THINK) 0.6f else 0f
    var lookY = if (pose == MascotPose.THINK) -0.7f else 0f
    var yawn = 0f
    var squash = 1f
    var burst = 0f
    var startle = false
    var armMode = 0          // 1 = los dos brazos arriba (estirarse), 2 = patita a la boca (beso), 3 = patita al ojo (frotarse)
    var openMouth = false
    var wideEyes = false
    var spin = 0f
    var hearts = 0f          // 0..1: corazoncitos que suben
    var dream = 0f           // 0..1: globo de sueño
    var puff = 0f            // estornudo: estrellitas
    var surprise = false
    var smileSleep = false
    var snore = false
    var emoji = ""
    if (blink && leftEye == Eye.OPEN) { leftEye = Eye.SLEEP; rightEye = Eye.SLEEP }

    val pi = PI.toFloat()
    if (reacting && pose != MascotPose.SLEEP) {
        val r = react
        when (kind % WAVE_KINDS) {
            0 -> { // guiño + salto
                bob += -sin(pi * min(1f, r / 0.75f)) * 24f
                if (r > 0.12f && r < 0.85f) { rightEye = Eye.HAPPY; leftEye = Eye.OPEN }
                burst = sin(pi * r); openMouth = true
                squash = 1f - 0.06f * sin(pi * (r / 0.15f).coerceIn(0f, 1f))
            }
            1 -> { // voltereta con giro completo
                spin = 360f * smooth(r)
                bob += -sin(pi * r) * 26f
                if (r in 0.2f..0.8f) { leftEye = Eye.HAPPY; rightEye = Eye.HAPPY }
                openMouth = true
            }
            2 -> { // risita: botecitos, ojos cerrados y corazoncitos
                bob += -abs(sin(r * 3f * pi)) * 12f
                tilt += sin(r * 8f * pi) * 5f
                leftEye = Eye.HAPPY; rightEye = Eye.HAPPY; openMouth = true; hearts = r
            }
            3 -> { // mira a todos lados
                lookX = sin(r * 4f * pi)
                lookY = if (r > 0.65f) -0.7f else 0f
                tilt += sin(r * 4f * pi) * 4f
            }
            4 -> { // achís
                if (r < 0.45f) { val g = r / 0.45f; squash = 1f - 0.07f * g; tilt += -7f * g; leftEye = Eye.SLEEP; rightEye = Eye.SLEEP }
                else if (r < 0.62f) { val g = (r - 0.45f) / 0.17f; bob += -sin(pi * g) * 10f; tilt += 11f * sin(pi * g); leftEye = Eye.SLEEP; rightEye = Eye.SLEEP; openMouth = true; puff = g }
                else puff = max(0f, 1f - (r - 0.62f) * 2.5f)
            }
            5 -> { // negar con la cabeza
                tilt += sin(r * 6f * pi) * 10f * (1f - r)
                lookX = sin(r * 6f * pi) * 0.8f
            }
            6 -> { // beso volado
                armMode = 2
                if (r in 0.15f..0.7f) { leftEye = Eye.HAPPY; rightEye = Eye.HAPPY }
                tilt += -5f * sin(pi * r)
                hearts = if (r > 0.35f) (r - 0.35f) / 0.65f else 0f
            }
            else -> { // sorpresa
                val g = sin(pi * min(1f, r / 0.85f))
                bob += -g * 14f; wideEyes = true; surprise = true; squash = 1f + 0.04f * g
            }
        }
    }
    if (reacting && pose == MascotPose.SLEEP) {
        val r = react
        when (kind % SLEEP_KINDS) {
            0 -> { // despierta, mira a los lados, bosteza y se duerme otra vez
                val awake = smooth(r / 0.1f) * (1f - smooth((r - 0.72f) / 0.2f))
                tilt = 13f * (1f - awake)
                bob = 8f * (1f - awake) + s * 1.2f
                when {
                    r < 0.45f -> { leftEye = Eye.OPEN; rightEye = Eye.OPEN }
                    r < 0.7f -> { leftEye = Eye.HAPPY; rightEye = Eye.HAPPY }   // bostezo: ojos apretados
                    r < 0.8f -> { leftEye = Eye.OPEN; rightEye = Eye.OPEN }
                    else -> { leftEye = Eye.SLEEP; rightEye = Eye.SLEEP }
                }
                startle = r < 0.12f
                if (startle) bob += -sin(pi * (r / 0.12f)) * 12f
                if (r in 0.12f..0.45f) lookX = -sin(((r - 0.12f) / 0.33f) * 2f * pi)   // izquierda y derecha
                if (r in 0.45f..0.7f) { yawn = sin(pi * (r - 0.45f) / 0.25f); squash = 1f + 0.05f * yawn }
            }
            1 -> { // sueña (sigue dormida): globo con un dibujito
                smileSleep = true
                dream = smooth(r / 0.15f) * (1f - smooth((r - 0.85f) / 0.15f))
                emoji = DREAMS[seed % DREAMS.size]
            }
            2 -> { // sobresalto, se frota el ojo y se vuelve a dormir
                val awake = smooth(r / 0.08f) * (1f - smooth((r - 0.8f) / 0.18f))
                tilt = 13f * (1f - awake)
                bob = 8f * (1f - awake) + s * 1.2f
                if (r < 0.15f) { leftEye = Eye.OPEN; rightEye = Eye.OPEN; wideEyes = true; surprise = true; bob += -sin(pi * r / 0.15f) * 14f }
                else if (r < 0.5f) { armMode = 3; leftEye = Eye.HAPPY; rightEye = Eye.HAPPY }
                else if (r < 0.8f) { leftEye = Eye.OPEN; rightEye = Eye.OPEN; lookX = sin((r - 0.5f) / 0.3f * 2f * pi) }
            }
            3 -> { // se estira
                val awake = smooth(r / 0.12f) * (1f - smooth((r - 0.8f) / 0.18f))
                tilt = 13f * (1f - awake)
                bob = 8f * (1f - awake) + s * 1.2f
                if (r in 0.1f..0.7f) { armMode = 1; leftEye = Eye.HAPPY; rightEye = Eye.HAPPY; yawn = sin(pi * (r - 0.1f) / 0.6f); squash = 1f + 0.05f * yawn }
            }
            4 -> { // duerme a ratitos: abre los ojos dos veces
                tilt = 13f - 9f * sin(pi * r)
                if (r in 0.18f..0.3f || r in 0.5f..0.64f) { leftEye = Eye.OPEN; rightEye = Eye.OPEN; lookX = if (r < 0.4f) -0.5f else 0.5f }
            }
            5 -> { // ronronea: vibra y salen corazones
                smileSleep = true; bob += sin(r * 90f) * 1.1f; hearts = r
            }
            else -> { // ronca fuerte
                squash = 1f + 0.06f * sin(r * 6f * pi)
                snore = true
            }
        }
    }
    val earTw = if (t > 0.78f && t < 0.88f && !reacting) sin((t - 0.78f) / 0.1f * 2f * PI.toFloat()) * 6f else 0f

    withTransform({ translate(ox, oy); scale(u, u, Offset.Zero); rotate(spin, Offset(100f, 150f)) }) {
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

        // Sombra en el suelo
        oval(Color(0xFF1A0B3A), 100f, 191f, 52f, 6.5f, 0.22f)

        // Cola (detrás del cuerpo)
        val wag = when (pose) { MascotPose.LOADING -> sin(ph * 2f) * 14f; MascotPose.WAVE, MascotPose.CELEBRATE -> sin(ph * 2f) * 9f; else -> s * 4f }
        rotate(wag, Offset(132f, 172f)) {
            val tail = path {
                moveTo(132f, 176f); cubicTo(178f, 186f, 194f, 148f, 176f, 112f); cubicTo(172f, 104f, 164f, 106f, 167f, 114f)
                cubicTo(178f, 140f, 166f, 166f, 130f, 164f); close()
            }
            fillStroke(tail, Brush.verticalGradient(listOf(BODY_TOP, BODY_BOT), 110f, 180f))
            drawPath(path { moveTo(176f, 112f); cubicTo(172f, 104f, 164f, 106f, 167f, 114f); cubicTo(172f, 126f, 172f, 136f, 168f, 146f); cubicTo(178f, 138f, 182f, 124f, 176f, 112f); close() }, CREAM)
            bez(Color(0xFFD9701F), 3f, 158f, 168f, 166f, 164f, 170f, 158f, 172f, 150f)
        }

        withTransform({ translate(0f, bob); scale(1f, squash, Offset(100f, 194f)) }) {
            // Cuerpo, pecho, patas y collar
            val body = path {
                moveTo(58f, 176f); cubicTo(54f, 150f, 70f, 138f, 100f, 138f); cubicTo(130f, 138f, 146f, 150f, 142f, 176f)
                cubicTo(140f, 190f, 126f, 194f, 100f, 194f); cubicTo(74f, 194f, 60f, 190f, 58f, 176f); close()
            }
            fillStroke(body, Brush.verticalGradient(listOf(BODY_TOP, BODY_BOT), 138f, 194f))
            armBody = body
            drawPath(path { moveTo(82f, 160f); cubicTo(82f, 150f, 118f, 150f, 118f, 160f); cubicTo(120f, 178f, 112f, 190f, 100f, 190f); cubicTo(88f, 190f, 80f, 178f, 82f, 160f); close() }, CREAM)
            val armsUp = pose == MascotPose.CELEBRATE || armMode == 1
            val rightBusy = pose == MascotPose.WAVE || armsUp || pose == MascotPose.THINK || pose == MascotPose.TOOLS || pose == MascotPose.OOPS || armMode != 0
            val leftBusy = armsUp || pose == MascotPose.OOPS
            if (!leftBusy) { ovalLine(CREAM, LINE, 2.2f, 80f, 186f, 15f, 9f); line(Color(0xFFE8B58A), 1.6f, 76f, 184f, 76f, 189f); line(Color(0xFFE8B58A), 1.6f, 84f, 184f, 84f, 189f) }
            if (!rightBusy) { ovalLine(CREAM, LINE, 2.2f, 120f, 186f, 15f, 9f); line(Color(0xFFE8B58A), 1.6f, 116f, 184f, 116f, 189f); line(Color(0xFFE8B58A), 1.6f, 124f, 184f, 124f, 189f) }
            bez(Color(0xFFFF4FA3), 7f, 74f, 142f, 90f, 152f, 110f, 152f, 126f, 142f)
            dot(Color(0xFFFFD60A), 100f, 153f, 6.5f); drawCircle(Color(0xFFC99A00), 6.5f, Offset(100f, 153f), style = Stroke(1.8f))
            line(Color(0xFFC99A00), 1.4f, 96.5f, 153f, 103.5f, 153f)

            // Cabeza inclinada sobre el cuello
            rotate(tilt, Offset(100f, 152f)) {
                // Orejas (la izquierda se mueve a veces)
                rotate(earTw, Offset(60f, 56f)) {
                    fillStroke(path { moveTo(34f, 92f); cubicTo(26f, 64f, 28f, 36f, 34f, 22f); cubicTo(37f, 15f, 45f, 16f, 50f, 20f); lineTo(86f, 50f); cubicTo(70f, 54f, 46f, 68f, 34f, 92f); close() }, Brush.verticalGradient(listOf(FUR_TOP, FUR_BOT), 16f, 92f))
                    drawPath(path { moveTo(42f, 78f); cubicTo(38f, 60f, 38f, 46f, 41f, 36f); cubicTo(42f, 33f, 45f, 33f, 47f, 35f); lineTo(68f, 52f); cubicTo(58f, 56f, 48f, 64f, 42f, 78f); close() }, PINK_IN)
                }
                fillStroke(path { moveTo(166f, 92f); cubicTo(174f, 64f, 172f, 36f, 166f, 22f); cubicTo(163f, 15f, 155f, 16f, 150f, 20f); lineTo(114f, 50f); cubicTo(130f, 54f, 154f, 68f, 166f, 92f); close() }, Brush.verticalGradient(listOf(FUR_TOP, FUR_BOT), 16f, 92f))
                drawPath(path { moveTo(158f, 78f); cubicTo(162f, 60f, 162f, 46f, 159f, 36f); cubicTo(158f, 33f, 155f, 33f, 153f, 35f); lineTo(132f, 52f); cubicTo(142f, 56f, 152f, 64f, 158f, 78f); close() }, PINK_IN)

                // Cabeza
                val head = path {
                    moveTo(26f, 108f); cubicTo(26f, 70f, 58f, 48f, 100f, 48f); cubicTo(142f, 48f, 174f, 70f, 174f, 108f)
                    cubicTo(174f, 142f, 142f, 160f, 100f, 160f); cubicTo(58f, 160f, 26f, 142f, 26f, 108f); close()
                }
                drawPath(head, Brush.linearGradient(listOf(FUR_TOP, FUR_BOT), Offset(40f, 48f), Offset(120f, 160f)))
                drawPath(head, Brush.radialGradient(listOf(Color(0x8CFFFFFF), Color(0x00FFFFFF)), Offset(70f, 66f), 80f))
                drawPath(head, LINE, style = Stroke(2.6f, join = StrokeJoin.Round))
                // Rayitas
                bez(STRIPE, 4.2f, 100f, 52f, 100f, 58f, 100f, 64f, 100f, 69f)
                line(STRIPE, 4.2f, 85f, 54f, 88f, 67f); line(STRIPE, 4.2f, 115f, 54f, 112f, 67f)
                line(STRIPE, 3.6f, 30f, 100f, 44f, 100f); line(STRIPE, 3.6f, 31f, 112f, 43f, 112f)
                line(STRIPE, 3.6f, 170f, 100f, 156f, 100f); line(STRIPE, 3.6f, 169f, 112f, 157f, 112f)
                // Hocico y mejillas
                drawPath(path { moveTo(64f, 128f); cubicTo(64f, 114f, 82f, 112f, 100f, 122f); cubicTo(118f, 112f, 136f, 114f, 136f, 128f); cubicTo(136f, 146f, 118f, 156f, 100f, 156f); cubicTo(82f, 156f, 64f, 146f, 64f, 128f); close() }, CREAM)
                val cheek = Brush.radialGradient(listOf(Color(0xC0FF6FA8), Color(0x00FF6FA8)), Offset(48f, 128f), 15f)
                drawOval(cheek, Offset(34f, 119f), Size(28f, 18f))
                drawOval(Brush.radialGradient(listOf(Color(0xC0FF6FA8), Color(0x00FF6FA8)), Offset(152f, 128f), 15f), Offset(138f, 119f), Size(28f, 18f))

                // Ojos
                val wide = pose == MascotPose.OOPS || wideEyes
                eye(68f, leftEye, lookX, lookY, if (wide) 4.4f else 6.2f)
                eye(132f, rightEye, lookX, lookY, if (wide) 4.4f else 6.2f)
                if (leftEye == Eye.OPEN) { bez(LASH, 2.4f, 52f, 94f, 49f, 91f, 47f, 88f, 45f, 85f); bez(LASH, 2.4f, 54f, 89f, 52f, 85f, 51f, 82f, 50f, 79f) }
                if (rightEye == Eye.OPEN) { bez(LASH, 2.4f, 148f, 94f, 151f, 91f, 153f, 88f, 155f, 85f); bez(LASH, 2.4f, 146f, 89f, 148f, 85f, 149f, 82f, 150f, 79f) }

                // Nariz y boca
                drawPath(path { moveTo(94f, 125f); cubicTo(94f, 122f, 106f, 122f, 106f, 125f); cubicTo(106f, 129f, 101f, 131f, 100f, 132f); cubicTo(99f, 131f, 94f, 129f, 94f, 125f); close() }, NOSE)
                val mouthC = Color(0xFF7A3A1A)
                when {
                    yawn > 0.05f -> {
                        val h = 5f + 12f * yawn
                        oval(Color(0xFF3A1020), 100f, 138f + h * 0.4f, 8f + 3f * yawn, h)
                        oval(Color(0xFFFF7BA5), 100f, 138f + h * 0.8f, 5f, h * 0.45f)
                    }
                    surprise -> oval(Color(0xFF3A1020), 100f, 140f, 5f, 7f)
                    smileSleep -> { line(mouthC, 2.4f, 100f, 132f, 100f, 135f); bez(mouthC, 2.6f, 88f, 137f, 92f, 146f, 108f, 146f, 112f, 137f) }
                    pose == MascotPose.CELEBRATE || openMouth -> {
                        drawPath(path { moveTo(86f, 134f); cubicTo(90f, 154f, 110f, 154f, 114f, 134f); close() }, Color(0xFF3A1020))
                        oval(Color(0xFFFF7BA5), 100f, 146f, 7f, 4.2f)
                    }
                    pose == MascotPose.OOPS -> { bez(mouthC, 2.8f, 86f, 141f, 91f, 135f, 95f, 146f, 100f, 138f); bez(mouthC, 2.8f, 100f, 138f, 105f, 130f, 109f, 146f, 114f, 138f) }
                    pose == MascotPose.SLEEP -> { line(mouthC, 2.4f, 100f, 132f, 100f, 135f); quad(mouthC, 2.4f, 92f, 138f, 100f, 142f, 108f, 138f) }
                    else -> { line(mouthC, 2.4f, 100f, 132f, 100f, 136f); bez(mouthC, 2.4f, 100f, 136f, 98f, 141f, 91f, 142f, 88f, 138f); bez(mouthC, 2.4f, 100f, 136f, 102f, 141f, 109f, 142f, 112f, 138f) }
                }
                // Bigotes
                val wc = Color(0xFF7A4A2A)
                line(wc, 1.8f, 60f, 128f, 18f, 120f, 0.55f); line(wc, 1.8f, 60f, 133f, 16f, 134f, 0.55f); line(wc, 1.8f, 61f, 138f, 22f, 148f, 0.55f)
                line(wc, 1.8f, 140f, 128f, 182f, 120f, 0.55f); line(wc, 1.8f, 140f, 133f, 184f, 134f, 0.55f); line(wc, 1.8f, 139f, 138f, 178f, 148f, 0.55f)
                // Estrellita del pelo
                withTransform({ translate(150f, 49f) }) {
                    val st = path {
                        moveTo(0f, -11f); lineTo(3.2f, -3.6f); lineTo(11.2f, -2.8f); lineTo(5.2f, 2.6f); lineTo(7f, 10.5f); lineTo(0f, 6.3f)
                        lineTo(-7f, 10.5f); lineTo(-5.2f, 2.6f); lineTo(-11.2f, -2.8f); lineTo(-3.2f, -3.6f); close()
                    }
                    drawPath(st, Color(0xFFFFD60A)); drawPath(st, Color(0xFFC99A00), style = Stroke(1.6f, join = StrokeJoin.Round))
                }
            }

            // Brazos según la pose (después de la cabeza para que se vean)
            if (armMode == 1) { val j = sin(react * 40f) * 2f; arm(78f, 160f, 54f, 108f + j); arm(122f, 160f, 146f, 108f - j) }
            else if (armMode == 2) arm(122f, 160f, 110f, 136f)
            else if (armMode == 3) arm(122f, 160f, 130f + sin(react * 50f) * 3f, 116f)
            else when (pose) {
                MascotPose.WAVE -> { val w = sin(ph * 2f) * 9f; arm(122f, 160f, 150f + w, 114f - abs(w) * 0.3f) }
                MascotPose.CELEBRATE -> { arm(78f, 160f, 52f, 112f + bob * 0.2f); arm(122f, 160f, 148f, 112f + bob * 0.2f) }
                MascotPose.THINK -> arm(122f, 160f, 112f, 140f)
                MascotPose.OOPS -> { arm(76f, 160f, 60f, 136f); arm(124f, 160f, 140f, 136f) }
                MascotPose.TOOLS -> {
                    arm(124f, 160f, 148f, 166f)
                    val steel = Color(0xFFB9B4C9)
                    line(steel, 8f, 150f, 164f, 172f, 124f); dot(steel, 174f, 120f, 12f); dot(BODY_BOT, 178f, 113f, 5f)
                }
                else -> {}
            }
        }

        // Extras de cada pose
        when (pose) {
            MascotPose.THINK -> {
                dot(WHITE, 156f, 52f, 4f, 0.9f); dot(WHITE, 166f, 38f, 6f, 0.9f); oval(WHITE, 178f, 18f, 19f, 14f, 0.95f)
                label(paint, "?", 178f, 28f, 26f, INK)
            }
            MascotPose.OOPS -> {
                val drop = path { moveTo(160f, 62f); cubicTo(152f, 76f, 152f, 86f, 160f, 86f); cubicTo(168f, 86f, 168f, 76f, 160f, 62f); close() }
                drawPath(drop, Color(0xFF58B7FF))
                label(paint, "!", 36f, 54f, 30f, Color(0xFFFFD60A))
            }
            MascotPose.SLEEP -> {
                if (!reacting || react < 0.05f || react > 0.8f) for (i in 0 until 3) {
                    val k = (t + i / 3f) % 1f
                    label(paint, "Z", 146f + k * 28f, 66f - k * 44f, 14f + i * 5f, Color(0xFFBFA8FF).copy(alpha = 1f - k * 0.8f))
                }
                if (startle) label(paint, "!", 160f, 50f, 28f, Color(0xFFFFD60A))
            }
            MascotPose.LOADING -> {
                for (i in 0 until 3) dot(CONFETTI[(i * 2) % CONFETTI.size], 76f + i * 24f, 24f - abs(sin(ph - i * 0.7f)) * 14f, 7f)
            }
            MascotPose.WAVE -> {
                star4(Color(0xFFFFD60A), 32f, 52f + s * 3f, 7f)
                if (burst > 0f) { star4(Color(0xFFFFFFFF), 168f, 78f, 3f + 8f * burst); star4(Color(0xFFFF4FA3), 178f, 56f, 2f + 6f * burst); star4(Color(0xFFFFD60A), 150f, 66f, 2f + 5f * burst) }
            }
            else -> {}
        }
        // Particulas de las reacciones: corazones, globo de sueño, estornudo, sorpresa y ronquido
        if (hearts > 0f) for (i in 0 until 4) {
            val k = (hearts * 1.15f + i / 4f) % 1f
            heart(70f + i * 22f + sin(k * 7f + i) * 8f, 70f - k * 56f, 5f + 4f * k, Color(0xFFFF4FA3), 1f - k)
        }
        if (dream > 0f) {
            dot(WHITE, 138f, 74f, 3f * dream, 0.9f); dot(WHITE, 147f, 62f, 5f * dream, 0.9f)
            oval(WHITE, 164f, 36f, 24f * dream, 19f * dream, 0.95f)
            label(paint, emoji, 164f, 36f + 8f * dream, 24f * dream, INK)
        }
        if (puff > 0f) { star4(WHITE, 152f, 126f, 4f + 8f * puff); star4(Color(0xFFFFD60A), 164f, 112f, 3f + 6f * puff); star4(Color(0xFFFF4FA3), 148f, 104f, 2f + 5f * puff) }
        if (surprise) label(paint, "!", 160f, 52f, 34f, Color(0xFFFFD60A))
        if (snore) for (i in 0 until 4) {
            val k = (react * 2.5f + i / 4f) % 1f
            label(paint, "Z", 140f + k * 34f, 74f - k * 52f, 14f + i * 6f, Color(0xFFBFA8FF).copy(alpha = 1f - k * 0.85f))
        }
    }
}
