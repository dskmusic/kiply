package com.dskmusic.kiply.engine

import android.content.Context
import com.dskmusic.kiply.AppContainer
import com.dskmusic.kiply.data.ErrorLog
import com.dskmusic.kiply.media.Importer
import com.dskmusic.kiply.media.MediaType
import com.dskmusic.kiply.model.AnimRef
import com.dskmusic.kiply.model.Clip
import com.dskmusic.kiply.model.ClipKind
import com.dskmusic.kiply.model.ColorFill
import com.dskmusic.kiply.model.Easing
import com.dskmusic.kiply.model.EffectInstance
import com.dskmusic.kiply.model.Keyframe
import com.dskmusic.kiply.model.LayerKind
import com.dskmusic.kiply.model.MediaRef
import com.dskmusic.kiply.model.Project
import com.dskmusic.kiply.model.StickerSpec
import com.dskmusic.kiply.model.StickerType
import com.dskmusic.kiply.model.Transform
import com.dskmusic.kiply.model.Transition
import com.dskmusic.kiply.model.addToTrack
import com.dskmusic.kiply.model.insertMain
import com.dskmusic.kiply.model.newId
import com.dskmusic.kiply.ui.editor.sizeFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Proyecto de demostración pensado para peques: 4 escenas de colores (sin fotos ni vídeos), con transiciones entre ellas, textos de las
 * plantillas, pegatinas que botan, una pegatina que sigue un camino, efectos de brillo y una musiquita alegre (propia, en
 * assets/demo) cortada al compás. Es un proyecto normal: se abre en el editor y se puede tocar todo.
 */
object DemoBuilder {

    class Result(val project: Project, val musicTitle: String)

    /** Compás de la musiquita de assets/demo/demo_music.wav: 124 pulsos por minuto; cada escena dura 8 pulsos. */
    private const val PERIOD_US = 483_871L
    private const val SCENE_BEATS = 8
    private const val SCENE_US = PERIOD_US * SCENE_BEATS
    private const val TRANSITION_US = 700_000L

    private fun grad(angle: Float, vararg c: Long) = ColorFill(c.map { it.toInt() }, angle)

    /** Copia la musiquita de la demo a la carpeta de la app y la analiza (null si no está). */
    private suspend fun demoSong(context: Context): MediaRef? = try {
        val f = File(context.filesDir, "demo/demo_music.wav")
        if (!f.exists()) {
            f.parentFile?.mkdirs()
            context.assets.open("demo/demo_music.wav").use { i -> f.outputStream().use { o -> i.copyTo(o) } }
        }
        Importer.probe(context, f.path, MediaType.AUDIO)?.copy(title = "Kiply")
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Throwable) {
        ErrorLog.log("Demo/music", e)
        null
    }

