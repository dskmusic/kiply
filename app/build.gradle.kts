import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Claves de API de los recursos online: se leen de local.properties (api.pixabay=…) o de variables de entorno
// (KIPLY_API_PIXABAY=…). Ese archivo NO se sube a Git. Sin clave, la app compila igual y la pide en Ajustes.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun apiKey(name: String): String = (localProps.getProperty("api.$name") ?: System.getenv("KIPLY_API_" + name.uppercase()) ?: "").trim()

// Versión: version.properties (versionName=1.2.8). Se puede forzar al compilar con -PversionName=1.2.9 (la Action lo hace).
// El versionCode sale del número (1.2.8 → 10208): crece siempre que la versión crece, y así las actualizaciones se instalan encima.
val versionProps = Properties().apply {
    val f = rootProject.file("version.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val appVersionName: String = ((findProperty("versionName") as String?) ?: versionProps.getProperty("versionName") ?: "1.0.0").trim()
val appVersionCode: Int = appVersionName.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }.let { (it.getOrElse(0) { 0 } * 10000 + it.getOrElse(1) { 0 } * 100 + it.getOrElse(2) { 0 }).coerceAtLeast(1) }

// Firma de release: con las variables KEYSTORE_FILE, KEYSTORE_PASSWORD, KEY_ALIAS y KEY_PASSWORD (las pone la Action de GitHub)
// se firma con tu keystore; sin ellas (compilación local) se usa la firma de depuración, útil para pruebas.
val releaseKeystore: String? = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }

android {
    namespace = "com.dskmusic.kiply"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dskmusic.kiply"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        // Solo arm64-v8a (los móviles actuales): APK más ligera.
        ndk { abiFilters += setOf("arm64-v8a") }
        buildConfigField("String", "KEY_PIXABAY", "\"${apiKey("pixabay")}\"")
        buildConfigField("String", "KEY_PEXELS", "\"${apiKey("pexels")}\"")
        buildConfigField("String", "KEY_UNSPLASH", "\"${apiKey("unsplash")}\"")
        buildConfigField("String", "KEY_WALLHAVEN", "\"${apiKey("wallhaven")}\"")
        buildConfigField("String", "KEY_COVERR", "\"${apiKey("coverr")}\"")
        buildConfigField("String", "KEY_GIPHY", "\"${apiKey("giphy")}\"")
        buildConfigField("String", "KEY_KLIPY", "\"${apiKey("klipy")}\"")
        buildConfigField("String", "KEY_JAMENDO", "\"${apiKey("jamendo")}\"")
        buildConfigField("String", "KEY_FREESOUND", "\"${apiKey("freesound")}\"")
        // true si esta compilación lleva alguna clave integrada (compilación local con local.properties): Ajustes la oculta y no la muestra nunca.
        // true solo en la variante "play" (Google Play): sin permiso de todos los archivos, con el selector del sistema y MediaStore.
        buildConfigField("boolean", "PLAY_STORE", "false")
        buildConfigField("boolean", "HAS_BUILTIN_KEYS", listOf("pixabay", "pexels", "unsplash", "wallhaven", "coverr", "giphy", "klipy", "jamendo", "freesound").any { apiKey(it).isNotEmpty() }.toString())
    }

    // Solo los idiomas de la app: las librerías de AndroidX y Google traen decenas de traducciones.
    androidResources {
        localeFilters += setOf("es", "en")
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        // Debug sin minificación; release con R8 (código y recursos recortados). Reglas en proguard-rules.pro.
        // La variante debug (Run ▶ de Android Studio) lleva otro nombre de paquete (.debug) y se instala a la vez que la release.
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
        // (Va DESPUÉS de release: initWith copia lo que release ya tiene configurado.)
        // Variante para Google Play (bundlePlay): como release, mismo paquete y firma, pero sin el permiso de todos los archivos
        // (ver src/play/AndroidManifest.xml) y SIN claves de API integradas (nunca se suben las personales a una tienda pública).
        // Para deshacerla: borrar este bloque, la carpeta app/src/play y las ramas "if (BuildConfig.PLAY_STORE)" del código.
        create("play") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            buildConfigField("boolean", "PLAY_STORE", "true")
            listOf("PIXABAY", "PEXELS", "UNSPLASH", "WALLHAVEN", "COVERR", "GIPHY", "KLIPY", "JAMENDO", "FREESOUND").forEach { buildConfigField("String", "KEY_$it", "\"\"") }
            buildConfigField("boolean", "HAS_BUILTIN_KEYS", "false")
        }
    }

    // Bytecode Java/Kotlin 17. No se fija jvmToolchain para no exigir un JDK 17 instalado:
    // el JDK con el que Android Studio ejecuta Gradle (JBR 21) compila a nivel 17.
    // Con Kotlin integrado en AGP 9, jvmTarget toma por defecto este targetCompatibility.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
        warningsAsErrors = false
        // Media3 marca casi toda la API de edición como @UnstableApi (opt-in comprobado por lint).
        disable += setOf("UnsafeOptInUsageError", "MissingPermission")
    }

    packaging {
        // Solo arm64-v8a: se descartan el resto de ABI de las librerías.
        jniLibs.excludes += setOf("lib/x86/**", "lib/armeabi-v7a/**", "lib/x86_64/**")
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/INDEX.LIST",
                "/META-INF/DEPENDENCIES",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
            )
        }
    }
}

kotlin {
    compilerOptions {
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.foundation.ExperimentalFoundationApi",
            "androidx.compose.foundation.layout.ExperimentalLayoutApi",
            "androidx.compose.animation.ExperimentalAnimationApi",
            "androidx.compose.ui.ExperimentalComposeUiApi",
            "androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi",
            "androidx.media3.common.util.UnstableApi",
            "androidx.media3.common.util.ExperimentalApi",
            "kotlinx.coroutines.ExperimentalCoroutinesApi",
            "kotlinx.coroutines.FlowPreview",
            "kotlinx.serialization.ExperimentalSerializationApi",
            "coil3.annotation.ExperimentalCoilApi",
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3.adaptive)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.media3.effect)
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.inspector)
    implementation(libs.androidx.media3.inspector.frame)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.video)
    implementation(libs.androidx.camera.view)

    implementation(libs.androidx.emoji2.emojipicker)

    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.coil.video)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)
    // Morph: puntos de la cara (modelo face_landmarker.task en assets, todo en el movil).
    implementation(libs.mediapipe.tasks.vision)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
}
