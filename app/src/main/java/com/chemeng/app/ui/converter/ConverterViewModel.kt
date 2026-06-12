package com.chemeng.app.ui.converter

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.conversion.UnitCategory
import com.chemeng.app.data.conversion.UnitConverter
import com.chemeng.app.data.settings.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

data class ConverterUiState(
    val categories: List<UnitCategory> = emptyList(),
    val selectedCategoryIndex: Int = 0,
    val fromUnit: ConversionUnit? = null,
    val toUnit: ConversionUnit? = null,
    val inputValue: String = "",
    val result: String = "",
    val precision: Int = 4,
    val useScientificNotation: Boolean = false
)

class ConverterViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(ConverterUiState())
    val state: StateFlow<ConverterUiState> = _state.asStateFlow()

    private val preferences = UserPreferences(application)
    private val json = Json { ignoreUnknownKeys = true }

    init {
        loadCategories()
        viewModelScope.launch {
            preferences.precision.collect { prec ->
                _state.value = _state.value.copy(precision = prec)
                recalculate()
            }
        }
        viewModelScope.launch {
            preferences.useScientificNotation.collect { sci ->
                _state.value = _state.value.copy(useScientificNotation = sci)
                recalculate()
            }
        }
    }

    private fun loadCategories() {
        try {
            val jsonStr = getApplication<Application>().assets.open("units.json")
                .bufferedReader().use { it.readText() }
            val categories: List<UnitCategory> = json.decodeFromString(jsonStr)
            val first = categories.first()
            _state.value = _state.value.copy(
                categories = categories,
                selectedCategoryIndex = 0,
                fromUnit = first.units.firstOrNull(),
                toUnit = first.units.getOrNull(1) ?: first.units.firstOrNull()
            )
        } catch (_: Exception) {}
    }

    fun selectCategory(index: Int) {
        val cat = _state.value.categories.getOrNull(index) ?: return
        _state.value = _state.value.copy(
            selectedCategoryIndex = index,
            fromUnit = cat.units.firstOrNull(),
            toUnit = cat.units.getOrNull(1) ?: cat.units.firstOrNull(),
            result = ""
        )
        recalculate()
    }

    fun setFromUnit(unit: ConversionUnit) {
        _state.value = _state.value.copy(fromUnit = unit)
        recalculate()
    }

    fun setToUnit(unit: ConversionUnit) {
        _state.value = _state.value.copy(toUnit = unit)
        recalculate()
    }

    fun setInputValue(value: String) {
        _state.value = _state.value.copy(inputValue = value)
        recalculate()
    }

    fun swapUnits() {
        val prev = _state.value
        val newInput = if (prev.result.isNotEmpty()) prev.result else prev.inputValue
        _state.value = prev.copy(
            fromUnit = prev.toUnit,
            toUnit = prev.fromUnit,
            inputValue = newInput
        )
        recalculate()
    }

    fun setPrecision(precision: Int) {
        viewModelScope.launch { preferences.setPrecision(precision) }
    }

    private fun recalculate() {
        val s = _state.value
        val from = s.fromUnit ?: return
        val to = s.toUnit ?: return
        val input = s.inputValue.toDoubleOrNull() ?: run {
            _state.value = s.copy(result = "")
            return
        }
        val result = UnitConverter.convert(input, from, to)
        _state.value = s.copy(result = formatResult(result, s.precision, s.useScientificNotation))
    }

    private fun formatResult(value: Double, precision: Int, useSci: Boolean): String {
        val prec = precision.coerceIn(0, 6)
        return if (useSci) "%.${prec}e".format(value)
        else "%.${prec}f".format(value)
    }
}
