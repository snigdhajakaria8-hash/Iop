package com.example

import com.example.data.repository.WorldCurrencies
import com.example.domain.EvalResult
import com.example.domain.ExpressionEvaluator
import com.example.ui.converter.UnitCatalog
import com.example.ui.converter.UnitCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun world_countries_and_flags_are_mapped() {
        val countries = WorldCurrencies.allCountries
        assertTrue(countries.size >= 195)
        assertTrue(countries.all { it.flagEmoji.isNotBlank() && it.currencyCode.length == 3 })
        assertEquals("🇺🇸", WorldCurrencies.flagForCurrency("USD"))
        assertEquals("🇪🇺", WorldCurrencies.flagForCurrency("EUR"))
        assertEquals("🇧🇩", WorldCurrencies.flagForCurrency("BDT"))
        assertEquals("🇵🇰", WorldCurrencies.flagForCurrency("PKR"))
        assertEquals("🇸🇦", WorldCurrencies.flagForCurrency("SAR"))
        assertEquals("🇯🇵", WorldCurrencies.flagForCurrency("JPY"))
        assertEquals("🇮🇳", WorldCurrencies.flagForCurrency("INR"))
        assertEquals("🇧🇷", WorldCurrencies.flagForCurrency("BRL"))
    }

    @Test
    fun arithmetic_precedence_and_formatting() {
        val r1 = ExpressionEvaluator.evaluate("125 × 8") as EvalResult.Success
        assertEquals("1,000", r1.formatted)

        val r2 = ExpressionEvaluator.evaluate("2 + 3 × 4") as EvalResult.Success
        assertEquals("14", r2.formatted)

        val r3 = ExpressionEvaluator.evaluate("(2 + 3) × 4") as EvalResult.Success
        assertEquals("20", r3.formatted)
    }

    @Test
    fun scientific_and_inverse_functions() {
        val sin30 = ExpressionEvaluator.evaluate("sin(30)", isDegreeMode = true) as EvalResult.Success
        assertEquals("0.5", sin30.formatted)

        val asinHalf = ExpressionEvaluator.evaluate("sin⁻¹(0.5)", isDegreeMode = true) as EvalResult.Success
        assertEquals("30", asinHalf.formatted)

        val cbrt27 = ExpressionEvaluator.evaluate("³√27") as EvalResult.Success
        assertEquals("3", cbrt27.formatted)

        val cube = ExpressionEvaluator.evaluate("4³") as EvalResult.Success
        assertEquals("64", cube.formatted)

        val absVal = ExpressionEvaluator.evaluate("abs(-42)") as EvalResult.Success
        assertEquals("42", absVal.formatted)

        val precision2 = ExpressionEvaluator.evaluate("1 ÷ 3", precision = 2) as EvalResult.Success
        assertEquals("0.33", precision2.formatted)
    }

    @Test
    fun division_by_zero_returns_error() {
        val err = ExpressionEvaluator.evaluate("10 ÷ 0")
        assertTrue(err is EvalResult.Error)
    }

    @Test
    fun unit_converter_accuracy() {
        val km = UnitCatalog.unitsFor(UnitCategory.LENGTH).first { it.id == "km" }
        val mi = UnitCatalog.unitsFor(UnitCategory.LENGTH).first { it.id == "mi" }
        assertEquals(0.621371, UnitCatalog.convert(1.0, km, mi), 0.0001)

        val c = UnitCatalog.unitsFor(UnitCategory.TEMPERATURE).first { it.id == "c" }
        val f = UnitCatalog.unitsFor(UnitCategory.TEMPERATURE).first { it.id == "f" }
        assertEquals(212.0, UnitCatalog.convert(100.0, c, f), 0.0001)

        val gb = UnitCatalog.unitsFor(UnitCategory.DATA).first { it.id == "gb" }
        val mb = UnitCatalog.unitsFor(UnitCategory.DATA).first { it.id == "mb" }
        assertEquals(1000.0, UnitCatalog.convert(1.0, gb, mb), 0.0001)

        val kmh = UnitCatalog.unitsFor(UnitCategory.SPEED).first { it.id == "kmh" }
        val ms = UnitCatalog.unitsFor(UnitCategory.SPEED).first { it.id == "ms" }
        assertEquals(10.0, UnitCatalog.convert(36.0, kmh, ms), 0.0001)
    }
}
