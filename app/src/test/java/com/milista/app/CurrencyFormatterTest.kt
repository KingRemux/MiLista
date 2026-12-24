package com.milista.app

import com.milista.app.util.CurrencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas unitarias para verificar el formateo y parseo de precios con coma o punto decimal.
 */
class CurrencyFormatterTest {

    @Test
    fun format_usesThousandsDotAndDecimalComma() {
        assertEquals("$ 0,00", CurrencyFormatter.format(0.0))
        assertEquals("$ 125,50", CurrencyFormatter.format(125.5))
        assertEquals("$ 1.234,56", CurrencyFormatter.format(1234.56))
        assertEquals("$ 1.000.000,90", CurrencyFormatter.format(1_000_000.9))
    }

    @Test
    fun parsePrice_acceptsCommaAndDotDecimals() {
        assertEquals(1234.50, CurrencyFormatter.parsePrice("1234.50")!!, 0.001)
        assertEquals(1234.50, CurrencyFormatter.parsePrice("1234,50")!!, 0.001)
        assertEquals(1.5, CurrencyFormatter.parsePrice("1.5")!!, 0.001)
        assertEquals(1.5, CurrencyFormatter.parsePrice("1,5")!!, 0.001)
        assertEquals(0.5, CurrencyFormatter.parsePrice("0.500")!!, 0.001)
    }

    @Test
    fun parsePrice_handlesThousandsSeparators() {
        assertEquals(1234.56, CurrencyFormatter.parsePrice("1.234,56")!!, 0.001)
        assertEquals(1234.56, CurrencyFormatter.parsePrice("1,234.56")!!, 0.001)
        assertEquals(1500.0, CurrencyFormatter.parsePrice("1.500")!!, 0.001)
        assertEquals(2500000.0, CurrencyFormatter.parsePrice("2.500.000")!!, 0.001)
    }

    @Test
    fun parsePrice_rejectsInvalidInput() {
        assertNull(CurrencyFormatter.parsePrice(""))
        assertNull(CurrencyFormatter.parsePrice("abc"))
        assertNull(CurrencyFormatter.parsePrice("-10"))
    }
}
