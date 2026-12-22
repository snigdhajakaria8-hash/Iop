package com.example.ui.converter

import androidx.lifecycle.ViewModel
import com.example.domain.ExpressionEvaluator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class UnitCategory(val label: String) {
    LENGTH("Length"),
    WEIGHT("Weight"),
    TEMPERATURE("Temperature"),
    VOLUME("Volume"),
    AREA("Area"),
    SPEED("Speed"),
    TIME("Time"),
    DATA("Data")
}

data class MeasureUnit(
    val id: String,
    val name: String,
    val symbol: String,
    val category: UnitCategory,
    val factorToBase: Double = 1.0
)

data class PopularConversion(
    val unit: MeasureUnit,
    val formattedValue: String
)

data class UnitConverterUiState(
    val category: UnitCategory = UnitCategory.LENGTH,
    val inputValue: String = "",
    val fromUnit: MeasureUnit = UnitCatalog.defaultFrom(UnitCategory.LENGTH),
    val toUnit: MeasureUnit = UnitCatalog.defaultTo(UnitCategory.LENGTH),
    val convertedFormatted: String = "0",
    val popularConversions: List<PopularConversion> = emptyList()
)

object UnitCatalog {
    val allUnits: List<MeasureUnit> = listOf(
        // Length (base: Meter)
        MeasureUnit("km", "Kilometer", "km", UnitCategory.LENGTH, 1000.0),
        MeasureUnit("mi", "Miles", "mi", UnitCategory.LENGTH, 1609.344),
        MeasureUnit("m", "Meter", "m", UnitCategory.LENGTH, 1.0),
        MeasureUnit("cm", "Centimeter", "cm", UnitCategory.LENGTH, 0.01),
        MeasureUnit("mm", "Millimeter", "mm", UnitCategory.LENGTH, 0.001),
        MeasureUnit("yd", "Yard", "yd", UnitCategory.LENGTH, 0.9144),
        MeasureUnit("ft", "Foot", "ft", UnitCategory.LENGTH, 0.3048),
        MeasureUnit("in", "Inch", "in", UnitCategory.LENGTH, 0.0254),

        // Weight (base: Kilogram)
        MeasureUnit("kg", "Kilogram", "kg", UnitCategory.WEIGHT, 1.0),
        MeasureUnit("lb", "Pound", "lb", UnitCategory.WEIGHT, 0.45359237),
        MeasureUnit("g", "Gram", "g", UnitCategory.WEIGHT, 0.001),
        MeasureUnit("mg", "Milligram", "mg", UnitCategory.WEIGHT, 0.000001),
        MeasureUnit("oz", "Ounce", "oz", UnitCategory.WEIGHT, 0.028349523125),
        MeasureUnit("t", "Metric Ton", "t", UnitCategory.WEIGHT, 1000.0),

        // Temperature
        MeasureUnit("c", "Celsius", "°C", UnitCategory.TEMPERATURE),
        MeasureUnit("f", "Fahrenheit", "°F", UnitCategory.TEMPERATURE),
        MeasureUnit("k", "Kelvin", "K", UnitCategory.TEMPERATURE),

        // Volume (base: Liter)
        MeasureUnit("l", "Liter", "L", UnitCategory.VOLUME, 1.0),
        MeasureUnit("gal", "Gallon (US)", "gal", UnitCategory.VOLUME, 3.785411784),
        MeasureUnit("ml", "Milliliter", "mL", UnitCategory.VOLUME, 0.001),
        MeasureUnit("qt", "Quart (US)", "qt", UnitCategory.VOLUME, 0.946352946),
        MeasureUnit("pt", "Pint (US)", "pt", UnitCategory.VOLUME, 0.473176473),
        MeasureUnit("cup", "Cup (US)", "cup", UnitCategory.VOLUME, 0.2365882365),
        MeasureUnit("floz", "Fluid Ounce", "fl oz", UnitCategory.VOLUME, 0.0295735296),
        MeasureUnit("m3", "Cubic Meter", "m³", UnitCategory.VOLUME, 1000.0),

        // Area (base: Square Meter)
        MeasureUnit("m2", "Square Meter", "m²", UnitCategory.AREA, 1.0),
        MeasureUnit("km2", "Square Kilometer", "km²", UnitCategory.AREA, 1_000_000.0),
        MeasureUnit("ft2", "Square Foot", "ft²", UnitCategory.AREA, 0.09290304),
        MeasureUnit("yd2", "Square Yard", "yd²", UnitCategory.AREA, 0.83612736),
        MeasureUnit("acre", "Acre", "ac", UnitCategory.AREA, 4046.8564224),
        MeasureUnit("ha", "Hectare", "ha", UnitCategory.AREA, 10000.0),

        // Speed (base: m/s)
        MeasureUnit("kmh", "km/h", "km/h", UnitCategory.SPEED, 1.0 / 3.6),
        MeasureUnit("mph", "mph", "mph", UnitCategory.SPEED, 0.44704),
        MeasureUnit("ms", "m/s", "m/s", UnitCategory.SPEED, 1.0),
        MeasureUnit("kn", "Knot", "kn", UnitCategory.SPEED, 0.514444444),

        // Time (base: Second)
        MeasureUnit("min", "Minute", "min", UnitCategory.TIME, 60.0),
        MeasureUnit("hr", "Hour", "hr", UnitCategory.TIME, 3600.0),
        MeasureUnit("sec", "Second", "s", UnitCategory.TIME, 1.0),
        MeasureUnit("day", "Day", "d", UnitCategory.TIME, 86400.0),
        MeasureUnit("wk", "Week", "wk", UnitCategory.TIME, 604800.0),

        // Data (base: Megabyte, decimal SI)
        MeasureUnit("gb", "Gigabyte", "GB", UnitCategory.DATA, 1000.0),
        MeasureUnit("mb", "Megabyte", "MB", UnitCategory.DATA, 1.0),
        MeasureUnit("kb", "Kilobyte", "KB", UnitCategory.DATA, 0.001),
        MeasureUnit("tb", "Terabyte", "TB", UnitCategory.DATA, 1_000_000.0),
        MeasureUnit("b", "Byte", "B", UnitCategory.DATA, 0.000001)
    )

