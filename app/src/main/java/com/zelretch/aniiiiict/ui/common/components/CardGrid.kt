package com.zelretch.aniiiiict.ui.common.components

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.dp

/**
 * カード一覧の列の決め方。
 * 1列の最小幅を決めておき、横幅に収まるだけ列を増やす。
 * スマホ（幅 720dp 未満）では1列のまま、タブレットでは縦向きで2列、横向きで3列ほどになる。
 */
object CardGrid {
    private val MIN_COLUMN_WIDTH = 360.dp

    val columns: GridCells = GridCells.Adaptive(minSize = MIN_COLUMN_WIDTH)
}
