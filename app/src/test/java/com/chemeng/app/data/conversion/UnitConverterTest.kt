package com.chemeng.app.data.conversion

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitConverterTest {

    @Test
    fun siToSiNoOffset() {
        val m = ConversionUnit("Meter", "m", 1.0, isSi = true)
        val km = ConversionUnit("Kilometer", "km", 1000.0)
        val result = UnitConverter.convert(500.0, m, km)
        assertEquals(0.5, result, 1e-12)
    }

    @Test
    fun siToImperial() {
        val m = ConversionUnit("Meter", "m", 1.0, isSi = true)
        val ft = ConversionUnit("Foot", "ft", 0.3048)
        val result = UnitConverter.convert(10.0, m, ft)
        assertEquals(32.808398950131235, result, 1e-10)
    }

    @Test
    fun temperatureCelsiusToKelvin() {
        val c = ConversionUnit("Celsius", "°C", 1.0, offset = 273.15)
        val k = ConversionUnit("Kelvin", "K", 1.0, isSi = true)
        val result = UnitConverter.convert(25.0, c, k)
        assertEquals(298.15, result, 1e-12)
    }

    @Test
    fun temperatureKelvinToCelsius() {
        val c = ConversionUnit("Celsius", "°C", 1.0, offset = 273.15)
        val k = ConversionUnit("Kelvin", "K", 1.0, isSi = true)
        val result = UnitConverter.convert(298.15, k, c)
        assertEquals(25.0, result, 1e-12)
    }

    @Test
    fun temperatureCelsiusToFahrenheit() {
        val c = ConversionUnit("Celsius", "°C", 1.0, offset = 273.15)
        val f = ConversionUnit("Fahrenheit", "°F", 0.5555556, offset = 459.67)
        val result = UnitConverter.convert(100.0, c, f)
        assertEquals(212.0, result, 0.01)
    }

    @Test
    fun temperatureFahrenheitToCelsius() {
        val c = ConversionUnit("Celsius", "°C", 1.0, offset = 273.15)
        val f = ConversionUnit("Fahrenheit", "°F", 0.5555556, offset = 459.67)
        val result = UnitConverter.convert(32.0, f, c)
        assertEquals(0.0, result, 0.01)
    }

    @Test
    fun zeroValue() {
        val m = ConversionUnit("Meter", "m", 1.0, isSi = true)
        val km = ConversionUnit("Kilometer", "km", 1000.0)
        val result = UnitConverter.convert(0.0, m, km)
        assertEquals(0.0, result, 1e-12)
    }

    @Test
    fun sameUnit() {
        val m = ConversionUnit("Meter", "m", 1.0, isSi = true)
        val result = UnitConverter.convert(42.0, m, m)
        assertEquals(42.0, result, 1e-12)
    }

    @Test
    fun pressureBarToPsi() {
        val bar = ConversionUnit("Bar", "bar", 100000.0)
        val psi = ConversionUnit("PSI", "psi", 6894.76)
        val result = UnitConverter.convert(1.0, bar, psi)
        assertEquals(14.503774, result, 0.001)
    }

    @Test
    fun volumetricFlowM3sToGpm() {
        val m3s = ConversionUnit("m³/s", "m³/s", 1.0, isSi = true)
        val gpm = ConversionUnit("GPM (US)", "gpm", 6.309e-5)
        val result = UnitConverter.convert(0.001, m3s, gpm)
        assertEquals(15.850, result, 0.01)
    }
}
