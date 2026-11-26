package com.dskmusic.kiply.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import com.dskmusic.kiply.data.ErrorLog
import com.dskmusic.kiply.media.Importer
import com.dskmusic.kiply.media.MediaType
import com.dskmusic.kiply.model.AnimRef
import com.dskmusic.kiply.model.Clip
import com.dskmusic.kiply.model.ClipKind
import com.dskmusic.kiply.model.ColorFill
import com.dskmusic.kiply.model.EffectInstance
import com.dskmusic.kiply.model.FitMode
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
import kotlin.math.min

/** Texto de una plantilla de texto (ver [Templates]) colocado en una escena; [es]/[en] sustituyen el texto de la plantilla. */
class TText(val tpl: String, val es: String? = null, val en: String? = null, val y: Float? = null, val atBeat: Float = 0.5f)

/** Pegatina emoji que entra en el pulso [atBeat] de la escena. */
class TSticker(val emoji: String, val x: Float, val y: Float, val size: Float, val loop: String? = "hop", val atBeat: Float = 0.5f)

/** Escena de [beats] pulsos: con [slot] es un hueco (foto o vídeo que el usuario sustituye); si no, una tarjeta de color. */
class TScene(
    val beats: Int, val colors: List<Long>, val slot: Boolean = false,
    val texts: List<TText> = emptyList(), val stickers: List<TSticker> = emptyList(), val fx: String? = null,
)

class VideoTemplate(
    val id: String, val nameEs: String, val nameEn: String, val emoji: String, val cover: List<Long>,
    val bpm: Int, val music: String, val transitions: List<String>, val scenes: List<TScene>,
) {
    fun name(es: Boolean) = if (es) nameEs else nameEn
}

/**
 * Plantillas de vídeo con huecos: proyectos ya montados (transiciones, textos animados, pegatinas, efectos y música) donde el
 * usuario solo sustituye las fotos y vídeos ("Sustituir"): se conserva todo lo demás. Cada hueco es una imagen de muestra con el
 * icono de cámara (clip marcado como `slot`).
 */
object VideoTemplates {
    private val PINK = listOf(0xFFFF4FA3, 0xFFB066FF)
    private val AQUA = listOf(0xFF19D3C5, 0xFF3D6BFF)
    private val SUN = listOf(0xFFFFB02E, 0xFFFF4F7B)
    private val LILAC = listOf(0xFFB066FF, 0xFFFF8FD0)
    private val MINT = listOf(0xFF4CD9A0, 0xFF19B5D3)
    private val CORAL = listOf(0xFFFF7A59, 0xFFFFC145)
    private val NAVY = listOf(0xFF1B1464, 0xFF7C4DFF)
    private val PEACH = listOf(0xFFFFB6A3, 0xFFFF8FB1)
    private val LIME = listOf(0xFFB7F34D, 0xFF19D3C5)
    private val CANDY = listOf(0xFFFF5FA2, 0xFFFFC1E3)
    private val XMAS = listOf(0xFF1B7F4B, 0xFFC62828)
    private val ICE = listOf(0xFF7FD6FF, 0xFFB388FF)
    private val SPOOKY = listOf(0xFFFF7A1A, 0xFF2B1B3D)
    private val ROSE = listOf(0xFFFF5C8A, 0xFFFF2D55)
    private val FOREST = listOf(0xFF4CD9A0, 0xFFB7F34D)

    private fun slot(beats: Int, c: List<Long>, texts: List<TText> = emptyList(), st: List<TSticker> = emptyList(), fx: String? = null) = TScene(beats, c, true, texts, st, fx)
    private fun card(beats: Int, c: List<Long>, texts: List<TText> = emptyList(), st: List<TSticker> = emptyList(), fx: String? = null) = TScene(beats, c, false, texts, st, fx)
    private fun s(e: String, x: Float, y: Float, size: Float = 0.16f, loop: String? = "hop", at: Float = 0.5f) = TSticker(e, x, y, size, loop, at)

