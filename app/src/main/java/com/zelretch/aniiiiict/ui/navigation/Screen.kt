package com.zelretch.aniiiiict.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Track : Screen("track", "放送スケジュール", Icons.AutoMirrored.Filled.List)
    object Library : Screen("library", "ライブラリ", Icons.Default.PlayCircleOutline)
    object Search : Screen("search", "さがす", Icons.Default.Search)
    object History : Screen("history", "記録履歴", Icons.Default.History)
    object Stats : Screen("stats", "視聴統計", Icons.Default.BarChart)
    object Settings : Screen("settings", "設定", Icons.Default.Settings)
}
