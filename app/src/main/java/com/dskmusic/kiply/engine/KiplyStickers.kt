package com.dskmusic.kiply.engine

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Una capa de color de un sticker: relleno (stroke = 0) o contorno con ese grosor, en el cuadrado unidad (0..1). */
class StLayer(val color: Int, val stroke: Float = 0f, val build: (Path) -> Unit)

/** Sticker vectorial multicolor del pack de Kiply. [cat] es la categoría (ver [KiplyStickers.categories]). */
class PackSticker(val id: String, val cat: String, val layers: List<StLayer>)

/**
 * Pack de stickers propio, dibujado por código (sin imágenes). Se pinta igual en la bandeja (Compose, vía canvas nativo)
 * y en la vista previa / exportación ([OverlayRender]) con [draw].
 */
object KiplyStickers {
    /** Orden de las categorías en la bandeja; el nombre visible es el recurso `stk_cat_<id>`. */
    val categories = listOf("faces", "hearts", "stars", "arrows", "frames", "ribbons", "confetti", "comic", "fruits", "animals", "flowers")

    // --- Paleta alegre ---
    private const val YELLOW = 0xFFFFD60A.toInt()
    private const val ORANGE = 0xFFFF9F0A.toInt()
    private const val RED = 0xFFFF3B5C.toInt()
    private const val PINK = 0xFFFF6FB5.toInt()
    private const val PURPLE = 0xFF9B5CFF.toInt()
    private const val BLUE = 0xFF3DA5FF.toInt()
    private const val TEAL = 0xFF19D3C5.toInt()
    private const val GREEN = 0xFF4CD964.toInt()
    private const val BROWN = 0xFF8D5A3B.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val INK = 0xFF2B2140.toInt()
    private const val CREAM = 0xFFFFF1D6.toInt()

    // --- Trazos básicos ---
    private fun circle(cx: Float, cy: Float, r: Float): (Path) -> Unit = { it.addCircle(cx, cy, r, Path.Direction.CW) }
    private fun oval(l: Float, t: Float, r: Float, b: Float): (Path) -> Unit = { it.addOval(RectF(l, t, r, b), Path.Direction.CW) }
    private fun rrect(l: Float, t: Float, r: Float, b: Float, rad: Float): (Path) -> Unit = { it.addRoundRect(RectF(l, t, r, b), rad, rad, Path.Direction.CW) }

