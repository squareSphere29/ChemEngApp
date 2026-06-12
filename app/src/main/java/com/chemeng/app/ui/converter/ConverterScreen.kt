package com.chemeng.app.ui.converter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.settings.UserPreferences
import com.chemeng.app.ui.components.NumberField
import com.chemeng.app.ui.components.SettingsDialog
import com.chemeng.app.ui.components.UnitDropdown
import kotlinx.coroutines.launch

@Composable
fun ConverterScreen(
    viewModel: ConverterViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var showSettings by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs = remember { UserPreferences(context) }
    val sciNotation by prefs.useScientificNotation.collectAsState(initial = false)
    val decPlaces by prefs.decimalPlaces.collectAsState(initial = 4)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Unit Converter",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (showSettings) {
            SettingsDialog(
                useScientificNotation = sciNotation,
                decimalPlaces = decPlaces,
                onUseScientificNotationChange = { scope.launch { prefs.setUseScientificNotation(it) } },
                onDecimalPlacesChange = { scope.launch { prefs.setDecimalPlaces(it) } },
                onDismiss = { showSettings = false }
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            val categoryItems = state.categories.map {
                ConversionUnit(it.name, it.baseUnit, 1.0)
            }
            val selectedCategory = categoryItems.getOrNull(state.selectedCategoryIndex)
            if (selectedCategory != null) {
                UnitDropdown(
                    selected = selectedCategory,
                    units = categoryItems,
                    onSelected = {
                        val idx = categoryItems.indexOf(it)
                        if (idx >= 0) viewModel.selectCategory(idx)
                    },
                    label = "Category"
                )
            }

            Spacer(Modifier.height(12.dp))

            val category = state.categories.getOrNull(state.selectedCategoryIndex)
            if (category != null && state.fromUnit != null && state.toUnit != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NumberField(
                        value = state.inputValue,
                        onValueChange = { viewModel.setInputValue(it) },
                        label = "Value",
                        modifier = Modifier.weight(1f)
                    )
                    UnitDropdown(
                        selected = state.fromUnit!!,
                        units = category.units,
                        onSelected = { viewModel.setFromUnit(it) },
                        label = "From",
                        modifier = Modifier.weight(1f),
                        showSymbol = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(onClick = { viewModel.swapUnits() }) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Swap units",
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NumberField(
                        value = state.result,
                        onValueChange = {},
                        label = "Result",
                        modifier = Modifier.weight(1f),
                        readOnly = true,
                        suffix = state.toUnit?.symbol ?: ""
                    )
                    UnitDropdown(
                        selected = state.toUnit!!,
                        units = category.units,
                        onSelected = { viewModel.setToUnit(it) },
                        label = "To",
                        modifier = Modifier.weight(1f),
                        showSymbol = true
                    )
                }
            }
        }
    }
}
