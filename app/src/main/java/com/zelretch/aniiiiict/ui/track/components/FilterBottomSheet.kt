package com.zelretch.aniiiiict.ui.track.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.annict.type.StatusState
import com.zelretch.aniiiiict.domain.filter.FilterState
import com.zelretch.aniiiiict.domain.filter.SortOrder
import com.zelretch.aniiiiict.ui.common.components.toJapaneseLabel
import kotlinx.coroutines.launch

private const val YEAR_COLLAPSE_AFTER = 4
private const val CHANNEL_COLLAPSE_AFTER = 6

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

/**
 * 適用中フィルターの数（検索クエリは別表示なので含めない）。AppBarのバッジに使う。
 */
fun FilterState.appliedCount(): Int =
    selectedMedia.size + selectedSeason.size + selectedYear.size + selectedChannel.size + selectedStatus.size

/**
 * フィルターを1枚に集約したボトムシート。チップはドラフトを編集し、
 * 「N件を表示」で結果数を事前提示してから適用する。
 * キーワード検索は入力中に一覧へ反映したいので、シートではなく一覧上部の [TrackSearchBar] で行う。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
    filterState: FilterState,
    filterOptions: FilterOptions,
    previewCount: (FilterState) -> Int,
    onApply: (FilterState) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(filterState) }

    // ボタンでの明示的な適用時もスワイプ/スクリムタップと同じくhideアニメーションを待ってから閉じる
    fun applyAndClose() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onApply(draft) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (filterOptions.media.isNotEmpty()) {
                ChipSection(
                    title = "メディア",
                    values = filterOptions.media,
                    selected = draft.selectedMedia,
                    label = { it },
                    onToggle = { draft = draft.copy(selectedMedia = draft.selectedMedia.toggle(it)) }
                )
            }
            if (filterOptions.seasons.isNotEmpty()) {
                ChipSection(
                    title = "シーズン",
                    values = filterOptions.seasons,
                    selected = draft.selectedSeason,
                    label = { it.name },
                    onToggle = {
                        draft =
                            draft.copy(selectedSeason = draft.selectedSeason.toggle(it))
                    }
                )
            }
            if (filterOptions.years.isNotEmpty()) {
                // 新しい順＋直近のみ表示、選択中は常に表示
                ChipSection(
                    title = "年",
                    values = filterOptions.years.sortedDescending(),
                    selected = draft.selectedYear,
                    label = { "${it}年" },
                    collapseAfter = YEAR_COLLAPSE_AFTER,
                    onToggle = { draft = draft.copy(selectedYear = draft.selectedYear.toggle(it)) }
                )
            }
            if (filterOptions.channels.isNotEmpty()) {
                ChipSection(
                    title = "チャンネル",
                    values = filterOptions.channels,
                    selected = draft.selectedChannel,
                    label = { it },
                    collapseAfter = CHANNEL_COLLAPSE_AFTER,
                    onToggle = { draft = draft.copy(selectedChannel = draft.selectedChannel.toggle(it)) }
                )
            }
            ChipSection(
                title = "ステータス",
                values = listOf(StatusState.WATCHING, StatusState.WANNA_WATCH),
                selected = draft.selectedStatus,
                label = { it.toJapaneseLabel() },
                onToggle = { draft = draft.copy(selectedStatus = draft.selectedStatus.toggle(it)) }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { draft = draft.copy(showOnlyAired = !draft.showOnlyAired) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "放送済のみ表示", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(
                    checked = draft.showOnlyAired,
                    onCheckedChange = { draft = draft.copy(showOnlyAired = it) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = "並び順", style = MaterialTheme.typography.bodyMedium)
                FilterChip(
                    selected = draft.sortOrder == SortOrder.START_TIME_ASC,
                    onClick = { draft = draft.copy(sortOrder = SortOrder.START_TIME_ASC) },
                    label = { Text("昇順") }
                )
                FilterChip(
                    selected = draft.sortOrder == SortOrder.START_TIME_DESC,
                    onClick = { draft = draft.copy(sortOrder = SortOrder.START_TIME_DESC) },
                    label = { Text("降順") }
                )
            }

            Button(
                onClick = ::applyAndClose,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Text("${previewCount(draft)}件を表示")
            }
        }
    }
}

/**
 * 非使用時はゼロ占有。使用中のみリスト上部に1行：選択値チップ。
 * チップタップでシート再開。検索キーワードは [TrackSearchBar] に出るのでここには出さない。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSummaryRow(filterState: FilterState, onOpenSheet: () -> Unit) {
    if (!filterState.hasActiveNonSearchFilters()) return

    val valueLabels = buildList {
        filterState.selectedStatus.forEach { add(it.toJapaneseLabel()) }
        filterState.selectedMedia.forEach { add(it) }
        filterState.selectedSeason.forEach { add(it.name) }
        filterState.selectedYear.sortedDescending().forEach { add("${it}年") }
        filterState.selectedChannel.forEach { add(it) }
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        valueLabels.forEach { label ->
            SuggestionChip(onClick = onOpenSheet, label = { Text(label) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipSection(
    title: String,
    values: List<T>,
    selected: Set<T>,
    label: (T) -> String,
    onToggle: (T) -> Unit,
    collapseAfter: Int = Int.MAX_VALUE
) {
    var expanded by remember { mutableStateOf(false) }
    // 折りたたみ中でも選択済みの値は必ず表示する
    val visible = if (expanded || values.size <= collapseAfter) {
        values
    } else {
        (values.take(collapseAfter) + values.filter { it in selected }).distinct()
    }
    val hiddenCount = values.size - visible.size

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            visible.forEach { value ->
                FilterChip(
                    selected = value in selected,
                    onClick = { onToggle(value) },
                    label = { Text(label(value)) }
                )
            }
            if (hiddenCount > 0) {
                SuggestionChip(
                    onClick = { expanded = true },
                    label = { Text("+$hiddenCount すべて表示") }
                )
            }
        }
    }
}
