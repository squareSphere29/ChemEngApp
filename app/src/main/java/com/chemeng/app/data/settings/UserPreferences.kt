package com.chemeng.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class UserPreferences(private val context: Context) {

    companion object {
        private val KEY_TEMP_CELSIUS = booleanPreferencesKey("temp_celsius")
        private val KEY_TEMP_UNIT = intPreferencesKey("temp_unit")
        private val KEY_SI_UNITS = booleanPreferencesKey("si_units")
        private val KEY_PRECISION = intPreferencesKey("precision")
        private val KEY_USE_SCI_NOTATION = booleanPreferencesKey("use_sci_notation")
        private val KEY_DECIMAL_PLACES = intPreferencesKey("decimal_places")
    }

    val isTempCelsius: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_TEMP_CELSIUS] ?: true
    }

    val tempUnit: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_TEMP_UNIT] ?: 0
    }

    val isSiUnits: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SI_UNITS] ?: true
    }

    val precision: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_PRECISION] ?: 4
    }

    val useScientificNotation: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_USE_SCI_NOTATION] ?: false
    }

    val decimalPlaces: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_DECIMAL_PLACES] ?: 4
    }

    suspend fun setTempCelsius(celsius: Boolean) {
        context.dataStore.edit { it[KEY_TEMP_CELSIUS] = celsius }
    }

    suspend fun setTempUnit(unit: Int) {
        context.dataStore.edit { it[KEY_TEMP_UNIT] = unit }
    }

    suspend fun setSiUnits(si: Boolean) {
        context.dataStore.edit { it[KEY_SI_UNITS] = si }
    }

    suspend fun setPrecision(precision: Int) {
        context.dataStore.edit { it[KEY_PRECISION] = precision }
    }

    suspend fun setUseScientificNotation(enabled: Boolean) {
        context.dataStore.edit { it[KEY_USE_SCI_NOTATION] = enabled }
    }

    suspend fun setDecimalPlaces(places: Int) {
        context.dataStore.edit { it[KEY_DECIMAL_PLACES] = places }
    }
}
