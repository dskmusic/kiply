package com.dskmusic.kiply.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.emoji2.emojipicker.EmojiPickerView
import com.dskmusic.kiply.R
import com.dskmusic.kiply.engine.KiplyStickers
import com.dskmusic.kiply.engine.Shapes
import com.dskmusic.kiply.model.Clip
import com.dskmusic.kiply.model.Easing
import com.dskmusic.kiply.model.Keyframe
import com.dskmusic.kiply.model.StickerType
import com.dskmusic.kiply.model.duplicateClip
import com.dskmusic.kiply.ui.ColorRow
import com.dskmusic.kiply.ui.PreciseSlider
import kotlin.math.hypot

private fun catRes(c: String): Int = when (c) {
    "faces" -> R.string.stk_cat_faces
    "hearts" -> R.string.stk_cat_hearts
    "stars" -> R.string.stk_cat_stars
    "arrows" -> R.string.stk_cat_arrows
    "frames" -> R.string.stk_cat_frames
    "ribbons" -> R.string.stk_cat_ribbons
    "confetti" -> R.string.stk_cat_confetti
    "comic" -> R.string.stk_cat_comic
    "fruits" -> R.string.stk_cat_fruits
    "animals" -> R.string.stk_cat_animals
    else -> R.string.stk_cat_flowers
}

/**
 * Bandeja de pegatinas. Pestañas: Kiply (pack vectorial propio), Emojis, GIFs e imágenes y, en modo Pro, Formas.
 * Con una pegatina seleccionada arriba salen sus ajustes rápidos: tamaño, opacidad, voltear, duplicar, borrar,
 * animar y dibujar el camino con el dedo.
 */
@Composable
fun StickersPanel(vm: EditorViewModel, selected: Clip?, pick: (PickRequest) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var cat by remember { mutableStateOf(KiplyStickers.categories.first()) }
    var drawing by remember { mutableStateOf(false) }
    val pro = vm.container.settings.flow.collectAsState().value.proMode
    val st = selected?.sticker

    if (selected != null && st != null) {
        PreciseSlider(stringResource(R.string.size), st.size, { v -> vm.updateClip(R.string.hist_sticker, selected.id, live = true) { it.copy(sticker = it.sticker?.copy(size = v)) } }, range = 0.03f..1.2f, default = 0.25f, onFinished = { vm.commit() })
        PreciseSlider(stringResource(R.string.opacity), selected.transform.opacity, { v -> vm.updateClip(R.string.hist_sticker, selected.id, live = true) { it.copy(transform = it.transform.copy(opacity = v)) } }, range = 0f..1f, default = 1f, onFinished = { vm.commit() })
        if (st.type == StickerType.SHAPE) ColorRow(st.color, { col -> vm.updateClip(R.string.hist_sticker, selected.id) { it.copy(sticker = it.sticker?.copy(color = col)) } }, alpha = true)
        FlowRow(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AssistChip({ vm.tool.value = "animation" }, { Text(stringResource(R.string.animation)) }, leadingIcon = { Icon(Icons.Default.Animation, null) })
            AssistChip({ drawing = true }, { Text(stringResource(R.string.stk_draw_path)) }, leadingIcon = { Icon(Icons.Default.Gesture, null) })
            AssistChip({ vm.updateClip(R.string.hist_sticker, selected.id) { it.copy(transform = it.transform.copy(flipH = !it.transform.flipH)) } }, { Text(stringResource(R.string.flip_h)) }, leadingIcon = { Icon(Icons.Default.Flip, null) })
            AssistChip({ vm.edit(R.string.hist_duplicate) { it.duplicateClip(selected.id) } }, { Text(stringResource(R.string.duplicate)) }, leadingIcon = { Icon(Icons.Default.ContentCopy, null) })
            AssistChip({ vm.deleteSelected() }, { Text(stringResource(R.string.delete)) }, leadingIcon = { Icon(Icons.Default.Delete, null) })
        }
    }

    // FlowRow: con etiquetas largas la fila no cabe y se cortaría fuera de la pantalla.
    val tabs = buildList {
        add(R.string.stk_tab_kiply); add(R.string.emoji); add(R.string.stk_tab_gifs)
        if (pro) add(R.string.shapes)
    }
    FlowRow(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((i, r) in tabs.withIndex()) FilterChip(tab == i, { tab = i }, { Text(stringResource(r)) })
    }
    when (tab) {
        0 -> {
            FlowRow(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in KiplyStickers.categories) FilterChip(cat == c, { cat = c }, { Text(stringResource(catRes(c))) })
            }
            FlowRow(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in KiplyStickers.all.filter { it.cat == cat }) {
                    val paint = remember { android.graphics.Paint() }
                    val path = remember { android.graphics.Path() }
                    Canvas(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest).clickable { vm.addSticker(StickerType.PACK, s.id) }.padding(6.dp)) {
                        drawIntoCanvas { c ->
                            val n = c.nativeCanvas
                            val save = n.save()
                            n.scale(size.width, size.height)
                            KiplyStickers.draw(n, s, paint, path)
                            n.restoreToCount(save)
                        }
                    }
                }
            }
        }
        1 -> AndroidView(
            factory = { ctx -> EmojiPickerView(ctx).apply { emojiGridColumns = 8; setOnEmojiPickedListener { item -> vm.addSticker(StickerType.EMOJI, item.emoji) } } },
            modifier = Modifier.fillMaxWidth().height(300.dp),
        )
        2 -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ pick(PickRequest(PickKind.MEDIA, AddTarget.STICKER, multi = true) { vm.addMedia(it, AddTarget.STICKER) }) }) { Text(stringResource(R.string.pick_images_gifs)) }
            Text(stringResource(R.string.sticker_online_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        else -> {
            val tint = MaterialTheme.colorScheme.onSurface
            FlowRow(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in Shapes.all) {
                    val path = remember(s.id) { android.graphics.Path().also { s.build(it) }.asComposePath() }
                    Canvas(Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest).clickable { vm.addSticker(StickerType.SHAPE, s.id) }.padding(8.dp)) {
                        scale(size.width, size.height, pivot = Offset.Zero) {
                            if (s.stroke) drawPath(path, tint, style = Stroke(0.08f)) else drawPath(path, tint)
                        }
                    }
                }
            }
        }
    }
    if (drawing && selected != null) DrawPathDialog(vm, selected) { drawing = false }
}