    fun unitsFor(category: UnitCategory): List<MeasureUnit> = allUnits.filter { it.category == category }

    fun defaultFrom(category: UnitCategory): MeasureUnit = unitsFor(category)[0]

    fun defaultTo(category: UnitCategory): MeasureUnit = unitsFor(category)[1]

    fun convert(value: Double, from: MeasureUnit, to: MeasureUnit): Double {
        if (from.id == to.id) return value
        if (from.category == UnitCategory.TEMPERATURE) {
            val celsius = when (from.id) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> value
            }
            return when (to.id) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> celsius
            }
        }
        val baseValue = value * from.factorToBase
        return baseValue / to.factorToBase
    }
}

class UnitConverterViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(recalculate(UnitConverterUiState()))
    val uiState: StateFlow<UnitConverterUiState> = _uiState.asStateFlow()

    fun selectCategory(category: UnitCategory) {
        _uiState.update {
            recalculate(
                it.copy(
                    category = category,
                    fromUnit = UnitCatalog.defaultFrom(category),
                    toUnit = UnitCatalog.defaultTo(category)
                )
            )
        }
    }

    fun onInputChanged(input: String) {
        val filtered = input.filter { it.isDigit() || it == '.' || it == '-' }
        if (filtered.count { it == '.' } <= 1 && filtered.length <= 14) {
            _uiState.update { recalculate(it.copy(inputValue = filtered)) }
        }
    }

    fun selectFromUnit(unit: MeasureUnit) {
        _uiState.update { recalculate(it.copy(fromUnit = unit)) }
    }

    fun selectToUnit(unit: MeasureUnit) {
        _uiState.update { recalculate(it.copy(toUnit = unit)) }
    }

    fun swapUnits() {
        _uiState.update {
            recalculate(it.copy(fromUnit = it.toUnit, toUnit = it.fromUnit))
        }
    }

    private fun recalculate(state: UnitConverterUiState): UnitConverterUiState {
        val num = if (state.inputValue.isEmpty()) 0.0 else state.inputValue.toDoubleOrNull()
        if (num == null) {
            val emptyPopular = UnitCatalog.unitsFor(state.category)
                .filter { it.id != state.fromUnit.id }
                .map { PopularConversion(it, "—") }
            return state.copy(convertedFormatted = "0", popularConversions = emptyPopular)
        }

        val converted = UnitCatalog.convert(num, state.fromUnit, state.toUnit)
        val popular = UnitCatalog.unitsFor(state.category)
            .filter { it.id != state.fromUnit.id }
            .map { unit ->
                val v = UnitCatalog.convert(num, state.fromUnit, unit)
                PopularConversion(unit, ExpressionEvaluator.formatNumber(v))
            }

        return state.copy(
            convertedFormatted = ExpressionEvaluator.formatNumber(converted),
            popularConversions = popular
        )
    }
}