    val all: List<VideoTemplate> = listOf(
        VideoTemplate("mi_dia", "Mi día", "My day", "☀️", SUN, 92, "music_chill", listOf("slide_left", "fade", "circle_open"), listOf(
            card(4, PEACH, listOf(TText("trend_day", "mi día ✨", "my day ✨", y = -0.1f)), listOf(s("☀️", 0f, 0.2f, 0.3f))),
            slot(8, PEACH, listOf(TText("trend_caption", "por la mañana", "in the morning", y = 0.3f)), fx = "sparkles"),
            slot(8, SUN, listOf(TText("trend_caption", "después", "later", y = 0.3f))),
            slot(8, CORAL, listOf(TText("trend_caption", "por la noche", "at night", y = 0.3f)), listOf(s("🌙", 0.3f, -0.35f, 0.14f, "float"))),
            card(4, NAVY, listOf(TText("trend_nofilter")), listOf(s("💜", 0f, 0.25f, 0.2f, "heartbeat"))),
        )),
        VideoTemplate("cumple", "Cumpleaños", "Birthday", "🎂", SUN, 124, "demo_music", listOf("zoom_blur", "bounce", "circle_open"), listOf(
            card(4, SUN, listOf(TText("cute_birthday", y = -0.1f)), listOf(s("🎂", 0f, 0.22f, 0.32f, "wobble"), s("🎈", -0.32f, 0.3f, 0.16f, "float"), s("🎈", 0.32f, 0.3f, 0.16f, "float", 1f)), "confetti"),
            slot(8, PINK, listOf(TText("trend_caption", "¡a soplar las velas!", "make a wish!", y = 0.3f)), listOf(s("🎉", -0.3f, -0.34f, 0.15f))),
            slot(8, CORAL, fx = "confetti"),
            slot(8, LILAC, listOf(TText("trend_rate"))),
            card(4, PINK, listOf(TText("cute_party")), listOf(s("🎁", 0f, 0.25f, 0.26f, "wobble")), "confetti"),
        )),
        VideoTemplate("amigas", "Mejores amigas", "Best friends", "💕", CANDY, 108, "music_cute", listOf("circle_open", "fade", "bounce"), listOf(
            card(4, CANDY, listOf(TText("cute_bff", y = -0.1f)), listOf(s("💕", 0f, 0.25f, 0.28f, "heartbeat")), "sparkles"),
            slot(7, CANDY, st = listOf(s("💖", 0.32f, -0.34f, 0.15f, "heartbeat"))),
            slot(7, LILAC, listOf(TText("trend_caption", "nuestro mejor día", "our best day", y = 0.3f))),
            slot(7, PEACH, st = listOf(s("✨", -0.3f, -0.34f, 0.14f, "breathe"))),
            slot(7, PINK, listOf(TText("cute_love", y = 0.28f))),
        )),
        VideoTemplate("mascota", "Mi mascota", "My pet", "🐾", MINT, 108, "music_cute", listOf("bounce", "slide_left", "circle_open"), listOf(
            card(4, MINT, listOf(TText("cute_hello", "mi mascota 🐾", "my pet 🐾", y = -0.1f)), listOf(s("🐶", -0.25f, 0.22f, 0.24f), s("🐱", 0.25f, 0.22f, 0.24f, "hop", 1f))),
            slot(8, MINT, st = listOf(s("🦴", 0.3f, -0.34f, 0.14f, "wobble"))),
            slot(8, LIME, listOf(TText("trend_caption", "¡qué mona!", "so cute!", y = 0.3f))),
            slot(8, AQUA, st = listOf(s("🐾", -0.3f, 0.34f, 0.15f, "float"))),
            card(4, CANDY, listOf(TText("cute_love")), listOf(s("🐾", 0f, 0.25f, 0.24f, "heartbeat"))),
        )),
        VideoTemplate("baile", "Baile", "Dance", "💃", NAVY, 136, "music_dance", listOf("zoom_blur", "whip", "spin", "bounce"), listOf(
            card(4, NAVY, listOf(TText("trend_noway", "¡A BAILAR!", "LET'S DANCE!")), listOf(s("💃", -0.25f, 0.25f, 0.26f, "hop"), s("🕺", 0.25f, 0.25f, 0.26f, "hop", 1f)), "lens_flare"),
            slot(4, NAVY), slot(4, PINK, fx = "sparkles"), slot(4, AQUA), slot(4, LILAC, fx = "confetti"), slot(4, CORAL), slot(4, PINK),
            card(4, NAVY, listOf(TText("trend_slay")), listOf(s("🔥", 0f, 0.25f, 0.24f, "wobble")), "sparkles"),
        )),
        VideoTemplate("kawaii", "Kawaii", "Kawaii", "🌸", LILAC, 108, "music_cute", listOf("circle_open", "fade", "slide_left"), listOf(
            card(4, LILAC, listOf(TText("cute_sparkle", y = -0.1f)), listOf(s("🌸", -0.3f, 0.25f, 0.2f, "float"), s("🎀", 0.3f, 0.25f, 0.2f, "wobble", 1f)), "sparkles"),
            slot(7, LILAC, st = listOf(s("🌸", 0.3f, -0.34f, 0.15f, "float"))),
            slot(7, CANDY, listOf(TText("cute_pastel", y = 0.3f))),
            slot(7, PEACH, st = listOf(s("🎀", -0.3f, -0.34f, 0.15f, "wobble"))),
            slot(7, PINK, listOf(TText("cute_star", y = 0.3f))),
        )),
        VideoTemplate("meme", "Meme", "Meme", "😂", CORAL, 124, "demo_music", listOf("slide_left", "whip", "zoom_blur"), listOf(
            card(4, CORAL, listOf(TText("trend_pov", "POV: mi cara cuando…", "POV: my face when…", y = -0.1f)), listOf(s("🤔", 0f, 0.22f, 0.3f, "wobble"))),
            slot(8, CORAL, listOf(TText("trend_caption", "yo esperando", "me waiting", y = 0.3f))),
            card(4, NAVY, listOf(TText("trend_plot")), listOf(s("😱", 0f, 0.25f, 0.28f, "wobble"))),
            slot(8, PINK, listOf(TText("trend_caption", "yo después", "me after", y = 0.3f))),
            card(4, SUN, listOf(TText("trend_lol")), listOf(s("😂", 0f, 0.25f, 0.3f, "wobble"))),
        )),
        VideoTemplate("antes_despues", "Antes y después", "Before & after", "✨", NAVY, 92, "music_chill", listOf("fade", "circle_open"), listOf(
            card(4, NAVY, listOf(TText("trend_storytime", "ANTES", "BEFORE")), emptyList()),
            slot(10, NAVY, listOf(TText("trend_caption", "antes", "before", y = 0.3f))),
            card(4, LILAC, listOf(TText("trend_slay", "DESPUÉS", "AFTER")), listOf(s("✨", -0.3f, 0.3f, 0.16f, "breathe"), s("✨", 0.3f, 0.3f, 0.16f, "breathe", 1f)), "sparkles"),
            slot(10, LILAC, listOf(TText("trend_caption", "después", "after", y = 0.3f)), fx = "sparkles"),
            card(4, PINK, listOf(TText("trend_rate")), listOf(s("🤩", 0f, 0.25f, 0.26f, "wobble"))),
        )),
        VideoTemplate("verano", "Verano", "Summer", "🌴", SUN, 124, "demo_music", listOf("slide_left", "circle_open", "bounce"), listOf(
            card(4, SUN, listOf(TText("cute_sunny", "☀️ verano", "☀️ summer", y = -0.1f)), listOf(s("🌴", -0.3f, 0.26f, 0.22f, "float"), s("🕶️", 0.3f, 0.26f, 0.2f, "wobble", 1f))),
            slot(7, SUN, st = listOf(s("🍉", 0.3f, -0.34f, 0.15f, "hop"))),
            slot(7, AQUA, listOf(TText("trend_caption", "playa y sol", "sun and sea", y = 0.3f)), listOf(s("🏖️", -0.3f, -0.34f, 0.15f, "float"))),
            slot(7, CORAL, st = listOf(s("🍦", 0.3f, -0.34f, 0.15f, "wobble"))),
            slot(7, MINT, fx = "bubbles"),
        )),
        VideoTemplate("receta", "Receta paso a paso", "Step by step", "🧁", PEACH, 92, "music_chill", listOf("slide_left", "fade", "circle_open"), listOf(
            card(4, PEACH, listOf(TText("trend_tuto", "paso a paso", "step by step", y = 0f)), listOf(s("🧁", 0f, -0.2f, 0.3f, "wobble"))),
            slot(8, PEACH, listOf(TText("trend_caption", "paso 1", "step 1", y = 0.3f))),
            slot(8, CORAL, listOf(TText("trend_caption", "paso 2", "step 2", y = 0.3f))),
            slot(8, SUN, listOf(TText("trend_caption", "paso 3", "step 3", y = 0.3f))),
            card(4, PINK, listOf(TText("cute_cupcake")), listOf(s("😋", 0f, 0.25f, 0.24f, "wobble"))),
        )),
        VideoTemplate("storytime", "Storytime", "Storytime", "📖", NAVY, 92, "music_chill", listOf("fade", "circle_open", "slide_left"), listOf(
            card(4, NAVY, listOf(TText("trend_storytime")), listOf(s("📖", 0f, 0.25f, 0.26f, "breathe"))),
            slot(8, NAVY, listOf(TText("trend_caption", "había una vez…", "once upon a time…", y = 0.3f))),
            slot(8, LILAC, listOf(TText("trend_caption", "y entonces…", "and then…", y = 0.3f))),
            slot(8, PINK, listOf(TText("trend_caption", "¡no te lo vas a creer!", "you won't believe it!", y = 0.3f))),
            card(4, NAVY, listOf(TText("trend_tbt", "FIN", "THE END", y = 0f)), listOf(s("✨", 0f, 0.25f, 0.2f, "breathe"))),
        )),
        VideoTemplate("top3", "Mi top 3", "My top 3", "🏆", SUN, 136, "music_dance", listOf("zoom_blur", "spin", "whip"), listOf(
            card(4, NAVY, listOf(TText("trend_rank", "TOP 3", "TOP 3")), listOf(s("🏆", 0f, 0.25f, 0.28f, "wobble")), "sparkles"),
            slot(8, CORAL, listOf(TText("trend_rate", "#3", "#3"))),
            slot(8, PINK, listOf(TText("trend_rate", "#2", "#2"))),
            slot(8, SUN, listOf(TText("trend_rate", "#1 🥇", "#1 🥇")), fx = "confetti"),
            card(4, NAVY, listOf(TText("trend_slay")), emptyList(), "sparkles"),
        )),
        VideoTemplate("recuerdos", "Recuerdos", "Memories", "📸", LILAC, 92, "music_chill", listOf("fade", "circle_open"), listOf(
            card(4, LILAC, listOf(TText("trend_tbt", "recuerdos", "memories", y = -0.05f)), listOf(s("📸", 0f, 0.22f, 0.28f, "breathe"))),
            slot(7, LILAC, st = listOf(s("💭", 0.3f, -0.34f, 0.15f, "float"))),
            slot(7, PEACH, listOf(TText("trend_vibes", y = 0.28f))),
            slot(7, NAVY, st = listOf(s("✨", -0.3f, -0.34f, 0.14f, "breathe"))),
            slot(7, PINK, listOf(TText("cute_hug", y = 0.28f)), fx = "sparkles"),
        )),
        VideoTemplate("gaming", "Gaming", "Gaming", "🎮", NAVY, 136, "music_dance", listOf("whip", "zoom_blur", "spin"), listOf(
            card(4, NAVY, listOf(TText("trend_noway", "GAME ON", "GAME ON")), listOf(s("🎮", 0f, 0.25f, 0.28f, "wobble")), "lens_flare"),
            slot(6, NAVY), slot(6, AQUA, fx = "sparkles"), slot(6, LILAC), slot(6, PINK, listOf(TText("trend_wait2", "¡nivel superado!", "level up!"))),
            card(4, NAVY, listOf(TText("trend_rank", "GG", "GG")), listOf(s("🏆", 0f, 0.25f, 0.24f, "wobble")), "confetti"),
        )),
        VideoTemplate("viaje", "Mi viaje", "My trip", "✈️", AQUA, 92, "music_chill", listOf("slide_left", "circle_open", "fade"), listOf(
            card(4, AQUA, listOf(TText("trend_aesthetic")), listOf(s("✈️", 0.3f, -0.3f, 0.2f, "float"), s("🌍", -0.3f, 0.3f, 0.2f, "float", 1f))),
            slot(7, AQUA, st = listOf(s("📍", 0.3f, -0.34f, 0.14f, "hop"))),
            slot(7, MINT, listOf(TText("trend_caption", "qué lugar", "what a place", y = 0.3f))),
            slot(7, SUN, st = listOf(s("🧳", -0.3f, -0.34f, 0.15f, "wobble"))),
            slot(7, LILAC, listOf(TText("trend_nofilter"))),
        )),
        VideoTemplate("navidad", "Navidad", "Christmas", "🎄", XMAS, 108, "music_cute", listOf("circle_open", "fade", "slide_left"), listOf(
            card(4, XMAS, listOf(TText("outro_xmas", y = -0.1f)), listOf(s("🎄", 0f, 0.22f, 0.3f, "wobble"), s("⭐", -0.3f, -0.34f, 0.14f, "breathe"), s("❄️", 0.3f, -0.34f, 0.14f, "float", 1f)), "sparkles"),
            slot(7, XMAS, st = listOf(s("🎁", 0.3f, -0.34f, 0.15f, "wobble"))),
            slot(7, ICE, listOf(TText("trend_caption", "en familia", "with family", y = 0.3f)), listOf(s("☃️", -0.3f, -0.34f, 0.15f, "float"))),
            slot(7, XMAS, st = listOf(s("🔔", 0.3f, -0.34f, 0.15f, "wobble")), fx = "sparkles"),
            slot(7, ICE, listOf(TText("cute_love", "feliz Navidad 💗", "merry Christmas 💗", y = 0.28f))),
        )),
        VideoTemplate("halloween", "Halloween", "Halloween", "🎃", SPOOKY, 136, "music_dance", listOf("zoom_blur", "whip", "bounce"), listOf(
            card(4, SPOOKY, listOf(TText("trend_noway", "¡BU!", "BOO!")), listOf(s("🎃", -0.25f, 0.25f, 0.26f, "wobble"), s("👻", 0.25f, 0.25f, 0.26f, "float", 1f)), "lens_flare"),
            slot(6, SPOOKY, st = listOf(s("🦇", 0.3f, -0.34f, 0.15f, "float"))),
            slot(6, NAVY, listOf(TText("trend_caption", "¡qué susto!", "so spooky!", y = 0.3f))),
            slot(6, SPOOKY, st = listOf(s("🕸️", -0.3f, -0.34f, 0.15f, "breathe"))),
            slot(6, NAVY, fx = "sparkles"),
            card(4, SPOOKY, listOf(TText("trend_plot", "¡TRUCO O TRATO!", "TRICK OR TREAT!")), listOf(s("🍬", 0f, 0.25f, 0.24f, "wobble")), "confetti"),
        )),
        VideoTemplate("sanvalentin", "San Valentín", "Valentine's", "💌", ROSE, 108, "music_cute", listOf("circle_open", "fade", "bounce"), listOf(
            card(4, ROSE, listOf(TText("cute_love", y = -0.1f)), listOf(s("💌", 0f, 0.22f, 0.3f, "heartbeat")), "sparkles"),
            slot(7, ROSE, st = listOf(s("💖", 0.3f, -0.34f, 0.15f, "heartbeat"))),
            slot(7, CANDY, listOf(TText("trend_caption", "mi persona favorita", "my favorite person", y = 0.3f))),
            slot(7, PINK, st = listOf(s("🌹", -0.3f, -0.34f, 0.15f, "float"))),
            slot(7, ROSE, listOf(TText("cute_hug", y = 0.28f)), fx = "sparkles"),
        )),
        VideoTemplate("cole", "Vuelta al cole", "Back to school", "🎒", AQUA, 124, "demo_music", listOf("slide_left", "bounce", "circle_open"), listOf(
            card(4, AQUA, listOf(TText("trend_main", "vuelta al cole 🎒", "back to school 🎒", y = -0.1f)), listOf(s("📚", 0f, 0.22f, 0.28f, "wobble"))),
            slot(7, AQUA, st = listOf(s("✏️", 0.3f, -0.34f, 0.15f, "wobble"))),
            slot(7, SUN, listOf(TText("trend_caption", "mi clase", "my class", y = 0.3f))),
            slot(7, LIME, st = listOf(s("🎨", -0.3f, -0.34f, 0.15f, "float"))),
            slot(7, PINK, listOf(TText("trend_rate"))),
        )),
        VideoTemplate("deporte", "Deporte", "Sports", "⚽", LIME, 136, "music_dance", listOf("zoom_blur", "whip", "spin"), listOf(
            card(4, NAVY, listOf(TText("trend_noway", "¡A POR ELLO!", "LET'S GO!")), listOf(s("⚽", -0.25f, 0.25f, 0.26f, "hop"), s("🏀", 0.25f, 0.25f, 0.26f, "hop", 1f)), "lens_flare"),
            slot(6, LIME), slot(6, AQUA, fx = "sparkles"), slot(6, CORAL), slot(6, LIME, listOf(TText("trend_lol", "¡GOL!", "GOAL!"))),
            card(4, NAVY, listOf(TText("trend_rank", "GG", "GG")), listOf(s("🏆", 0f, 0.25f, 0.24f, "wobble")), "confetti"),
        )),
        VideoTemplate("pijama", "Fiesta de pijamas", "Pajama party", "🌙", NAVY, 92, "music_chill", listOf("fade", "circle_open"), listOf(
            card(4, NAVY, listOf(TText("cute_sleepy", y = -0.1f)), listOf(s("🌙", -0.3f, 0.25f, 0.22f, "float"), s("🧸", 0.3f, 0.25f, 0.22f, "wobble", 1f))),
            slot(7, NAVY, st = listOf(s("⭐", 0.3f, -0.34f, 0.15f, "breathe"))),
            slot(7, LILAC, listOf(TText("trend_caption", "noche de peli", "movie night", y = 0.3f)), listOf(s("🍿", -0.3f, -0.34f, 0.15f, "wobble"))),
            slot(7, NAVY, st = listOf(s("💤", 0.3f, -0.34f, 0.15f, "float"))),
            slot(7, PINK, listOf(TText("cute_love", "buenas noches 💗", "good night 💗", y = 0.28f)), fx = "sparkles"),
        )),
        VideoTemplate("foodie", "Foodie", "Foodie", "🍕", CORAL, 124, "demo_music", listOf("slide_left", "bounce", "circle_open"), listOf(
            card(4, CORAL, listOf(TText("cute_donut", y = -0.1f)), listOf(s("🍕", -0.25f, 0.25f, 0.24f, "wobble"), s("🍩", 0.25f, 0.25f, 0.24f, "hop", 1f))),
            slot(7, CORAL, st = listOf(s("🍔", 0.3f, -0.34f, 0.15f, "wobble"))),
            slot(7, SUN, listOf(TText("trend_caption", "¡qué rico!", "so yummy!", y = 0.3f))),
            slot(7, PEACH, st = listOf(s("🍓", -0.3f, -0.34f, 0.15f, "hop"))),
            slot(7, CORAL, listOf(TText("trend_rate"))),
        )),
        VideoTemplate("naturaleza", "Naturaleza", "Nature", "🌿", FOREST, 92, "music_chill", listOf("fade", "circle_open", "slide_left"), listOf(
            card(4, FOREST, listOf(TText("trend_aesthetic")), listOf(s("🌿", -0.3f, 0.28f, 0.2f, "float"), s("🦋", 0.3f, 0.28f, 0.2f, "float", 1f))),
            slot(7, FOREST, st = listOf(s("🌸", 0.3f, -0.34f, 0.15f, "float"))),
            slot(7, MINT, listOf(TText("trend_vibes", y = 0.28f))),
            slot(7, LIME, st = listOf(s("🌞", -0.3f, -0.34f, 0.15f, "breathe"))),
            slot(7, FOREST, listOf(TText("trend_nofilter")), fx = "sparkles"),
        )),
        VideoTemplate("gracias", "Gracias", "Thank you", "🎁", PEACH, 108, "music_cute", listOf("circle_open", "fade", "bounce"), listOf(
            card(4, PEACH, listOf(TText("cute_hug", "gracias 💗", "thank you 💗", y = -0.1f)), listOf(s("🎁", 0f, 0.22f, 0.3f, "wobble")), "sparkles"),
            slot(7, PEACH, st = listOf(s("💐", 0.3f, -0.34f, 0.15f, "float"))),
            slot(7, PINK, listOf(TText("trend_caption", "por todo", "for everything", y = 0.3f))),
            slot(7, LILAC, st = listOf(s("✨", -0.3f, -0.34f, 0.14f, "breathe"))),
            slot(7, PEACH, listOf(TText("cute_love")), fx = "sparkles"),
        )),
        VideoTemplate("glowup", "Glow up", "Glow up", "✨", LILAC, 124, "demo_music", listOf("zoom_blur", "circle_open", "whip"), listOf(
            card(4, LILAC, listOf(TText("trend_slay", "GLOW UP ✨", "GLOW UP ✨")), listOf(s("💅", -0.28f, 0.25f, 0.22f, "wobble"), s("💄", 0.28f, 0.25f, 0.22f, "wobble", 1f)), "sparkles"),
            slot(6, LILAC), slot(6, PINK, fx = "sparkles"), slot(6, CANDY), slot(6, LILAC, listOf(TText("trend_fit"))),
            card(4, PINK, listOf(TText("trend_rank", "10/10", "10/10")), listOf(s("🤩", 0f, 0.25f, 0.26f, "wobble")), "confetti"),
        )),
    )

