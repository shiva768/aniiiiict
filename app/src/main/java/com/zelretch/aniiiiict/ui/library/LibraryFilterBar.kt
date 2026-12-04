package com.zelretch.aniiiiict.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.annict.type.SeasonName
import com.annict.type.StatusState
import com.zelretch.aniiiiict.ui.common.components.toJapaneseLabel
import com.zelretch.aniiiiict.ui.track.components.FilterSelectionDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LibraryFilterBar(
    filterState: LibraryFilterState,
    availableMedia: List<String>,
    availableStatuses: List<StatusState>,
    availableYears: List<Int>,
    availableSeasons: List<SeasonName>,
    onSearchQueryChange: (String) -> Unit,
    onMediaFilterChange: (String) -> Unit,
    onStatusFilterChange: (StatusState) -> Unit,
    onYearFilterChange: (Int) -> Unit,
    onSeasonFilterChange: (SeasonName) -> Unit,
    onSortOrderChange: (LibrarySortOrder) -> Unit
) {
    var showStatusDialog by remember { mutableStateOf(false) }
    var showSeasonDialog by remember { mutableStateOf(false) }
    var showYearDialog by remember { mutableStateOf(false) }
    var showMediaDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = filterState.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("タイトル検索", style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "検索") },
                trailingIcon = {
                    if (filterState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = "クリア",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (availableStatuses.isNotEmpty()) {
                    FilterChip(
                        selected = filterState.selectedStatuses.isNotEmpty(),
                        onClick = { showStatusDialog = true },
                        label = { Text("ステータス") },
                        leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) }
                    )
                }
                if (availableSeasons.isNotEmpty()) {
                    FilterChip(
                        selected = filterState.selectedSeasons.isNotEmpty(),
                        onClick = { showSeasonDialog = true },
                        label = { Text("クール") },
                        leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) }
                    )
                }
                if (availableYears.isNotEmpty()) {
                    FilterChip(
                        selected = filterState.selectedYears.isNotEmpty(),
                        onClick = { showYearDialog = true },
                        label = { Text("年") },
                        leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) }
                    )
                }
                if (availableMedia.isNotEmpty()) {
                    FilterChip(
                        selected = filterState.selectedMedia.isNotEmpty(),
                        onClick = { showMediaDialog = true },
                        label = { Text("メディア") },
                        leadingIcon = { Icon(Icons.Default.Movie, contentDescription = null) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("並び順：", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.width(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterState.sortOrder == LibrarySortOrder.SEASON_DESC,
                        onClick = { onSortOrderChange(LibrarySortOrder.SEASON_DESC) },
                        label = { Text("新しい順") }
                    )
                    FilterChip(
                        selected = filterState.sortOrder == LibrarySortOrder.SEASON_ASC,
                        onClick = { onSortOrderChange(LibrarySortOrder.SEASON_ASC) },
                        label = { Text("古い順") }
                    )
                    FilterChip(
                        selected = filterState.sortOrder == LibrarySortOrder.TITLE_ASC,
                        onClick = { onSortOrderChange(LibrarySortOrder.TITLE_ASC) },
                        label = { Text("タイトル順") }
                    )
                }
            }
        }
    }

    if (showStatusDialog) {
        val statusMap = availableStatuses.associateBy { it.toJapaneseLabel() }
        FilterSelectionDialog(
            title = "ステータスを選択",
            items = availableStatuses.map { it.toJapaneseLabel() },
            selectedItems = filterState.selectedStatuses.map { it.toJapaneseLabel() }.toSet(),
            onItemSelected = { label ->
                statusMap[label]?.let { onStatusFilterChange(it) }
            },
            onDismiss = { showStatusDialog = false }
        )
    }
    if (showSeasonDialog) {
        FilterSelectionDialog(
            title = "クールを選択",
            items = availableSeasons.map { it.toJapaneseLabel() },
            selectedItems = filterState.selectedSeasons.map { it.toJapaneseLabel() }.toSet(),
            onItemSelected = { label ->
                availableSeasons.find { it.toJapaneseLabel() == label }?.let { onSeasonFilterChange(it) }
            },
            onDismiss = { showSeasonDialog = false }
        )
    }
    if (showYearDialog) {
        FilterSelectionDialog(
            title = "年を選択",
            items = availableYears.map { "${it}年" },
            selectedItems = filterState.selectedYears.map { "${it}年" }.toSet(),
            onItemSelected = { label ->
                label.removeSuffix("年").toIntOrNull()?.let { onYearFilterChange(it) }
            },
            onDismiss = { showYearDialog = false }
        )
    }
    if (showMediaDialog) {
        FilterSelectionDialog(
            title = "メディアを選択",
            items = availableMedia,
            selectedItems = filterState.selectedMedia,
            onItemSelected = { onMediaFilterChange(it) },
            onDismiss = { showMediaDialog = false }
        )
    }
}

private fun SeasonName.toJapaneseLabel(): String = when (this) {
    SeasonName.SPRING -> "春"
    SeasonName.SUMMER -> "夏"
    SeasonName.AUTUMN -> "秋"
    SeasonName.WINTER -> "冬"
    else -> rawValue
}
