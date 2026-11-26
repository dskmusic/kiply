package com.dskmusic.kiply.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.dskmusic.kiply.data.ErrorLog
import java.io.File

/**
 * Variante Google Play: copia un archivo exportado a la Galería del móvil (Películas / Imágenes / Música > Kiply) con MediaStore,
 * que no necesita ningún permiso de almacenamiento desde Android 10. El original (en la caché de la app) se usa para abrir y
 * compartir y se borra solo pasados dos días.
 */
object MediaPublisher {
    private fun mimeOf(f: File): String = when (f.extension.lowercase()) {
        "mp4" -> "video/mp4"; "webm" -> "video/webm"; "mkv" -> "video/x-matroska"
        "gif" -> "image/gif"; "png" -> "image/png"; "jpg", "jpeg" -> "image/jpeg"; "webp" -> "image/webp"
        "mp3" -> "audio/mpeg"; "m4a", "aac" -> "audio/mp4"; "wav" -> "audio/wav"; "ogg", "opus" -> "audio/ogg"
        else -> "application/octet-stream"
    }

    /** Devuelve el Uri de la copia en la Galería, o null si no se pudo (el archivo sigue disponible para compartir). */
    fun publish(context: Context, file: File): Uri? = try {
        val mime = mimeOf(file)
        val (collection, folder) = when {
            mime.startsWith("video/") -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_MOVIES
            mime.startsWith("audio/") -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_MUSIC
            else -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_PICTURES
        }
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/Kiply")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(collection, values)
            if (uri == null) null else {
                try {
                    resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                    resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                    uri
                } catch (e: Throwable) {
                    resolver.delete(uri, null, null)
                    throw e
                }
            }
        } else {
            // Android 8 y 9: carpeta pública directamente (necesita el permiso de escritura que declara la variante; si falta, no pasa nada)
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(folder), "Kiply").apply { mkdirs() }
            val dst = File(dir, file.name)
            file.copyTo(dst, overwrite = true)
            android.media.MediaScannerConnection.scanFile(context, arrayOf(dst.absolutePath), null, null)
            Uri.fromFile(dst)
        }
    } catch (e: Throwable) {
        ErrorLog.log("MediaPublisher", e)
        null
    }
}
