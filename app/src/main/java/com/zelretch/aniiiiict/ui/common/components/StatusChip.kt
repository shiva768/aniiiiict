package com.zelretch.aniiiiict.ui.common.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.annict.type.StatusState

/** ステータスの色付きバッジ（ライブラリ・放送スケジュールで共通利用） */
@Composable
fun StatusChip(status: StatusState, modifier: Modifier = Modifier) {
    Surface(
        color = status.toStatusColor(),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.height(22.dp)
    ) {
        Text(
            text = status.toJapaneseLabel(),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
