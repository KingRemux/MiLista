package com.milista.app.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/**
 * Utilidad para formatear y parsear precios con separador de miles (.)
 * y dos decimales (,), aceptando tanto coma como punto al ingresar valores.
 */
object CurrencyFormatter {

    private val symbols = DecimalFormatSymbols(Locale("es", "AR")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private fun createFormatter(): DecimalFormat {
        return DecimalFormat("#,##0.00", symbols).apply {
            isGroupingUsed = true
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }

    /**
     * Formatea un importe numérico a texto legible con símbolo $.
     * Ejemplo: 1234.5 -> "$ 1.234,50"
     */
    fun format(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val prefix = if (safe < 0) "-$ " else "$ "
        return prefix + createFormatter().format(abs(safe))
    }

    /**
     * Formatea un importe compacto para etiquetas de gráficos.
     * Ejemplo: 1500.0 -> "$1,5k" o 450.0 -> "$450"
     */
    fun formatCompact(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite() || amount < 0) 0.0 else amount
        return when {
            safe >= 1_000_000 -> String.format(Locale("es", "AR"), "$%.1fM", safe / 1_000_000.0)
            safe >= 10_000 -> String.format(Locale("es", "AR"), "$%.0fk", safe / 1_000.0)
            safe >= 1_000 -> String.format(Locale("es", "AR"), "$%.1fk", safe / 1_000.0)
            safe == 0.0 -> "$0"
            else -> String.format(Locale("es", "AR"), "$%.0f", safe)
        }
    }

    /**
     * Prepara un precio para mostrarse en un campo de edición sin separadores de miles.
     * Ejemplo: 1234.5 -> "1234,50"
     */
    fun formatForInput(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite() || amount < 0) 0.0 else amount
        return DecimalFormat("0.00", symbols).format(safe)
    }

    /**
     * Convierte un texto ingresado por el usuario a Double.
     * Acepta coma o punto decimal y separadores de miles habituales:
     * - "1234.50" -> 1234.50
     * - "1234,50" -> 1234.50
     * - "1.234,56" -> 1234.56
     * - "1,234.56" -> 1234.56
     * - "1.500" -> 1500.0 (tres dígitos tras un punto en enteros != 0 se interpreta como miles)
     * - "1.5" / "1,5" -> 1.5
     * Devuelve null si el texto es inválido o negativo.
     */
    fun parsePrice(raw: String): Double? {
        val cleaned = raw
            .trim()
            .replace("$", "")
            .replace(" ", "")
            .replace("\u00A0", "")

        if (cleaned.isEmpty()) return null
        if (!cleaned.all { it.isDigit() || it == '.' || it == ',' }) return null

        val hasDot = cleaned.contains('.')
        val hasComma = cleaned.contains(',')

        val normalized = when {
            hasDot && hasComma -> {
                // El separador más a la derecha actúa como decimal
                val lastDot = cleaned.lastIndexOf('.')
                val lastComma = cleaned.lastIndexOf(',')
                if (lastComma > lastDot) {
                    cleaned.replace(".", "").replace(",", ".")
                } else {
                    cleaned.replace(",", "")
                }
            }
            hasComma -> {
                val count = cleaned.count { it == ',' }
                if (count > 1) {
                    // Varias comas: se tratan como separadores de miles
                    cleaned.replace(",", "")
                } else {
                    val parts = cleaned.split(',')
                    if (parts.size != 2) return null
                    if (parts[0].isNotEmpty() && parts[0] != "0" && parts[1].length == 3 && parts[0].length <= 3) {
                        // Caso "1,500" con 3 dígitos exactos: podría ser miles si no hay punto
                        cleaned.replace(",", "")
                    } else {
                        cleaned.replace(",", ".")
                    }
                }
            }
            hasDot -> {
                val count = cleaned.count { it == '.' }
                if (count > 1) {
                    // Varios puntos: se tratan como separadores de miles
                    cleaned.replace(".", "")
                } else {
                    val parts = cleaned.split('.')
                    if (parts.size != 2) return null
                    if (parts[0].isNotEmpty() && parts[0] != "0" && parts[1].length == 3) {
                        // Caso habitual en español: "1.500" -> 1500
                        cleaned.replace(".", "")
                    } else {
                        cleaned
                    }
                }
            }
            else -> cleaned
        }

        val parsed = normalized.toDoubleOrNull() ?: return null
        if (parsed.isNaN() || parsed.isInfinite() || parsed < 0.0) return null
        return parsed
    }

    /**
     * Filtra caracteres permitidos mientras el usuario escribe un precio.
     */
    fun sanitizeInput(raw: String): String {
        return raw.filter { it.isDigit() || it == '.' || it == ',' }
    }
}
