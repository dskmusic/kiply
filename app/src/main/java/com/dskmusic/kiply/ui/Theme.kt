package com.dskmusic.kiply.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.dskmusic.kiply.R
import com.dskmusic.kiply.data.AppSettings
import com.dskmusic.kiply.data.ThemeMode

/** Acentos preestablecidos (además del selector HSL libre). */
val AccentPresets: List<Int> = listOf(
    0xFFB066FF.toInt(), 0xFFFF4FA3.toInt(), 0xFF19D3C5.toInt(), 0xFF3DA5FF.toInt(), 0xFFFFD60A.toInt(),
    0xFFFF9F0A.toInt(), 0xFFFF453A.toInt(), 0xFF4CD964.toInt(), 0xFF7C5CFF.toInt(), 0xFF8E8E93.toInt(),
)

private fun hsl(h: Float, s: Float, l: Float): Color = Color(ColorUtils.HSLToColor(floatArrayOf(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))

/** Ajusta la luminosidad de un color hasta que se lee bien (contraste mínimo [min]) sobre [bg]; así ningún acento deja texto casi invisible. */
private fun fit(h: Float, s: Float, l0: Float, bg: Color, min: Float, darker: Boolean): Color {
    var l = l0
    var col = hsl(h, s, l)
    var i = 0
    while (ColorUtils.calculateContrast(col.toArgb(), bg.toArgb()) < min && i < 40) {
        l += if (darker) -0.02f else 0.02f
        col = hsl(h, s, l)
        i++
    }
    return col
}

/** Esquema Material 3 derivado del color de acento. */
fun kiplyScheme(accent: Int, dark: Boolean, oled: Boolean): ColorScheme {
    val a = FloatArray(3)
    ColorUtils.colorToHSL(accent, a)
    val h = a[0]
    val s = a[1]
    val n = minOf(s, 0.14f) // saturación de los neutros teñidos
    return if (dark) {
        val bg = if (oled) Color.Black else hsl(h, n, 0.065f)
        darkColorScheme(
            primary = fit(h, s, 0.72f, bg, 6f, darker = false), onPrimary = hsl(h, s, 0.1f),
            primaryContainer = hsl(h, s * 0.8f, 0.26f), onPrimaryContainer = hsl(h, s, 0.9f),
            secondary = hsl(h, s * 0.45f, 0.74f), onSecondary = hsl(h, s * 0.45f, 0.14f),
            secondaryContainer = hsl(h, s * 0.4f, 0.22f), onSecondaryContainer = hsl(h, s * 0.45f, 0.9f),
            tertiary = fit((h + 60f) % 360f, s * 0.6f, 0.74f, bg, 6f, darker = false), onTertiary = hsl((h + 60f) % 360f, s * 0.6f, 0.14f),
            tertiaryContainer = hsl((h + 60f) % 360f, s * 0.5f, 0.24f), onTertiaryContainer = hsl((h + 60f) % 360f, s * 0.6f, 0.9f),
            background = bg, onBackground = hsl(h, n, 0.92f),
            surface = bg, onSurface = hsl(h, n, 0.92f),
            surfaceVariant = hsl(h, n, if (oled) 0.13f else 0.19f), onSurfaceVariant = hsl(h, n, 0.82f),
            surfaceDim = bg, surfaceBright = hsl(h, n, 0.22f),
            surfaceContainerLowest = if (oled) Color.Black else hsl(h, n, 0.045f),
            surfaceContainerLow = hsl(h, n, if (oled) 0.035f else 0.09f),
            surfaceContainer = hsl(h, n, if (oled) 0.055f else 0.11f),
            surfaceContainerHigh = hsl(h, n, if (oled) 0.085f else 0.145f),
            surfaceContainerHighest = hsl(h, n, if (oled) 0.12f else 0.185f),
            outline = hsl(h, n, 0.58f), outlineVariant = hsl(h, n, 0.28f),
            inverseSurface = hsl(h, n, 0.9f), inverseOnSurface = hsl(h, n, 0.15f), inversePrimary = hsl(h, s, 0.4f),
        )
    } else {
        // Claro "papel": fondo con un toque de color (no blanco puro) y tarjetas algo más claras que el fondo.
        val nl = minOf(s * 0.6f, 0.22f)
        val bgL = hsl(h, nl, 0.935f)
        lightColorScheme(
            primary = fit(h, s, 0.42f, bgL, 5.5f, darker = true), onPrimary = Color.White,
            primaryContainer = hsl(h, s, 0.87f), onPrimaryContainer = hsl(h, s, 0.12f),
            secondary = fit(h, s * 0.45f, 0.4f, bgL, 6f, darker = true), onSecondary = Color.White,
            secondaryContainer = hsl(h, s * 0.5f, 0.87f), onSecondaryContainer = hsl(h, s * 0.5f, 0.12f),
            tertiary = fit((h + 60f) % 360f, s * 0.6f, 0.4f, bgL, 5.5f, darker = true), onTertiary = Color.White,
            tertiaryContainer = hsl((h + 60f) % 360f, s * 0.6f, 0.87f), onTertiaryContainer = hsl((h + 60f) % 360f, s * 0.6f, 0.12f),
            background = bgL, onBackground = hsl(h, n, 0.08f),
            surface = bgL, onSurface = hsl(h, n, 0.08f),
            surfaceVariant = hsl(h, nl, 0.87f), onSurfaceVariant = hsl(h, n, 0.24f),
            surfaceDim = hsl(h, nl, 0.84f), surfaceBright = hsl(h, nl, 0.97f),
            surfaceContainerLowest = hsl(h, nl, 0.975f),
            surfaceContainerLow = hsl(h, nl, 0.955f),
            surfaceContainer = hsl(h, nl, 0.925f),
            surfaceContainerHigh = hsl(h, nl, 0.9f),
            surfaceContainerHighest = hsl(h, nl, 0.87f),
            outline = hsl(h, n, 0.4f), outlineVariant = hsl(h, nl, 0.76f),
            inverseSurface = hsl(h, n, 0.2f), inverseOnSurface = hsl(h, n, 0.95f), inversePrimary = hsl(h, s, 0.75f),
        )
    }
}

fun isDark(settings: AppSettings, systemDark: Boolean): Boolean = when (settings.theme) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK, ThemeMode.OLED -> true
}

