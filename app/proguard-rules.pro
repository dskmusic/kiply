# Reglas de R8 para el build release.
# Las librerías de AndroidX, Media3, Coil, OkHttp y kotlinx.serialization traen sus propias reglas (consumer rules).
# Aquí solo lo propio de Kiply que se lee por reflexión.

# --- Los modelos serializados (proyectos .kiply y ajustes) se leen por nombre de campo
-keepclassmembers class com.dskmusic.kiply.model.** { *; }
-keepclassmembers class com.dskmusic.kiply.data.** { *; }
-keep,includedescriptorclasses class com.dskmusic.kiply.**$$serializer { *; }
-keepclassmembers class com.dskmusic.kiply.** {
    *** Companion;
}
-keepclasseswithmembers class com.dskmusic.kiply.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Trazas legibles en el registro de errores
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- MediaPipe (puntos de la cara para el Morph): usa JNI y busca clases por nombre
-keep class com.google.mediapipe.** { *; }
-keep class com.google.protobuf.** { *; }
# Flogger (lo usa MediaPipe) busca su clase en la pila por nombre: no se renombra ni se inserta en linea.
-keep class com.google.common.flogger.** { *; }
-dontwarn com.google.common.flogger.**
-dontwarn com.google.mediapipe.**
-dontwarn com.google.protobuf.**
-dontwarn javax.lang.model.**
-dontwarn autovalue.shaded.**