    private fun poly(vararg pts: Float): (Path) -> Unit = { p ->
        p.moveTo(pts[0], pts[1])
        var i = 2
        while (i < pts.size) { p.lineTo(pts[i], pts[i + 1]); i += 2 }
        p.close()
    }

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float): (Path) -> Unit = { it.moveTo(x1, y1); it.lineTo(x2, y2) }

    /** Estrella de [n] puntas centrada en (cx, cy), radio exterior [r] e interior [r] * [inner]. */
    private fun star(cx: Float, cy: Float, r: Float, n: Int, inner: Float, rot: Float = -90f): (Path) -> Unit = { p ->
        for (i in 0 until n * 2) {
            val rad = if (i % 2 == 0) r else r * inner
            val a = (rot * PI / 180.0 + i * PI / n).toFloat()
            val x = cx + rad * cos(a)
            val y = cy + rad * sin(a)
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
    }

    /** Corazón de ancho [w] centrado en (cx, cy). */
    private fun heart(cx: Float, cy: Float, w: Float): (Path) -> Unit = { p ->
        val s = w
        fun x(v: Float) = cx + (v - 0.5f) * s
        fun y(v: Float) = cy + (v - 0.5f) * s
        p.moveTo(x(0.5f), y(0.9f))
        p.cubicTo(x(0.1f), y(0.6f), x(0.05f), y(0.3f), x(0.25f), y(0.15f))
        p.cubicTo(x(0.4f), y(0.05f), x(0.5f), y(0.2f), x(0.5f), y(0.28f))
        p.cubicTo(x(0.5f), y(0.2f), x(0.6f), y(0.05f), x(0.75f), y(0.15f))
        p.cubicTo(x(0.95f), y(0.3f), x(0.9f), y(0.6f), x(0.5f), y(0.9f))
        p.close()
    }

    /** Pétalos: círculos de radio [pr] a distancia [d] del centro (cx, cy). */
    private fun petals(cx: Float, cy: Float, d: Float, pr: Float, n: Int): (Path) -> Unit = { p ->
        for (i in 0 until n) {
            val a = (-PI / 2 + i * 2 * PI / n).toFloat()
            p.addCircle(cx + d * cos(a), cy + d * sin(a), pr, Path.Direction.CW)
        }
    }

    private fun arcLine(l: Float, t: Float, r: Float, b: Float, start: Float, sweep: Float): (Path) -> Unit = { it.arcTo(RectF(l, t, r, b), start, sweep, true) }

    private fun L(color: Int, build: (Path) -> Unit) = StLayer(color, 0f, build)
    private fun S(color: Int, width: Float, build: (Path) -> Unit) = StLayer(color, width, build)

    // --- Cara redonda con ojos y boca ---
    private fun face(base: Int, vararg extra: StLayer): List<StLayer> = listOf(L(base, circle(0.5f, 0.5f, 0.46f))) + extra.toList()
    private val eyes = listOf(L(INK, circle(0.35f, 0.42f, 0.055f)), L(INK, circle(0.65f, 0.42f, 0.055f)))

    private fun animal(head: Int, ear: Int, nose: Int, vararg extra: StLayer, earsTop: Boolean = true): List<StLayer> {
        val ears = if (earsTop) listOf(
            L(head, poly(0.14f, 0.12f, 0.36f, 0.2f, 0.2f, 0.42f)),
            L(head, poly(0.86f, 0.12f, 0.64f, 0.2f, 0.8f, 0.42f)),
            L(ear, poly(0.19f, 0.2f, 0.31f, 0.25f, 0.22f, 0.35f)),
            L(ear, poly(0.81f, 0.2f, 0.69f, 0.25f, 0.78f, 0.35f)),
        ) else emptyList()
        return ears + listOf(L(head, oval(0.1f, 0.2f, 0.9f, 0.92f))) + extra.toList() + listOf(
            L(INK, circle(0.36f, 0.5f, 0.05f)), L(INK, circle(0.64f, 0.5f, 0.05f)),
            L(nose, oval(0.44f, 0.58f, 0.56f, 0.66f)),
            S(INK, 0.025f, arcLine(0.4f, 0.64f, 0.5f, 0.78f, 0f, 160f)), S(INK, 0.025f, arcLine(0.5f, 0.64f, 0.6f, 0.78f, 20f, 160f)),
        )
    }

    private fun flower(petal: Int, center: Int, n: Int = 6): List<StLayer> = listOf(
        L(GREEN, rrect(0.47f, 0.55f, 0.53f, 0.98f, 0.03f)),
        L(GREEN, oval(0.5f, 0.75f, 0.78f, 0.86f)),
        L(petal, petals(0.5f, 0.38f, 0.19f, 0.15f, n)),
        L(center, circle(0.5f, 0.38f, 0.12f)),
    )

    val all: List<PackSticker> = listOf(
        // --- Caritas ---
        PackSticker("face_happy", "faces", face(YELLOW, *eyes.toTypedArray(), S(INK, 0.04f, arcLine(0.28f, 0.4f, 0.72f, 0.78f, 20f, 140f)))),
        PackSticker("face_laugh", "faces", face(YELLOW, S(INK, 0.04f, arcLine(0.26f, 0.36f, 0.44f, 0.5f, 200f, 140f)), S(INK, 0.04f, arcLine(0.56f, 0.36f, 0.74f, 0.5f, 200f, 140f)), L(INK, { it.addArc(RectF(0.28f, 0.45f, 0.72f, 0.85f), 0f, 180f); it.close() }), L(RED, { it.addArc(RectF(0.38f, 0.65f, 0.62f, 0.85f), 0f, 180f); it.close() }))),
        PackSticker("face_wink", "faces", face(YELLOW, L(INK, circle(0.35f, 0.42f, 0.055f)), S(INK, 0.04f, line(0.58f, 0.42f, 0.72f, 0.42f)), S(INK, 0.04f, arcLine(0.28f, 0.4f, 0.72f, 0.78f, 20f, 140f)), L(PINK, circle(0.25f, 0.58f, 0.06f)), L(PINK, circle(0.75f, 0.58f, 0.06f)))),
        PackSticker("face_love", "faces", face(YELLOW, L(RED, heart(0.34f, 0.42f, 0.2f)), L(RED, heart(0.66f, 0.42f, 0.2f)), S(INK, 0.04f, arcLine(0.28f, 0.4f, 0.72f, 0.78f, 20f, 140f)))),
        PackSticker("face_cool", "faces", face(YELLOW, L(INK, rrect(0.2f, 0.34f, 0.46f, 0.5f, 0.05f)), L(INK, rrect(0.54f, 0.34f, 0.8f, 0.5f, 0.05f)), S(INK, 0.03f, line(0.46f, 0.38f, 0.54f, 0.38f)), S(INK, 0.04f, arcLine(0.3f, 0.45f, 0.7f, 0.78f, 20f, 140f)))),
        PackSticker("face_surprised", "faces", face(YELLOW, *eyes.toTypedArray(), L(INK, oval(0.42f, 0.58f, 0.58f, 0.8f)))),
        PackSticker("face_sad", "faces", face(BLUE, *eyes.toTypedArray(), S(INK, 0.04f, arcLine(0.3f, 0.62f, 0.7f, 0.95f, 200f, 140f)), L(WHITE, oval(0.28f, 0.5f, 0.35f, 0.64f)))),
        PackSticker("face_party", "faces", face(YELLOW, *eyes.toTypedArray(), S(INK, 0.04f, arcLine(0.28f, 0.4f, 0.72f, 0.78f, 20f, 140f)), L(PINK, poly(0.5f, -0.02f, 0.28f, 0.2f, 0.72f, 0.2f)), L(PURPLE, circle(0.5f, 0.0f, 0.05f)))),
        PackSticker("face_sleepy", "faces", face(PURPLE, S(INK, 0.04f, line(0.28f, 0.42f, 0.42f, 0.42f)), S(INK, 0.04f, line(0.58f, 0.42f, 0.72f, 0.42f)), L(INK, oval(0.44f, 0.6f, 0.56f, 0.72f)))),
        PackSticker("face_star", "faces", face(YELLOW, L(ORANGE, star(0.35f, 0.42f, 0.1f, 5, 0.45f)), L(ORANGE, star(0.65f, 0.42f, 0.1f, 5, 0.45f)), S(INK, 0.04f, arcLine(0.28f, 0.4f, 0.72f, 0.78f, 20f, 140f)))),

        // --- Corazones ---
        PackSticker("heart_red", "hearts", listOf(L(RED, heart(0.5f, 0.5f, 1f)), L(0x66FFFFFF, oval(0.2f, 0.24f, 0.34f, 0.4f)))),
        PackSticker("heart_pink", "hearts", listOf(L(PINK, heart(0.5f, 0.5f, 1f)), L(0x88FFFFFF.toInt(), oval(0.2f, 0.24f, 0.34f, 0.4f)))),
        PackSticker("heart_purple", "hearts", listOf(L(PURPLE, heart(0.5f, 0.5f, 1f)), L(0x66FFFFFF, oval(0.2f, 0.24f, 0.34f, 0.4f)))),
        PackSticker("heart_blue", "hearts", listOf(L(BLUE, heart(0.5f, 0.5f, 1f)), L(0x66FFFFFF, oval(0.2f, 0.24f, 0.34f, 0.4f)))),
        PackSticker("heart_outline", "hearts", listOf(S(RED, 0.06f, heart(0.5f, 0.5f, 0.9f)))),
        PackSticker("hearts_trio", "hearts", listOf(L(PINK, heart(0.3f, 0.65f, 0.5f)), L(RED, heart(0.68f, 0.55f, 0.6f)), L(PURPLE, heart(0.5f, 0.25f, 0.34f)))),
        PackSticker("heart_broken", "hearts", listOf(L(RED, heart(0.5f, 0.5f, 1f)), S(WHITE, 0.04f, { it.moveTo(0.5f, 0.28f); it.lineTo(0.42f, 0.45f); it.lineTo(0.56f, 0.55f); it.lineTo(0.48f, 0.72f) }))),
        PackSticker("heart_arrow", "hearts", listOf(L(RED, heart(0.5f, 0.5f, 0.95f)), S(INK, 0.04f, line(0.1f, 0.88f, 0.92f, 0.12f)), L(INK, poly(0.92f, 0.12f, 0.76f, 0.14f, 0.88f, 0.26f)))),

        // --- Estrellas y brillos ---
        PackSticker("star_yellow", "stars", listOf(L(YELLOW, star(0.5f, 0.54f, 0.5f, 5, 0.46f)), L(0x66FFFFFF, star(0.5f, 0.54f, 0.3f, 5, 0.46f)))),
        PackSticker("star_orange", "stars", listOf(L(ORANGE, star(0.5f, 0.54f, 0.5f, 5, 0.46f)))),
        PackSticker("star_outline", "stars", listOf(S(YELLOW, 0.06f, star(0.5f, 0.54f, 0.44f, 5, 0.46f)))),
        PackSticker("sparkle_big", "stars", listOf(L(YELLOW, star(0.5f, 0.5f, 0.5f, 4, 0.18f)))),
        PackSticker("sparkle_trio", "stars", listOf(L(YELLOW, star(0.4f, 0.55f, 0.36f, 4, 0.2f)), L(WHITE, star(0.78f, 0.25f, 0.2f, 4, 0.2f)), L(PINK, star(0.2f, 0.2f, 0.14f, 4, 0.2f)))),
        PackSticker("star_burst", "stars", listOf(L(PINK, star(0.5f, 0.5f, 0.5f, 12, 0.7f)), L(YELLOW, star(0.5f, 0.5f, 0.32f, 12, 0.7f)))),
        PackSticker("star_shooting", "stars", listOf(L(YELLOW, star(0.7f, 0.3f, 0.26f, 5, 0.46f)), S(ORANGE, 0.05f, line(0.5f, 0.5f, 0.08f, 0.92f)), S(YELLOW, 0.04f, line(0.58f, 0.62f, 0.3f, 0.92f)))),
        PackSticker("moon", "stars", listOf(L(YELLOW, { p ->
            // Media luna: círculo menos otro desplazado.
            p.addCircle(0.5f, 0.5f, 0.45f, Path.Direction.CW)
            val cut = Path()
            cut.addCircle(0.68f, 0.4f, 0.36f, Path.Direction.CW)
            p.op(cut, Path.Op.DIFFERENCE)
        }))),

        // --- Flechas ---
        PackSticker("arrow_right", "arrows", listOf(L(RED, poly(0.05f, 0.38f, 0.55f, 0.38f, 0.55f, 0.15f, 0.95f, 0.5f, 0.55f, 0.85f, 0.55f, 0.62f, 0.05f, 0.62f)))),
        PackSticker("arrow_up", "arrows", listOf(L(GREEN, poly(0.38f, 0.95f, 0.38f, 0.45f, 0.15f, 0.45f, 0.5f, 0.05f, 0.85f, 0.45f, 0.62f, 0.45f, 0.62f, 0.95f)))),
        PackSticker("arrow_curved", "arrows", listOf(S(BLUE, 0.09f, { it.moveTo(0.1f, 0.8f); it.cubicTo(0.1f, 0.2f, 0.7f, 0.1f, 0.8f, 0.5f) }), L(BLUE, poly(0.95f, 0.45f, 0.65f, 0.55f, 0.82f, 0.78f)))),
        PackSticker("arrow_double", "arrows", listOf(L(PURPLE, poly(0.02f, 0.5f, 0.28f, 0.2f, 0.28f, 0.4f, 0.72f, 0.4f, 0.72f, 0.2f, 0.98f, 0.5f, 0.72f, 0.8f, 0.72f, 0.6f, 0.28f, 0.6f, 0.28f, 0.8f)))),
        PackSticker("arrow_hand", "arrows", listOf(S(INK, 0.07f, { it.moveTo(0.1f, 0.5f); it.lineTo(0.85f, 0.5f) }), S(INK, 0.07f, { it.moveTo(0.6f, 0.22f); it.lineTo(0.88f, 0.5f); it.lineTo(0.6f, 0.78f) }))),
        PackSticker("arrow_zigzag", "arrows", listOf(S(ORANGE, 0.08f, { it.moveTo(0.08f, 0.8f); it.lineTo(0.3f, 0.3f); it.lineTo(0.55f, 0.7f); it.lineTo(0.75f, 0.25f) }), L(ORANGE, poly(0.92f, 0.12f, 0.6f, 0.2f, 0.8f, 0.42f)))),

        // --- Marcos ---
        PackSticker("frame_round", "frames", listOf(S(PINK, 0.07f, rrect(0.06f, 0.06f, 0.94f, 0.94f, 0.2f)), S(WHITE, 0.025f, rrect(0.12f, 0.12f, 0.88f, 0.88f, 0.16f)))),
        PackSticker("frame_polaroid", "frames", listOf(L(WHITE, rrect(0.1f, 0.04f, 0.9f, 0.96f, 0.03f)), L(0xFFD8D3E8.toInt(), rrect(0.16f, 0.1f, 0.84f, 0.72f, 0.02f)), S(0xFFB9B2D4.toInt(), 0.012f, rrect(0.1f, 0.04f, 0.9f, 0.96f, 0.03f)))),
        PackSticker("frame_dots", "frames", listOf(S(TEAL, 0.07f, rrect(0.06f, 0.06f, 0.94f, 0.94f, 0.06f)), L(YELLOW, circle(0.06f, 0.06f, 0.07f)), L(YELLOW, circle(0.94f, 0.06f, 0.07f)), L(YELLOW, circle(0.06f, 0.94f, 0.07f)), L(YELLOW, circle(0.94f, 0.94f, 0.07f)))),
        PackSticker("frame_hearts", "frames", listOf(S(RED, 0.05f, rrect(0.1f, 0.1f, 0.9f, 0.9f, 0.1f)), L(RED, heart(0.1f, 0.1f, 0.2f)), L(RED, heart(0.9f, 0.1f, 0.2f)), L(RED, heart(0.1f, 0.9f, 0.2f)), L(RED, heart(0.9f, 0.9f, 0.2f)))),
        PackSticker("frame_film", "frames", listOf(L(INK, rrect(0.04f, 0.1f, 0.96f, 0.9f, 0.04f)), L(CREAM, rrect(0.16f, 0.2f, 0.84f, 0.8f, 0.02f)), L(CREAM, rrect(0.07f, 0.17f, 0.12f, 0.24f, 0.01f)), L(CREAM, rrect(0.07f, 0.45f, 0.12f, 0.52f, 0.01f)), L(CREAM, rrect(0.07f, 0.73f, 0.12f, 0.8f, 0.01f)), L(CREAM, rrect(0.88f, 0.17f, 0.93f, 0.24f, 0.01f)), L(CREAM, rrect(0.88f, 0.45f, 0.93f, 0.52f, 0.01f)), L(CREAM, rrect(0.88f, 0.73f, 0.93f, 0.8f, 0.01f)))),

        // --- Cintas y banderines ---
        PackSticker("ribbon_banner", "ribbons", listOf(L(0xFFD94B6B.toInt(), poly(0.0f, 0.4f, 0.2f, 0.4f, 0.2f, 0.78f, 0.0f, 0.78f, 0.1f, 0.59f)), L(0xFFD94B6B.toInt(), poly(1.0f, 0.4f, 0.8f, 0.4f, 0.8f, 0.78f, 1.0f, 0.78f, 0.9f, 0.59f)), L(RED, rrect(0.12f, 0.28f, 0.88f, 0.68f, 0.02f)))),
        PackSticker("ribbon_bow", "ribbons", listOf(L(PINK, poly(0.5f, 0.5f, 0.05f, 0.2f, 0.05f, 0.8f)), L(PINK, poly(0.5f, 0.5f, 0.95f, 0.2f, 0.95f, 0.8f)), L(RED, circle(0.5f, 0.5f, 0.1f)))),
        PackSticker("ribbon_flags", "ribbons", listOf(S(INK, 0.02f, { it.moveTo(0.02f, 0.2f); it.cubicTo(0.3f, 0.5f, 0.7f, 0.5f, 0.98f, 0.2f) }), L(RED, poly(0.1f, 0.3f, 0.26f, 0.35f, 0.17f, 0.62f)), L(YELLOW, poly(0.34f, 0.4f, 0.5f, 0.42f, 0.42f, 0.7f)), L(BLUE, poly(0.58f, 0.42f, 0.74f, 0.4f, 0.66f, 0.68f)), L(GREEN, poly(0.76f, 0.36f, 0.92f, 0.3f, 0.86f, 0.58f)))),
        PackSticker("ribbon_label", "ribbons", listOf(L(YELLOW, poly(0.04f, 0.5f, 0.22f, 0.22f, 0.96f, 0.22f, 0.96f, 0.78f, 0.22f, 0.78f)), L(INK, circle(0.2f, 0.5f, 0.045f)))),

        // --- Confeti ---
        PackSticker("confetti", "confetti", listOf(
            L(RED, rrect(0.1f, 0.1f, 0.2f, 0.17f, 0.01f)), L(YELLOW, circle(0.4f, 0.12f, 0.05f)), L(BLUE, rrect(0.7f, 0.08f, 0.8f, 0.15f, 0.01f)),
            L(GREEN, circle(0.88f, 0.3f, 0.05f)), L(PINK, rrect(0.2f, 0.4f, 0.3f, 0.47f, 0.01f)), L(PURPLE, circle(0.55f, 0.42f, 0.05f)),
            L(ORANGE, rrect(0.78f, 0.55f, 0.88f, 0.62f, 0.01f)), L(TEAL, circle(0.12f, 0.7f, 0.05f)), L(RED, circle(0.4f, 0.75f, 0.05f)),
            L(YELLOW, rrect(0.62f, 0.8f, 0.72f, 0.87f, 0.01f)), L(BLUE, circle(0.3f, 0.92f, 0.04f)), L(PINK, circle(0.9f, 0.9f, 0.04f)))),
        PackSticker("balloons", "confetti", listOf(S(INK, 0.015f, line(0.3f, 0.55f, 0.5f, 0.98f)), S(INK, 0.015f, line(0.7f, 0.5f, 0.5f, 0.98f)), L(RED, oval(0.12f, 0.08f, 0.48f, 0.58f)), L(BLUE, oval(0.52f, 0.02f, 0.88f, 0.52f)))),
        PackSticker("party_hat", "confetti", listOf(L(PURPLE, poly(0.5f, 0.05f, 0.12f, 0.92f, 0.88f, 0.92f)), L(YELLOW, poly(0.38f, 0.38f, 0.62f, 0.38f, 0.7f, 0.55f, 0.3f, 0.55f)), L(PINK, circle(0.5f, 0.05f, 0.07f)))),
        PackSticker("gift", "confetti", listOf(L(RED, rrect(0.1f, 0.38f, 0.9f, 0.92f, 0.03f)), L(PINK, rrect(0.06f, 0.26f, 0.94f, 0.42f, 0.03f)), L(YELLOW, rrect(0.45f, 0.26f, 0.55f, 0.92f, 0.01f)), S(YELLOW, 0.05f, { it.moveTo(0.5f, 0.26f); it.cubicTo(0.2f, 0.0f, 0.2f, 0.26f, 0.5f, 0.26f); it.cubicTo(0.8f, 0.0f, 0.8f, 0.26f, 0.5f, 0.26f) }))),
        PackSticker("cake", "confetti", listOf(L(PINK, rrect(0.1f, 0.5f, 0.9f, 0.92f, 0.05f)), L(WHITE, rrect(0.1f, 0.5f, 0.9f, 0.62f, 0.05f)), L(YELLOW, rrect(0.46f, 0.25f, 0.54f, 0.5f, 0.01f)), L(ORANGE, oval(0.44f, 0.1f, 0.56f, 0.28f)))),

        // --- Burbujas de cómic ---
        PackSticker("bubble_speech", "comic", listOf(L(WHITE, rrect(0.05f, 0.1f, 0.95f, 0.68f, 0.2f)), L(WHITE, poly(0.2f, 0.62f, 0.14f, 0.92f, 0.45f, 0.64f)), S(INK, 0.03f, rrect(0.05f, 0.1f, 0.95f, 0.68f, 0.2f)))),
        PackSticker("bubble_thought", "comic", listOf(L(WHITE, oval(0.05f, 0.08f, 0.95f, 0.66f)), L(WHITE, circle(0.28f, 0.78f, 0.07f)), L(WHITE, circle(0.16f, 0.9f, 0.04f)), S(INK, 0.03f, oval(0.05f, 0.08f, 0.95f, 0.66f)))),
        PackSticker("bubble_shout", "comic", listOf(L(YELLOW, star(0.5f, 0.5f, 0.5f, 14, 0.62f)), S(RED, 0.03f, star(0.5f, 0.5f, 0.5f, 14, 0.62f)))),
        PackSticker("bubble_pow", "comic", listOf(L(RED, star(0.5f, 0.5f, 0.5f, 9, 0.55f)), L(YELLOW, star(0.5f, 0.5f, 0.36f, 9, 0.55f)))),
        PackSticker("bubble_cloud", "comic", listOf(L(WHITE, petals(0.5f, 0.5f, 0.27f, 0.2f, 6)), L(WHITE, circle(0.5f, 0.5f, 0.3f)))),
        PackSticker("bubble_drops", "comic", listOf(L(BLUE, poly(0.5f, 0.05f, 0.25f, 0.5f, 0.75f, 0.5f)), L(BLUE, circle(0.5f, 0.62f, 0.27f)), L(0x88FFFFFF.toInt(), oval(0.34f, 0.5f, 0.42f, 0.66f)))),

        // --- Frutas ---
        PackSticker("fruit_apple", "fruits", listOf(L(RED, heart(0.5f, 0.56f, 0.95f)), S(BROWN, 0.04f, line(0.5f, 0.3f, 0.54f, 0.12f)), L(GREEN, oval(0.54f, 0.08f, 0.8f, 0.22f)))),
        PackSticker("fruit_strawberry", "fruits", listOf(L(RED, poly(0.1f, 0.28f, 0.9f, 0.28f, 0.5f, 0.96f)), L(RED, rrect(0.1f, 0.2f, 0.9f, 0.5f, 0.15f)), L(GREEN, star(0.5f, 0.2f, 0.2f, 5, 0.45f)), L(YELLOW, circle(0.35f, 0.4f, 0.025f)), L(YELLOW, circle(0.55f, 0.46f, 0.025f)), L(YELLOW, circle(0.7f, 0.38f, 0.025f)), L(YELLOW, circle(0.5f, 0.64f, 0.025f)))),
        PackSticker("fruit_orange", "fruits", listOf(L(ORANGE, circle(0.5f, 0.55f, 0.42f)), L(GREEN, oval(0.5f, 0.08f, 0.76f, 0.2f)), L(0x66FFFFFF, oval(0.28f, 0.34f, 0.38f, 0.5f)))),
        PackSticker("fruit_cherry", "fruits", listOf(S(GREEN, 0.04f, { it.moveTo(0.28f, 0.7f); it.cubicTo(0.35f, 0.3f, 0.5f, 0.15f, 0.7f, 0.1f) }), S(GREEN, 0.04f, { it.moveTo(0.7f, 0.75f); it.cubicTo(0.7f, 0.4f, 0.7f, 0.25f, 0.7f, 0.1f) }), L(RED, circle(0.28f, 0.76f, 0.2f)), L(RED, circle(0.7f, 0.8f, 0.18f)))),
        PackSticker("fruit_watermelon", "fruits", listOf(L(GREEN, { it.addArc(RectF(0.04f, -0.4f, 0.96f, 0.92f), 0f, 180f); it.close() }), L(RED, { it.addArc(RectF(0.1f, -0.34f, 0.9f, 0.84f), 0f, 180f); it.close() }), L(INK, oval(0.3f, 0.3f, 0.36f, 0.42f)), L(INK, oval(0.5f, 0.38f, 0.56f, 0.5f)), L(INK, oval(0.68f, 0.28f, 0.74f, 0.4f)))),
        PackSticker("fruit_lemon", "fruits", listOf(L(YELLOW, oval(0.06f, 0.2f, 0.94f, 0.8f)), L(0x66FFFFFF, oval(0.24f, 0.32f, 0.4f, 0.42f)))),
        PackSticker("icecream", "fruits", listOf(L(0xFFE8B66E.toInt(), poly(0.3f, 0.5f, 0.7f, 0.5f, 0.5f, 0.98f)), L(PINK, circle(0.5f, 0.38f, 0.26f)), L(WHITE, circle(0.4f, 0.28f, 0.14f)), L(RED, circle(0.5f, 0.1f, 0.06f)))),

        // --- Animales ---
        PackSticker("animal_cat", "animals", animal(ORANGE, PINK, PINK, S(INK, 0.015f, line(0.12f, 0.6f, 0.3f, 0.62f)), S(INK, 0.015f, line(0.12f, 0.7f, 0.3f, 0.68f)), S(INK, 0.015f, line(0.88f, 0.6f, 0.7f, 0.62f)), S(INK, 0.015f, line(0.88f, 0.7f, 0.7f, 0.68f)))),
        PackSticker("animal_dog", "animals", listOf(L(BROWN, oval(0.0f, 0.2f, 0.28f, 0.7f)), L(BROWN, oval(0.72f, 0.2f, 1.0f, 0.7f))) + animal(CREAM, BROWN, INK, earsTop = false)),
        PackSticker("animal_bear", "animals", listOf(L(BROWN, circle(0.2f, 0.2f, 0.14f)), L(BROWN, circle(0.8f, 0.2f, 0.14f))) + animal(0xFFB07A52.toInt(), BROWN, INK, L(CREAM, oval(0.34f, 0.55f, 0.66f, 0.82f)), earsTop = false)),
        PackSticker("animal_bunny", "animals", listOf(L(WHITE, oval(0.2f, -0.05f, 0.42f, 0.5f)), L(WHITE, oval(0.58f, -0.05f, 0.8f, 0.5f)), L(PINK, oval(0.26f, 0.05f, 0.36f, 0.42f)), L(PINK, oval(0.64f, 0.05f, 0.74f, 0.42f))) + animal(WHITE, PINK, PINK, earsTop = false)),
        PackSticker("animal_panda", "animals", listOf(L(INK, circle(0.2f, 0.22f, 0.13f)), L(INK, circle(0.8f, 0.22f, 0.13f))) + animal(WHITE, INK, INK, L(INK, oval(0.22f, 0.4f, 0.4f, 0.62f)), L(INK, oval(0.6f, 0.4f, 0.78f, 0.62f)), earsTop = false)),
        PackSticker("animal_fox", "animals", animal(0xFFFF7A2F.toInt(), CREAM, INK, L(CREAM, poly(0.1f, 0.62f, 0.5f, 0.92f, 0.9f, 0.62f, 0.5f, 0.7f)))),
        PackSticker("animal_frog", "animals", listOf(L(GREEN, circle(0.28f, 0.2f, 0.17f)), L(GREEN, circle(0.72f, 0.2f, 0.17f)), L(WHITE, circle(0.28f, 0.2f, 0.1f)), L(WHITE, circle(0.72f, 0.2f, 0.1f)), L(INK, circle(0.28f, 0.2f, 0.05f)), L(INK, circle(0.72f, 0.2f, 0.05f)), L(GREEN, oval(0.06f, 0.2f, 0.94f, 0.94f)), S(INK, 0.03f, arcLine(0.25f, 0.45f, 0.75f, 0.85f, 10f, 160f)))),
        PackSticker("animal_chick", "animals", listOf(L(YELLOW, circle(0.5f, 0.52f, 0.42f)), L(INK, circle(0.36f, 0.45f, 0.05f)), L(INK, circle(0.64f, 0.45f, 0.05f)), L(ORANGE, poly(0.42f, 0.55f, 0.58f, 0.55f, 0.5f, 0.68f)), L(YELLOW, poly(0.5f, 0.02f, 0.44f, 0.16f, 0.56f, 0.16f)), L(PINK, circle(0.26f, 0.6f, 0.05f)), L(PINK, circle(0.74f, 0.6f, 0.05f)))),
        PackSticker("animal_unicorn", "animals", listOf(L(PINK, poly(0.5f, -0.05f, 0.44f, 0.28f, 0.56f, 0.28f)), L(PURPLE, poly(0.2f, 0.16f, 0.4f, 0.24f, 0.24f, 0.4f)), L(PURPLE, poly(0.8f, 0.16f, 0.6f, 0.24f, 0.76f, 0.4f)), L(WHITE, oval(0.1f, 0.2f, 0.9f, 0.92f)), L(INK, circle(0.36f, 0.5f, 0.05f)), L(INK, circle(0.64f, 0.5f, 0.05f)), L(PINK, circle(0.5f, 0.66f, 0.05f)), L(PINK, circle(0.24f, 0.62f, 0.05f)), L(PINK, circle(0.76f, 0.62f, 0.05f)))),

        // --- Flores y naturaleza ---
        PackSticker("flower_pink", "flowers", flower(PINK, YELLOW)),
        PackSticker("flower_blue", "flowers", flower(BLUE, YELLOW, 5)),
        PackSticker("flower_sun", "flowers", flower(YELLOW, BROWN, 10)),
        PackSticker("flower_daisy", "flowers", flower(WHITE, YELLOW, 8)),
        PackSticker("rainbow", "flowers", listOf(S(RED, 0.09f, arcLine(0.05f, 0.25f, 0.95f, 1.15f, 180f, 180f)), S(YELLOW, 0.09f, arcLine(0.14f, 0.34f, 0.86f, 1.06f, 180f, 180f)), S(GREEN, 0.09f, arcLine(0.23f, 0.43f, 0.77f, 0.97f, 180f, 180f)), S(BLUE, 0.09f, arcLine(0.32f, 0.52f, 0.68f, 0.88f, 180f, 180f)))),
        PackSticker("sun", "flowers", listOf(L(ORANGE, star(0.5f, 0.5f, 0.5f, 12, 0.7f)), L(YELLOW, circle(0.5f, 0.5f, 0.28f)), L(INK, circle(0.42f, 0.46f, 0.03f)), L(INK, circle(0.58f, 0.46f, 0.03f)), S(INK, 0.02f, arcLine(0.4f, 0.46f, 0.6f, 0.62f, 20f, 140f)))),
        PackSticker("cloud", "flowers", listOf(L(WHITE, circle(0.3f, 0.58f, 0.2f)), L(WHITE, circle(0.52f, 0.42f, 0.26f)), L(WHITE, circle(0.74f, 0.6f, 0.18f)), L(WHITE, rrect(0.2f, 0.58f, 0.82f, 0.78f, 0.1f)), S(0xFFB6C8E8.toInt(), 0.02f, rrect(0.2f, 0.58f, 0.82f, 0.78f, 0.1f)))),
        PackSticker("leaf", "flowers", listOf(L(GREEN, { it.moveTo(0.1f, 0.9f); it.cubicTo(0.05f, 0.3f, 0.5f, 0.05f, 0.92f, 0.1f); it.cubicTo(0.95f, 0.55f, 0.6f, 0.95f, 0.1f, 0.9f); it.close() }), S(0xFF2E9E45.toInt(), 0.03f, line(0.12f, 0.88f, 0.7f, 0.3f)))),
    )

    private val byId: Map<String, PackSticker> = all.associateBy { it.id }

    fun get(id: String): PackSticker? = byId[id]

    /**
     * Dibuja [def] en el cuadrado unidad del canvas actual (el llamante hace translate/scale). [path] y [paint] se reutilizan
     * para no crear objetos en cada fotograma.
     */
    fun draw(canvas: Canvas, def: PackSticker, paint: Paint, path: Path) {
        for (l in def.layers) {
            path.reset()
            l.build(path)
            paint.reset()
            paint.isAntiAlias = true
            paint.color = l.color
            if (l.stroke > 0f) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = l.stroke
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeJoin = Paint.Join.ROUND
            } else paint.style = Paint.Style.FILL
            canvas.drawPath(path, paint)
        }
    }
}
