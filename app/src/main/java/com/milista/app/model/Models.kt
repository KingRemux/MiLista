package com.milista.app.model

import androidx.annotation.Keep

/**
 * Modos de tema soportados por la aplicación.
 */
enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro")
}

/**
 * Secciones configurables de la pantalla de inicio.
 */
enum class HomeSection(val id: String, val label: String, val description: String) {
    TOTAL("TOTAL", "Total general", "Tarjeta destacada con el total animado"),
    QUICK_ACTIONS("QUICK_ACTIONS", "Accesos rápidos", "Botones para guardar nota, carpeta e historial"),
    LIST("LIST", "Lista de productos", "Formulario para agregar y lista interactiva"),
    HISTORY("HISTORY", "Resumen historial", "Gráfico rápido de los últimos días");

    companion object {
        val defaultOrder: List<HomeSection> = listOf(TOTAL, QUICK_ACTIONS, LIST, HISTORY)

        fun fromId(id: String): HomeSection? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Tipos de fondo personalizable.
 */
enum class BackgroundType {
    NONE,
    IMAGE,
    GIF,
    VIDEO
}

/**
 * Fuentes del sistema disponibles para elegir sin importar archivos.
 */
enum class SystemFontOption(val id: String, val label: String) {
    DEFAULT("system_default", "Predeterminada"),
    SANS_SERIF("system_sans", "Sans Serif"),
    SERIF("system_serif", "Serif"),
    MONOSPACE("system_mono", "Monospace");

    companion object {
        fun fromId(id: String): SystemFontOption? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Período para agrupar el historial de totales.
 */
enum class HistoryPeriod(val label: String) {
    DAY("Día"),
    WEEK("Semana"),
    MONTH("Mes")
}

/**
 * Ítem editable en la lista activa o dentro de una nota.
 */
data class ShoppingItem(
    val id: Long = 0L,
    val name: String,
    val price: Double,
    val imagePath: String? = null,
    val sortOrder: Int = 0
)

/**
 * Resumen de una nota guardada en la carpeta.
 */
data class NoteSummary(
    val id: Long,
    val title: String,
    val total: Double,
    val itemCount: Int,
    val previewImagePath: String?,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Nota completa con todos sus productos asociados.
 */
data class NoteWithItems(
    val id: Long,
    val title: String,
    val total: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val items: List<ShoppingItem>
)

/**
 * Fuente personalizada importada por el usuario desde un archivo .ttf o .otf.
 */
data class CustomFontInfo(
    val id: Long,
    val name: String,
    val filePath: String,
    val addedAt: Long
)

/**
 * Barra de datos para el gráfico de historial.
 */
data class HistoryBar(
    val label: String,
    val detailLabel: String,
    val total: Double,
    val noteCount: Int
)

/**
 * Preferencias de diseño, tipografía, fondo y pantalla de inicio.
 */
@Keep
data class AppSettings(
    val appTitle: String = "Mi Lista",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColorHex: Long = 0xFF0F766E, // Verde petróleo minimalista
    val textScale: Float = 1.0f,
    val selectedFontId: String = SystemFontOption.DEFAULT.id,
    val backgroundType: BackgroundType = BackgroundType.NONE,
    val backgroundPath: String? = null,
    val backgroundOpacity: Float = 0.25f,
    val backgroundBlur: Float = 0f,
    val backgroundVideoMuted: Boolean = true,
    val homeOrder: List<HomeSection> = HomeSection.defaultOrder,
    val hiddenHomeSections: Set<HomeSection> = emptySet()
)

/**
 * Paleta curada de colores de acento minimalistas.
 */
object AccentPalette {
    data class AccentSwatch(val name: String, val colorHex: Long)

    val presets = listOf(
        AccentSwatch("Esmeralda", 0xFF0F766E),
        AccentSwatch("Índigo", 0xFF4338CA),
        AccentSwatch("Grafito", 0xFF27272A),
        AccentSwatch("Coral", 0xFFE11D48),
        AccentSwatch("Ámbar", 0xFFB45309),
        AccentSwatch("Azul", 0xFF0369A1),
        AccentSwatch("Ciruela", 0xFF7E22CE),
        AccentSwatch("Salvia", 0xFF3F6212)
    )
}
