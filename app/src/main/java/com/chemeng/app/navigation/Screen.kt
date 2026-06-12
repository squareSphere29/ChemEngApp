package com.chemeng.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.Waves
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Converter : Screen("converter", "Converter", Icons.AutoMirrored.Filled.CompareArrows)
    data object Flow : Screen("flow", "Flow", Icons.Default.Waves)
    data object Steam : Screen("steam", "Steam", Icons.Default.Water)

    companion object {
        val tabs = listOf(Converter, Flow, Steam)
    }
}
