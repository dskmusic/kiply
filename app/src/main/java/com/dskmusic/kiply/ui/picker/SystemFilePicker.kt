package com.dskmusic.kiply.ui.picker

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.dskmusic.kiply.media.Importer
import kotlinx.coroutines.launch

/**
 * Variante Google Play: en lugar del explorador propio (que necesita acceso a todos los archivos) abre el selector del sistema,
 * copia lo elegido a la app y devuelve las rutas. [exts] filtra por extensión (null = cualquiera). Se abre solo al mostrarse.
 */
@Composable
fun SystemFilePicker(exts: Set<String>?, multi: Boolean, onDismiss: () -> Unit, onPicked: (List<String>) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) { onDismiss(); return@rememberLauncherForActivityResult }
        scope.launch {
            val paths = uris.take(if (multi) uris.size else 1).mapNotNull { Importer.copyUri(context, it) }
                .filter { p -> exts == null || exts.isEmpty() || p.substringAfterLast('.', "").lowercase() in exts }
            if (paths.isEmpty()) onDismiss() else onPicked(paths)
        }
    }
    LaunchedEffect(Unit) { launcher.launch(arrayOf("*/*")) }
}