/** Tipografía redondeada y amable (Nunito, licencia OFL, empaquetada en res/font). */
// Nunito es una fuente variable: sin indicar el eje de peso sale siempre en su peso por defecto (fino).
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun nunito(w: FontWeight) = Font(R.font.nunito, w, variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(w.weight)))

private val KiplyFont = FontFamily(
    nunito(FontWeight.Normal), nunito(FontWeight.Medium), nunito(FontWeight.SemiBold), nunito(FontWeight.Bold), nunito(FontWeight.ExtraBold),
)

private val KiplyTypography: Typography = Typography().let { b ->
    Typography(
        displayLarge = b.displayLarge.copy(fontFamily = KiplyFont), displayMedium = b.displayMedium.copy(fontFamily = KiplyFont), displaySmall = b.displaySmall.copy(fontFamily = KiplyFont),
        headlineLarge = b.headlineLarge.copy(fontFamily = KiplyFont), headlineMedium = b.headlineMedium.copy(fontFamily = KiplyFont), headlineSmall = b.headlineSmall.copy(fontFamily = KiplyFont),
        titleLarge = b.titleLarge.copy(fontFamily = KiplyFont, fontWeight = FontWeight.Bold), titleMedium = b.titleMedium.copy(fontFamily = KiplyFont, fontWeight = FontWeight.Bold), titleSmall = b.titleSmall.copy(fontFamily = KiplyFont, fontWeight = FontWeight.Bold),
        bodyLarge = b.bodyLarge.copy(fontFamily = KiplyFont, fontWeight = FontWeight.Medium), bodyMedium = b.bodyMedium.copy(fontFamily = KiplyFont, fontWeight = FontWeight.Medium), bodySmall = b.bodySmall.copy(fontFamily = KiplyFont, fontWeight = FontWeight.Medium),
        labelLarge = b.labelLarge.copy(fontFamily = KiplyFont, fontWeight = FontWeight.Bold), labelMedium = b.labelMedium.copy(fontFamily = KiplyFont, fontWeight = FontWeight.SemiBold), labelSmall = b.labelSmall.copy(fontFamily = KiplyFont, fontWeight = FontWeight.SemiBold),
    )
}

private val KiplyShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun KiplyTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = isDark(settings, isSystemInDarkTheme())
    val scheme = remember(settings.accent, dark, settings.theme) { kiplyScheme(settings.accent, dark, settings.theme == ThemeMode.OLED) }
    MaterialTheme(colorScheme = scheme, shapes = KiplyShapes, typography = KiplyTypography, content = content)
}

fun Color.argb(): Int = toArgb()
