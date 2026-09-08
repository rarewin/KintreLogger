package org.tirasweel.kintrelogger.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Daily : Screen("daily", "記録", Icons.Default.FitnessCenter)
    data object Exercises : Screen("exercises", "種目一覧", Icons.AutoMirrored.Filled.List)
}