    fun get(id: String): VideoTemplate? = all.firstOrNull { it.id == id }

    private const val TRANSITION_US = 600_000L

    /** Copia la música de assets/demo a la carpeta de la app y la analiza (null si no está). */
    private suspend fun song(context: Context, name: String): MediaRef? = try {
        val f = File(context.filesDir, "demo/$name.wav")
        if (!f.exists()) {
            f.parentFile?.mkdirs()
            context.assets.open("demo/$name.wav").use { i -> f.outputStream().use { o -> i.copyTo(o) } }
        }
        Importer.probe(context, f.path, MediaType.AUDIO)?.copy(title = "Kiply")
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Throwable) {
        ErrorLog.log("Template/music", e)
        null
    }

    /** Imagen de muestra de un hueco: degradado con un icono de cámara y "Tu foto o vídeo · toca y pulsa Sustituir". */
    private fun slotImage(context: Context, colors: List<Long>, es: Boolean): File {
        val key = colors.joinToString("") { java.lang.Long.toHexString(it and 0xFFFFFFFFL) } + if (es) "_es" else "_en"
        val f = File(context.filesDir, "templates/slot_$key.jpg")
        if (f.exists()) return f
        f.parentFile?.mkdirs()
        val w = 720
        val h = 1280
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), colors[0].toInt(), colors.getOrElse(1) { colors[0] }.toInt(), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        p.color = 0x33FFFFFF
        cv.drawRoundRect(RectF(70f, 400f, 650f, 900f), 56f, 56f, p)
        // cámara
        p.color = 0xFFFFFFFF.toInt()
        cv.drawRoundRect(RectF(250f, 560f, 470f, 720f), 26f, 26f, p)
        cv.drawRoundRect(RectF(305f, 528f, 385f, 572f), 12f, 12f, p)
        p.color = colors[0].toInt()
        cv.drawCircle(360f, 640f, 48f, p)
        p.color = 0xFFFFFFFF.toInt()
        cv.drawCircle(360f, 640f, 30f, p)
        p.textAlign = Paint.Align.CENTER
        p.typeface = android.graphics.Typeface.DEFAULT_BOLD
        p.textSize = 46f
        cv.drawText(if (es) "Tu foto o vídeo" else "Your photo or video", w / 2f, 800f, p)
        p.typeface = android.graphics.Typeface.DEFAULT
        p.textSize = 34f
        p.alpha = 210
        cv.drawText(if (es) "Tócala y pulsa Sustituir" else "Select it and press Replace", w / 2f, 858f, p)
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        return f
    }

    /** Monta el proyecto de la plantilla (listo para abrir en el editor, con el aviso de "cómo sustituir"). */
    suspend fun build(context: Context, t: VideoTemplate, es: Boolean): Project = withContext(Dispatchers.Default) {
        val period = 60_000_000L / t.bpm
        val (w, h) = sizeFor(9, 16, 720)
        FxThumbs.validateRegistry()
        val okTr = { id: String -> Registry.transition(id) != null && id !in FxThumbs.brokenTransitions }
        val okFx = { id: String -> Registry.effect(id) != null && id !in FxThumbs.brokenEffects }
        val trs = t.transitions.filter(okTr)
        val n = t.scenes.size
        fun td(i: Int): Long = if (i <= 0 || i >= n || trs.isEmpty()) 0L else TRANSITION_US
        val starts = LongArray(n)
        for (i in 1 until n) starts[i] = starts[i - 1] + t.scenes[i - 1].beats * period

        val main = t.scenes.mapIndexed { i, sc ->
            val dur = sc.beats * period + td(i) / 2 + td(i + 1) / 2
            val tr = if (td(i) > 0L) Transition(trs[(i - 1) % trs.size], td(i)) else null
            val fill = ColorFill(sc.colors.map { it.toInt() }, 135f)
            val m = if (sc.slot) Importer.probe(context, slotImage(context, sc.colors, es).path, MediaType.IMAGE) else null
            if (m != null) {
                Importer.clipFor(m, dur).copy(durationUs = dur, slot = true, transform = Transform(fit = FitMode.FILL), transitionIn = tr, animLoop = AnimRef(if (i % 2 == 0) "kb_zoom_in" else "kb_zoom_out"))
            } else {
                Clip(kind = ClipKind.COLOR, durationUs = dur, fill = fill, transitionIn = tr, animLoop = AnimRef(if (i % 2 == 0) "breathe_zoom" else "drift"))
            }
        }
        val now = System.currentTimeMillis()
        var p = Project(id = newId(), name = t.name(es), createdAt = now, modifiedAt = now, width = w, height = h, fps = 30, templateHint = true)
        p = p.insertMain(main)

        val overlays = ArrayList<Clip>()
        val effects = ArrayList<Clip>()
        for ((i, sc) in t.scenes.withIndex()) {
            val sceneEnd = starts[i] + sc.beats * period
            for (tx in sc.texts) {
                val start = starts[i] + (tx.atBeat * period).toLong()
                val c = Templates.get(tx.tpl)?.toClip(es, start) ?: continue
                var spec = c.text ?: continue
                val custom = if (es) tx.es else tx.en
                if (custom != null) {
                    var done = false
                    spec = spec.copy(layers = spec.layers.map { l -> if (!done && l.kind == LayerKind.TEXT && l.text.isNotBlank()) { done = true; l.copy(text = custom) } else l })
                }
                overlays += c.copy(durationUs = (sceneEnd - start - period / 2).coerceAtLeast(period), text = spec, transform = if (tx.y != null) c.transform.copy(y = tx.y) else c.transform)
            }
            for (st in sc.stickers) {
                val start = starts[i] + (st.atBeat * period).toLong()
                overlays += Clip(
                    kind = ClipKind.STICKER, startUs = start, durationUs = (sceneEnd - start - period / 2).coerceAtLeast(period),
                    transform = Transform(x = st.x, y = st.y), sticker = StickerSpec(StickerType.EMOJI, st.emoji, 0xFFFFFFFF.toInt(), st.size),
                    animIn = AnimRef("pop", 450_000L), animOut = AnimRef("fade", 250_000L), animLoop = st.loop?.let { AnimRef(it) },
                )
            }
            val fx = sc.fx
            if (fx != null && okFx(fx)) effects += Clip(kind = ClipKind.ADJUST, startUs = starts[i], durationUs = sc.beats * period, effects = listOf(EffectInstance(defId = fx)))
        }
        for (c in effects) p = p.addToTrack(c)
        for (c in overlays.sortedBy { it.startUs }) p = p.addToTrack(c)

        // Música: la de la plantilla, cortada a lo que dura el vídeo, con fundido al final
        val s = song(context, t.music)
        if (s != null) {
            val total = p.mainTrack.clips.maxOfOrNull { it.endUs } ?: (starts[n - 1] + t.scenes[n - 1].beats * period)
            val len = min(total, s.durationUs)
            p = p.addToTrack(Importer.clipFor(s, 0L, asAudio = true).copy(startUs = 0L, srcInUs = 0L, srcOutUs = len, durationUs = len, fadeInUs = 200_000L, fadeOutUs = min(1_500_000L, len / 2), label = s.title))
        }
        p
    }
}
