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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.OpenInFull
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.emoji2.emojipicker.EmojiPickerView
import com.dskmusic.kiply.R
import com.dskmusic.kiply.engine.Anims
import com.dskmusic.kiply.engine.KiplyStickers
import com.dskmusic.kiply.engine.Shapes
import com.dskmusic.kiply.model.Clip
import com.dskmusic.kiply.model.Easing
import com.dskmusic.kiply.model.Keyframe
import com.dskmusic.kiply.model.StickerType
import com.dskmusic.kiply.media.Thumbs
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
    // Qué bloque de ajustes está abierto ("" = ninguno): así nunca se ve todo a la vez.
    var sub by remember { mutableStateOf("") }
    var animTab by remember { mutableIntStateOf(0) }
    val pro = vm.container.settings.flow.collectAsState().value.proMode
    val st = selected?.sticker
    LaunchedEffect(selected?.id) { sub = "" }

    if (selected != null && st != null) {
        val hasPath = !selected.keyframes["x"].isNullOrEmpty() && !selected.keyframes["y"].isNullOrEmpty()
        val hasAnim = selected.animIn != null || selected.animOut != null || selected.animLoop != null
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            StkAction(Icons.Default.OpenInFull, R.string.size, sub == "size", false) { sub = if (sub == "size") "" else "size" }
            StkAction(Icons.Default.Gesture, R.string.stk_act_path, false, hasPath) { drawing = true }
            StkAction(Icons.Default.Animation, R.string.animation, sub == "anim", hasAnim) { sub = if (sub == "anim") "" else "anim" }
            StkAction(Icons.Default.MoreHoriz, R.string.more, sub == "more", false) { sub = if (sub == "more") "" else "more" }
        }
        when (sub) {
            "size" -> {
                PreciseSlider(stringResource(R.string.size), st.size, { v -> vm.updateClip(R.string.hist_sticker, selected.id, live = true) { it.copy(sticker = it.sticker?.copy(size = v)) } }, range = 0.03f..1.2f, default = 0.25f, onFinished = { vm.commit() })
                PreciseSlider(stringResource(R.string.opacity), selected.transform.opacity, { v -> vm.updateClip(R.string.hist_sticker, selected.id, live = true) { it.copy(transform = it.transform.copy(opacity = v)) } }, range = 0f..1f, default = 1f, onFinished = { vm.commit() })
                if (st.type == StickerType.SHAPE) ColorRow(st.color, { col -> vm.updateClip(R.string.hist_sticker, selected.id) { it.copy(sticker = it.sticker?.copy(color = col)) } }, alpha = true)
            }
            "anim" -> {
                val labels = listOf(R.string.anim_in, R.string.anim_loop, R.string.anim_out)
                val refs = listOf(selected.animIn, selected.animLoop, selected.animOut)
                // Un chip por momento (entra / se mueve / sale) con lo que tiene puesto: se toca uno y solo se ve ese.
                FlowRow(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0..2) {
                        val nm = refs[i]?.let { r -> Anims.all.firstOrNull { it.id == r.id }?.nameRes }?.let { stringResource(it) } ?: "–"
                        FilterChip(animTab == i, { animTab = i }, { Text(stringResource(labels[i]) + ": " + nm) })
                    }
                    if (hasAnim) AssistChip({ vm.updateClip(R.string.hist_animation, selected.id) { it.copy(animIn = null, animOut = null, animLoop = null) } }, { Text(stringResource(R.string.anim_remove_all)) }, leadingIcon = { Icon(Icons.Default.Delete, null) })
                }
                // AnimationPanel usa 0 = entrada, 1 = salida, 2 = bucle.
                AnimationPanel(vm, selected, externalTab = intArrayOf(0, 2, 1)[animTab])
            }
            "more" -> FlowRow(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip({ vm.updateClip(R.string.hist_sticker, selected.id) { it.copy(transform = it.transform.copy(flipH = !it.transform.flipH)) } }, { Text(stringResource(R.string.flip_h)) }, leadingIcon = { Icon(Icons.Default.Flip, null) })
                AssistChip({ vm.edit(R.string.hist_duplicate) { it.duplicateClip(selected.id) } }, { Text(stringResource(R.string.duplicate)) }, leadingIcon = { Icon(Icons.Default.ContentCopy, null) })
                if (hasPath) AssistChip({ vm.updateClip(R.string.hist_sticker, selected.id) { it.copy(keyframes = it.keyframes - setOf("x", "y")) } }, { Text(stringResource(R.string.stk_path_remove)) }, leadingIcon = { Icon(Icons.Default.Close, null) })
                AssistChip({ vm.deleteSelected() }, { Text(stringResource(R.string.delete)) }, leadingIcon = { Icon(Icons.Default.Delete, null) })
            }
        }
    }
    if (drawing && selected != null) DrawPathDialog(vm, selected) { drawing = false }
    // Con un bloque de ajustes abierto no se enseña la galería: menos cosas a la vez.
    if (sub.isNotEmpty() && selected != null && st != null) return

    // FlowRow: con etiquetas largas la fila no cabe y se cortaría fuera de la pantalla.
    val tabs = buildList {
        add(R.string.stk_tab_kiply); add(R.string.emoji); add(R.string.stk_tab_gifs)
        add(R.string.shapes)   // las formas están en los dos modos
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
}

@Composable
private fun StkAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: Int, active: Boolean, badge: Boolean, onClick: () -> Unit) {
    val bg = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
    Column(Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.layout.Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(26.dp))
            if (badge) androidx.compose.foundation.layout.Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(9.dp).clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.colorScheme.tertiary))
        }
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
    }
}
