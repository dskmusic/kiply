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
