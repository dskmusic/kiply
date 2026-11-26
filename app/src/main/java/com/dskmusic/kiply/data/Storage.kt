package com.dskmusic.kiply.data

import com.dskmusic.kiply.BuildConfig
import android.content.Context
import android.os.Environment
import com.dskmusic.kiply.model.ExportKind
import java.io.File

/**
 * Carpeta única de la app en la raíz del almacenamiento (`/Kiply`), con una subcarpeta por tipo de contenido. Todo lo que
 * Kiply genera para el usuario (exportaciones, copias de proyectos, subtítulos, resultados de IA) se guarda aquí.
 * Se crea sola; necesita el acceso a todos los archivos que la app pide al empezar (se puede omitir con "Ahora no": entonces solo funcionan el selector del sistema y la exportación a la carpeta de la app).
 */
object Storage {
    // Variante Google Play: todo vive en carpetas de la app (no piden permisos) y lo exportado se publica además en la Galería.
    @Volatile private var appFiles: File? = null
    @Volatile private var appCache: File? = null

    fun init(context: Context) {
        appFiles = context.getExternalFilesDir(null) ?: context.filesDir
        appCache = context.externalCacheDir ?: context.cacheDir
    }

    val root: File get() = if (BuildConfig.PLAY_STORE) File(appFiles ?: File("/data/local/tmp"), "Kiply") else File(Environment.getExternalStorageDirectory(), "Kiply")

    fun videos() = File(root, "Videos")
    fun audio() = File(root, "Audio")
    fun gifs() = File(root, "GIF")
    fun images() = File(root, "Imágenes")
    fun projects() = File(root, "Proyectos")
    fun subtitles() = File(root, "Subtítulos")

    fun forKind(kind: ExportKind): File = if (BuildConfig.PLAY_STORE) File(File(appCache ?: root, "Kiply"), exportFolder(kind)) else when (kind) {
        ExportKind.VIDEO -> videos()
        ExportKind.AUDIO -> audio()
        ExportKind.GIF -> gifs()
        ExportKind.FRAME_PNG, ExportKind.FRAME_JPG -> images()
    }

    private fun exportFolder(kind: ExportKind) = when (kind) {
        ExportKind.VIDEO -> "Videos"; ExportKind.AUDIO -> "Audio"; ExportKind.GIF -> "GIF"; ExportKind.FRAME_PNG, ExportKind.FRAME_JPG -> "Imágenes"
    }

    /** En la variante Play las exportaciones temporales (ya copiadas a la Galería) se borran pasados dos días. */
    fun cleanOldExports() {
        if (!BuildConfig.PLAY_STORE) return
        try {
            val limit = System.currentTimeMillis() - 2L * 24 * 3600 * 1000
            File(appCache ?: return, "Kiply").walkBottomUp().filter { it.isFile && it.lastModified() < limit }.forEach { it.delete() }
        } catch (e: Throwable) { ErrorLog.log("Storage/clean", e) }
    }

    /** Carpetas predeterminadas de versiones anteriores: se tratan como "sin carpeta elegida". */
    @Suppress("DEPRECATION")
    private fun legacy(): List<File> = listOf(
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Kiply"),
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Kiply"),
    )

    /** La carpeta elegida por el usuario en Ajustes, o null si está vacía o es una predeterminada antigua. */
    fun custom(path: String): File? = if (BuildConfig.PLAY_STORE) null else path.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { f -> legacy().none { it.path == f.path } && f.path != root.path }

    /** Carpeta de exportación: la elegida o, si no hay, la subcarpeta de Kiply para ese tipo. */
    fun exportDir(customPath: String, kind: ExportKind): File = custom(customPath) ?: forKind(kind)

    /** Crea la carpeta raíz y todas las subcarpetas (si no hay permiso, no hace nada). */
    fun ensure() {
        try { listOf(root, videos(), audio(), gifs(), images(), projects(), subtitles()).forEach { it.mkdirs() } } catch (e: Throwable) { ErrorLog.log("Storage", e) }
    }
}