/** Convierte el trazo (puntos 0..1 sobre el lienzo) en fotogramas clave x / y repartidos por igual a lo largo del clip. */
private fun pathKeyframes(pts: List<Offset>, durUs: Long, n: Int = 24): Pair<List<Keyframe>, List<Keyframe>>? {
    if (pts.size < 2) return null
    val cum = FloatArray(pts.size)
    for (i in 1 until pts.size) cum[i] = cum[i - 1] + hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y)
    val total = cum.last()
    if (total < 0.02f) return null
    val xs = ArrayList<Keyframe>()
    val ys = ArrayList<Keyframe>()
    var j = 0
    for (k in 0 until n) {
        val d = total * k / (n - 1)
        while (j < pts.size - 2 && cum[j + 1] < d) j++
        val seg = cum[j + 1] - cum[j]
        val f = if (seg <= 0f) 0f else ((d - cum[j]) / seg).coerceIn(0f, 1f)
        val x = pts[j].x + (pts[j + 1].x - pts[j].x) * f
        val y = pts[j].y + (pts[j + 1].y - pts[j].y) * f
        val t = durUs * k / (n - 1)
        // Las claves "x" / "y" son el desplazamiento del centro en fracción del lienzo (0 = centrado).
        xs.add(Keyframe(t, x - 0.5f, Easing.LINEAR))
        ys.add(Keyframe(t, y - 0.5f, Easing.LINEAR))
    }
    return xs to ys
}

/** Pantalla para dibujar con el dedo por dónde se mueve la pegatina durante su duración. */
@Composable
private fun DrawPathDialog(vm: EditorViewModel, clip: Clip, onDismiss: () -> Unit) {
    val pts: SnapshotStateList<Offset> = remember { mutableStateListOf() }
    val project = vm.project.collectAsState().value
    val aspect = if (project != null && project.height > 0) project.width.toFloat() / project.height else 9f / 16f
    // Fotograma actual de la vista previa como fondo (si está disponible).
    val shot = remember { try { vm.previewShot?.invoke()?.takeIf { !it.isRecycled }?.asImageBitmap() } catch (e: Throwable) { null } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.stk_path_hint), style = MaterialTheme.typography.titleMedium)
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    val w = if (maxWidth / maxHeight > aspect) maxHeight * aspect else maxWidth
                    val h = w / aspect
                    Canvas(
                        Modifier.size(w, h).background(Color(0xFF20222B)).pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { o -> pts.clear(); pts.add(Offset((o.x / size.width).coerceIn(0f, 1f), (o.y / size.height).coerceIn(0f, 1f))) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    pts.add(Offset((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f)))
                                },
                            )
                        },
                    ) {
                        shot?.let { drawImage(it, dstSize = IntSize(size.width.toInt(), size.height.toInt())) }
                        if (pts.size > 1) {
                            val path = Path()
                            path.moveTo(pts[0].x * size.width, pts[0].y * size.height)
                            for (i in 1 until pts.size) path.lineTo(pts[i].x * size.width, pts[i].y * size.height)
                            drawPath(path, Color(0xFFFFD60A), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton({ pts.clear() }) { Text(stringResource(R.string.clear)) }
                    OutlinedButton(onDismiss) { Text(stringResource(R.string.cancel)) }
                    Button({
                        val kf = pathKeyframes(pts.toList(), clip.durationUs)
                        if (kf != null) vm.updateClip(R.string.hist_sticker, clip.id) { it.copy(keyframes = it.keyframes + mapOf("x" to kf.first, "y" to kf.second)) }
                        onDismiss()
                    }) { Text(stringResource(R.string.stk_path_done)) }
                }
            }
        }
    }
}