    @Suppress("UNUSED_PARAMETER")
    suspend fun build(context: Context, container: AppContainer, es: Boolean, online: Boolean = true): Result = withContext(Dispatchers.Default) {
        fun s(a: String, b: String) = if (es) a else b
        val now = System.currentTimeMillis()
        val (w, h) = sizeFor(9, 16, 720)
        var p = Project(id = newId(), name = s("Demo de Kiply", "Kiply demo"), createdAt = now, modifiedAt = now, width = w, height = h, fps = 30, demo = true)

        // Transiciones y efectos que existen y funcionan en este móvil
        FxThumbs.validateRegistry()
        val okTr = { id: String -> Registry.transition(id) != null && id !in FxThumbs.brokenTransitions }
        val okFx = { id: String -> Registry.effect(id) != null && id !in FxThumbs.brokenEffects }
        val trs = listOf("circle_open", "zoom_blur", "slide_left", "bounce", "spin", "whip", "fade").filter(okTr)

        // --- Fondos: una escena de color cada 8 pulsos, unidas con transiciones (el solape lo reparte el motor, centrado en el pulso)
        val fills = listOf(
            grad(135f, 0xFF6A3DE8, 0xFFFF4FA3),
            grad(135f, 0xFF19D3C5, 0xFF3D6BFF),
            grad(135f, 0xFFFFB02E, 0xFFFF4F7B),
            grad(135f, 0xFFB066FF, 0xFFFF8FD0),
        )
        fun td(i: Int): Long = if (i <= 0 || i >= fills.size || trs.isEmpty()) 0L else TRANSITION_US
        val main = fills.mapIndexed { i, f ->
            Clip(
                kind = ClipKind.COLOR, durationUs = SCENE_US + td(i) / 2 + td(i + 1) / 2, fill = f,
                transitionIn = if (td(i) > 0L) Transition(trs[(i - 1) % trs.size], td(i)) else null,
                animLoop = AnimRef(if (i % 2 == 0) "breathe_zoom" else "drift"),
            )
        }
        p = p.insertMain(main)

        fun at(scene: Int) = scene * SCENE_US
        fun beat(scene: Int, n: Float) = at(scene) + (n * PERIOD_US).toLong()

        /** Texto de una plantilla, ajustado a la escena (con otro texto si se pide). */
        fun tpl(id: String, scene: Int, text: String? = null, y: Float? = null): Clip? {
            val c = Templates.get(id)?.toClip(es, beat(scene, 0.5f)) ?: return null
            var spec = c.text ?: return null
            if (text != null) {
                var done = false
                spec = spec.copy(layers = spec.layers.map { l -> if (!done && l.kind == LayerKind.TEXT && l.text.isNotBlank()) { done = true; l.copy(text = text) } else l })
            }
            return c.copy(durationUs = SCENE_US - PERIOD_US, text = spec, transform = if (y != null) c.transform.copy(y = y) else c.transform)
        }

        /** Pegatina que entra en el pulso [at] de la escena y se queda hasta casi el final de ella. */
        fun sticker(type: StickerType, value: String, scene: Int, atBeat: Float, x: Float, y: Float, size: Float, loop: String? = "hop", extra: (Clip) -> Clip = { it }): Clip {
            val start = beat(scene, atBeat)
            return extra(Clip(
                kind = ClipKind.STICKER, startUs = start, durationUs = (at(scene) + SCENE_US - start - PERIOD_US / 2).coerceAtLeast(PERIOD_US),
                transform = Transform(x = x, y = y), sticker = StickerSpec(type, value, 0xFFFFFFFF.toInt(), size),
                animIn = AnimRef("pop", 450_000L), animOut = AnimRef("fade", 250_000L), animLoop = loop?.let { AnimRef(it) },
            ))
        }

        /** Capa de efecto sobre una escena (confeti, brillos...), solo si ese efecto funciona. */
        fun fx(scene: Int, fromBeat: Float, beats: Float, id: String): Clip? =
            if (!okFx(id)) null else Clip(kind = ClipKind.ADJUST, startUs = beat(scene, fromBeat), durationUs = (beats * PERIOD_US).toLong(), effects = listOf(EffectInstance(defId = id)))

        val heart = KiplyStickers.all.firstOrNull { it.cat == "hearts" }?.id ?: "heart_pink"
        val star = KiplyStickers.all.firstOrNull { it.cat == "stars" }?.id

        val clips = ArrayList<Clip>()
        val effects = ArrayList<Clip>()

        // 1 · Saludo
        tpl("cute_hello", 0, y = -0.18f)?.let(clips::add)
        clips += sticker(StickerType.EMOJI, "🐱", 0, 0.5f, 0f, 0.2f, 0.42f)
        clips += sticker(StickerType.EMOJI, "✨", 0, 2f, -0.3f, 0.02f, 0.14f, loop = "breathe")
        clips += sticker(StickerType.EMOJI, "💖", 0, 4f, 0.32f, 0.38f, 0.14f, loop = "heartbeat")
        clips += sticker(StickerType.EMOJI, "⭐", 0, 6f, -0.32f, 0.36f, 0.13f, loop = "rotate")
        fx(0, 0f, 8f, "sparkles")?.let(effects::add)

        // 2 · Una pegatina que sigue un camino (ondulado, de lado a lado)
        tpl("trend_caption", 1, s("¡mira cómo sigue el camino!", "watch it follow the path!"), y = -0.3f)?.let(clips::add)
        clips += sticker(StickerType.PACK, heart, 1, 0.5f, 0f, 0f, 0.2f, loop = null) { c ->
            val n = 16
            val dur = c.durationUs
            val xs = (0 until n).map { i -> val u = i / (n - 1f); Keyframe(dur * i / (n - 1), -0.3f + 0.6f * u, Easing.LINEAR) }
            val ys = (0 until n).map { i -> val u = i / (n - 1f); Keyframe(dur * i / (n - 1), 0.12f + 0.14f * sin(u * 2f * PI.toFloat() * 1.5f), Easing.LINEAR) }
            c.copy(keyframes = mapOf("x" to xs, "y" to ys))
        }
        clips += sticker(StickerType.EMOJI, "🌟", 1, 2f, 0f, 0.38f, 0.12f, loop = "wobble")
        clips += sticker(StickerType.EMOJI, "🎈", 1, 5f, -0.32f, 0.3f, 0.16f, loop = "float")
        fx(1, 0f, 8f, "bubbles")?.let(effects::add)

        // 3 · Colores
        tpl("cute_rainbow", 2, y = -0.12f)?.let(clips::add)
        clips += sticker(if (star != null) StickerType.PACK else StickerType.EMOJI, star ?: "⭐", 2, 0.5f, -0.3f, 0.26f, 0.2f, loop = "rotate")
        clips += sticker(StickerType.EMOJI, "🌈", 2, 2f, 0.28f, 0.3f, 0.26f, loop = "float")
        clips += sticker(StickerType.EMOJI, "🦄", 2, 4f, 0f, 0.4f, 0.2f, loop = "hop")
        fx(2, 0f, 8f, "confetti")?.let(effects::add)

        // 4 · Tu turno
        tpl("cute_sparkle", 3, s("✨ ¡Ahora tú! ✨", "✨ Your turn! ✨"), y = -0.05f)?.let(clips::add)
        clips += sticker(StickerType.EMOJI, "🎬", 3, 0.5f, 0f, 0.22f, 0.34f, loop = "wobble")
        clips += sticker(StickerType.EMOJI, "🎉", 3, 2f, -0.3f, 0.38f, 0.16f, loop = "hop")
        clips += sticker(StickerType.EMOJI, "🎉", 3, 3f, 0.3f, 0.38f, 0.16f, loop = "hop")
        fx(3, 0f, 8f, "lens_flare")?.let(effects::add)

        // Capas de efecto debajo de textos y pegatinas
        for (c in effects) p = p.addToTrack(c)
        for (c in clips.sortedBy { it.startUs }) p = p.addToTrack(c)

        // --- Música: la musiquita de la demo, cortada a lo que dura el vídeo, con fundido al final
        val song = demoSong(context)
        if (song != null) {
            val total = p.mainTrack.clips.maxOfOrNull { it.endUs } ?: (SCENE_US * fills.size)
            val len = min(total, song.durationUs)
            p = p.addToTrack(Importer.clipFor(song, 0L, asAudio = true).copy(
                startUs = 0L, srcInUs = 0L, srcOutUs = len, durationUs = len,
                fadeInUs = 200_000L, fadeOutUs = min(1_500_000L, len / 2), label = song.title,
            ))
        }
        Result(p, song?.title ?: "")
    }
}
