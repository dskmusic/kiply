package com.dskmusic.kiply.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dskmusic.kiply.AppContainer
import com.dskmusic.kiply.R
import com.dskmusic.kiply.mascot.MascotPose
import com.dskmusic.kiply.mascot.MascotView

private fun tipFor(tool: String): Int? = when (tool) {
    "text" -> R.string.tip_text
    "stickers" -> R.string.tip_stickers
    "transform" -> R.string.tip_transform
    "animation" -> R.string.tip_animation
    "adjust" -> R.string.tip_adjust
    "volume" -> R.string.tip_volume
    "filter" -> R.string.tip_filter
    "speed" -> R.string.tip_speed
    "effects" -> R.string.tip_effects
    "templates" -> R.string.tip_templates
    "crop" -> R.string.tip_crop
    else -> null
}

/** Color sutil de cada familia de herramientas (texto, pegatinas, sonido, color, movimiento). */
fun toolAccent(id: String): Color = when (id) {
    "text", "templates", "subtitles" -> Color(0xFFB066FF)
    "stickers" -> Color(0xFFFF4FA3)
    "audio", "voiceover", "volume", "audiofx" -> Color(0xFF19D3C5)
    "adjlayer", "filter", "adjust", "effects", "fxlayer" -> Color(0xFFFFB02E)
    "transform", "crop", "speed", "transition", "animation", "split", "dup" -> Color(0xFF3DA5FF)
    "morph", "morphedit" -> Color(0xFFA3E635)
    else -> Color.Unspecified
}

/** Consejo de Kip la primera vez que se abre cada panel (se marca como visto al cerrarlo o con la X). */
@Composable
fun KipTip(container: AppContainer, tool: String) {
    val text = tipFor(tool) ?: return
    val seen = container.settings.flow.collectAsState().value.tipsSeen
    if (tool in seen) return
    DisposableEffect(tool) { onDispose { container.settings.update { it.copy(tipsSeen = it.tipsSeen + tool) } } }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)).padding(start = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MascotView(MascotPose.WAVE, Modifier.size(44.dp), animated = false)
        Text(stringResource(text), Modifier.weight(1f).padding(horizontal = 8.dp), style = MaterialTheme.typography.bodySmall)
        IconButton({ container.settings.update { it.copy(tipsSeen = it.tipsSeen + tool) } }, Modifier.size(32.dp)) { Icon(Icons.Default.Close, stringResource(R.string.close), Modifier.size(16.dp)) }
    }
}
