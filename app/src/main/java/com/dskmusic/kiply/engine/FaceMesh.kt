package com.dskmusic.kiply.engine

import android.content.Context
import android.graphics.BitmapFactory
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import kotlin.math.max

/** Puntos de la cara con MediaPipe. El modelo (assets/face_landmarker.task) viaja dentro de la app: todo ocurre en el móvil. */
object FaceMesh {

    /** Los 468 puntos (x,y en 0..1 de la foto) de la cara más grande de la imagen, o null si no hay ninguna. Bloqueante. */
    fun landmarks(context: Context, path: String): FloatArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
        val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val opts = FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("face_landmarker.task").build())
            .setRunningMode(RunningMode.IMAGE)
            .setNumFaces(4)
            .setMinFaceDetectionConfidence(0.4f)
            .build()
        val fl = FaceLandmarker.createFromOptions(context.applicationContext, opts)
        try {
            val res = fl.detect(BitmapImageBuilder(bmp).build())
            var best: FloatArray? = null
            var bestArea = 0f
            for (lm in res.faceLandmarks()) {
                if (lm.size < 468) continue
                var x0 = 1f; var x1 = 0f; var y0 = 1f; var y1 = 0f
                for (i in 0 until 468) { val p = lm[i]; if (p.x() < x0) x0 = p.x(); if (p.x() > x1) x1 = p.x(); if (p.y() < y0) y0 = p.y(); if (p.y() > y1) y1 = p.y() }
                val area = (x1 - x0) * (y1 - y0)
                if (area > bestArea) { bestArea = area; best = FloatArray(468 * 2) { if (it % 2 == 0) lm[it / 2].x() else lm[it / 2].y() } }
            }
            return best
        } finally {
            try { fl.close() } catch (e: Throwable) { }
        }
    }
}
