package com.milista.app.ui.theme

import android.graphics.Typeface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.milista.app.model.AppSettings
import com.milista.app.model.CustomFontInfo
import com.milista.app.model.SystemFontOption
import com.milista.app.model.ThemeMode
import java.io.File

/**
 * Construye el esquema de color claro minimalista usando el color de acento elegido.
 */
private fun buildLightColorScheme(accent: Color): ColorScheme {
    val onAccent = if (accent.luminance() > 0.5f) Color(0xFF18181B) else Color.White
    val container = Color(
        red = accent.red * 0.14f + 0.86f,
        green = accent.green * 0.14f + 0.86f,
        blue = accent.blue * 0.14f + 0.86f,
        alpha = 1f
    )
    return lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = container,
        onPrimaryContainer = Color(0xFF111827),
        secondary = accent.copy(alpha = 0.85f),
        onSecondary = onAccent,
        secondaryContainer = Color(0xFFF1F5F9),
        onSecondaryContainer = Color(0xFF0F172A),
        background = Color(0xFFFAFAFA),
        onBackground = Color(0xFF111827),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF111827),
        surfaceVariant = Color(0xFFF4F4F5),
        onSurfaceVariant = Color(0xFF52525B),
        outline = Color(0xFFE4E4E7),
        outlineVariant = Color(0xFFF1F1F4),
        error = Color(0xFFDC2626),
        onError = Color.White,
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF7F1D1D)
    )
}

/**
 * Construye el esquema de color oscuro minimalista usando el color de acento elegido.
 */
private fun buildDarkColorScheme(accent: Color): ColorScheme {
    // Aclara ligeramente el acento en modo oscuro si es demasiado profundo para garantizar contraste
    val darkAccent = if (accent.luminance() < 0.15f) {
        Color(
            red = (accent.red * 0.55f + 0.45f).coerceIn(0f, 1f),
            green = (accent.green * 0.55f + 0.45f).coerceIn(0f, 1f),
            blue = (accent.blue * 0.55f + 0.45f).coerceIn(0f, 1f),
            alpha = 1f
        )
    } else accent

    val onAccent = if (darkAccent.luminance() > 0.5f) Color(0xFF09090B) else Color.White
    val container = Color(
        red = darkAccent.red * 0.25f + 0.08f,
        green = darkAccent.green * 0.25f + 0.08f,
        blue = darkAccent.blue * 0.25f + 0.08f,
        alpha = 1f
    )
    return darkColorScheme(
        primary = darkAccent,
        onPrimary = onAccent,
        primaryContainer = container,
        onPrimaryContainer = Color(0xFFF4F4F5),
        secondary = darkAccent.copy(alpha = 0.85f),
        onSecondary = onAccent,
        secondaryContainer = Color(0xFF27272A),
        onSecondaryContainer = Color(0xFFE4E4E7),
        background = Color(0xFF09090B),
        onBackground = Color(0xFFF4F4F5),
        surface = Color(0xFF141417),
        onSurface = Color(0xFFF4F4F5),
        surfaceVariant = Color(0xFF1F1F23),
        onSurfaceVariant = Color(0xFFA1A1AA),
        outline = Color(0xFF2E2E35),
        outlineVariant = Color(0xFF222228),
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A),
        errorContainer = Color(0xFF7F1D1D),
        onErrorContainer = Color(0xFFFEE2E2)
    )
}

/**
 * Resuelve el FontFamily activo ya sea una fuente del sistema o un archivo .ttf / .otf importado.
 */
fun resolveFontFamily(selectedFontId: String, customFonts: List<CustomFontInfo>): FontFamily {
    when (SystemFontOption.fromId(selectedFontId)) {
        SystemFontOption.DEFAULT -> return FontFamily.Default
        SystemFontOption.SANS_SERIF -> return FontFamily.SansSerif
        SystemFontOption.SERIF -> return FontFamily.Serif
        SystemFontOption.MONOSPACE -> return FontFamily.Monospace
        null -> Unit
    }

    if (selectedFontId.startsWith("custom_")) {
        val id = selectedFontId.removePrefix("custom_").toLongOrNull()
        val fontInfo = customFonts.firstOrNull { it.id == id }
        if (fontInfo != null) {
            val file = File(fontInfo.filePath)
            if (file.exists()) {
                val typeface = runCatching { Typeface.createFromFile(file) }.getOrNull()
                if (typeface != null) {
                    return FontFamily(typeface)
                }
            }
        }
    }
    return FontFamily.Default
}

/**
 * Genera la escala tipográfica aplicando el factor de tamaño de texto y la fuente elegida.
 */
private fun buildTypography(fontFamily: FontFamily, scale: Float): Typography {
    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (36f * scale).sp,
            lineHeight = (42f * scale).sp,
            letterSpacing = (-0.8).sp
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (30f * scale).sp,
            lineHeight = (36f * scale).sp,
            letterSpacing = (-0.5).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (26f * scale).sp,
            lineHeight = (32f * scale).sp,
            letterSpacing = (-0.3).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (22f * scale).sp,
            lineHeight = (28f * scale).sp
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (19f * scale).sp,
            lineHeight = (25f * scale).sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (16f * scale).sp,
            lineHeight = (22f * scale).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * scale).sp,
            lineHeight = (22f * scale).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * scale).sp,
            lineHeight = (20f * scale).sp
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * scale).sp,
            lineHeight = (18f * scale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * scale).sp,
            lineHeight = (16f * scale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * scale).sp,
            lineHeight = (14f * scale).sp
        )
    )
}

private val MiListaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Devuelve si el tema efectivo actual es oscuro según la preferencia del usuario.
 */
@Composable
fun isAppInDarkTheme(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

/**
 * Tema Material 3 dinámico de Mi Lista con acento, modo oscuro/claro, fuente y escala de texto.
 */
@Composable
fun MiListaTheme(
    settings: AppSettings,
    customFonts: List<CustomFontInfo>,
    content: @Composable () -> Unit
) {
    val darkTheme = isAppInDarkTheme(settings.themeMode)
    val accent = remember(settings.accentColorHex) { Color(settings.accentColorHex) }
    val colorScheme = remember(darkTheme, accent) {
        if (darkTheme) buildDarkColorScheme(accent) else buildLightColorScheme(accent)
    }
    val fontFamily = remember(settings.selectedFontId, customFonts) {
        resolveFontFamily(settings.selectedFontId, customFonts)
    }
    val typography = remember(fontFamily, settings.textScale) {
        buildTypography(fontFamily, settings.textScale)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = MiListaShapes,
        content = content
    )
}
