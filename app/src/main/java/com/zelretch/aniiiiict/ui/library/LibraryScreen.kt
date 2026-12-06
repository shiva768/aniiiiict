package com.zelretch.aniiiiict.ui.library

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelretch.aniiiiict.data.model.LibraryEntry
import com.zelretch.aniiiiict.data.model.WorkPriority
import com.zelretch.aniiiiict.ui.common.components.CardGrid
import com.zelretch.aniiiiict.ui.common.components.episode.FinaleConfirmDialog
import com.zelretch.aniiiiict.ui.common.components.toJapaneseLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    uiState: LibraryUiState,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit = {}
) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            LibraryTopAppBar(
                isFilterVisible = uiState.isFilterVisible,
                onFilterClick = { viewModel.toggleFilterVisibility() },
                onNavigateBack = onNavigateBack,
                onExportPriorities = { viewModel.showPriorityExport() },
                onScanPriorities = {
                    scanPriorityQr(
                        context = context,
                        onScanned = { viewModel.onPriorityPayloadReceived(it) },
                        onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                    )
                },
                onPastePriorities = {
                    val text = readClipboardText(context)
                    if (text.isNullOrBlank()) {
                        Toast.makeText(context, "クリップボードが空です", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.onPriorityPayloadReceived(text)
                    }
                }
            )
        }
    ) { paddingValues ->
        LibraryScreenContent(
            modifier = Modifier.padding(paddingValues),
            uiState = uiState,
            viewModel = viewModel,
            onNavigateToDetail = onNavigateToDetail
        )
    }
    PriorityTransferDialogs(uiState = uiState, viewModel = viewModel)
    uiState.finaleConfirmation?.let { finale ->
        FinaleConfirmDialog(
            episodeNumber = finale.episodeNumber,
            onConfirm = { viewModel.confirmFinale() },
            onDismiss = { viewModel.dismissFinale() }
        )
    }
}

@Composable
private fun PriorityTransferDialogs(uiState: LibraryUiState, viewModel: LibraryViewModel) {
    val context = LocalContext.current
    when (val transfer = uiState.priorityTransfer) {
        is PriorityTransferState.Export -> PriorityExportDialog(
            state = transfer,
            onShareText = { sharePriorityText(context, transfer.payload) },
            onDismiss = { viewModel.dismissPriorityTransfer() }
        )
        is PriorityTransferState.ConfirmImport -> PriorityImportConfirmDialog(
            state = transfer,
            onConfirm = { viewModel.confirmPriorityImport() },
            onDismiss = { viewModel.dismissPriorityTransfer() }
        )
        null -> Unit
    }
    LaunchedEffect(uiState.priorityTransferMessage) {
        uiState.priorityTransferMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.onPriorityTransferMessageShown()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryTopAppBar(
    isFilterVisible: Boolean,
    onFilterClick: () -> Unit,
    onNavigateBack: () -> Unit,
    onExportPriorities: () -> Unit,
    onScanPriorities: () -> Unit,
    onPastePriorities: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    TopAppBar(
        title = {
            Text(
                text = "ライブラリ",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "戻る"
                )
            }
        },
        actions = {
            IconButton(onClick = onFilterClick) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "フィルター",
                    tint = if (isFilterVisible) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = "メニュー")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    listOf(
                        "優先度を QR で渡す" to onExportPriorities,
                        "QR を読み込む" to onScanPriorities,
                        "クリップボードから読み込む" to onPastePriorities
                    ).forEach { (label, onClick) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                menuExpanded = false
                                onClick()
                            }
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun LibraryScreenContent(
    modifier: Modifier = Modifier,
    uiState: LibraryUiState,
    viewModel: LibraryViewModel,
    onNavigateToDetail: (String) -> Unit = {}
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (uiState.isFilterVisible) {
                LibraryFilterBar(
                    filterState = uiState.filterState,
                    availableMedia = uiState.availableMedia,
                    availableStatuses = uiState.availableStatuses,
                    availableYears = uiState.availableYears,
                    availableSeasons = uiState.availableSeasons,
                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                    onMediaFilterChange = { viewModel.toggleMediaFilter(it) },
                    onStatusFilterChange = { viewModel.toggleStatusFilter(it) },
                    onYearFilterChange = { viewModel.toggleYearFilter(it) },
                    onSeasonFilterChange = { viewModel.toggleSeasonFilter(it) },
                    onSortOrderChange = { viewModel.updateSortOrder(it) }
                )
            }

            when {
                uiState.isSyncing -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("更新中のためしばらくお待ちください")
                    }
                }
                uiState.isLoading && uiState.entries.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("読み込み中...")
                    }
                }
                uiState.error != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.error,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                else -> {
                    LibraryEntryList(
                        uiState = uiState,
                        viewModel = viewModel,
                        onNavigateToDetail = onNavigateToDetail
                    )
                }
            }
        }
    }
}

/**
 * 優先度ごとのセクション（Tier1 → Tier2 → Tier3 → 無印）で一覧を出す。
 * Tier を付けた作品が無いときは見出しを出さず、今までどおりの一覧になる。
 */
@Composable
private fun LibraryEntryList(
    uiState: LibraryUiState,
    viewModel: LibraryViewModel,
    onNavigateToDetail: (String) -> Unit
) {
    var priorityTarget by remember { mutableStateOf<LibraryEntry?>(null) }
    // entries は ViewModel で優先度順に並んでいる
    val sections = uiState.entries.groupBy { it.priority }
    val showHeaders = sections.keys.any { it != WorkPriority.NONE }

    LazyVerticalGrid(
        columns = CardGrid.columns,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        sections.forEach { (priority, entries) ->
            if (showHeaders) {
                item(key = "header_${priority.name}", span = { GridItemSpan(maxLineSpan) }) {
                    LibrarySectionHeader(priority, entries.size)
                }
            }
            items(entries, key = { it.work.id }) { entry ->
                LibraryEntryCard(
                    entry = entry,
                    isRecording = uiState.recordingEntryId == entry.id,
                    onClick = {
                        // 別端末で記録した分を反映するため、その作品だけ Annict から取り直す
                        viewModel.onEntryUpdated(entry.id)
                        onNavigateToDetail(entry.work.id)
                    },
                    onLongClick = { priorityTarget = entry },
                    onRecordNextEpisode = { viewModel.recordNextEpisode(entry) },
                    bulkEpisodes = uiState.bulkEpisodes.takeIf { uiState.bulkRecordEntryId == entry.id },
                    onToggleBulkRecord = { viewModel.toggleBulkRecord(entry) },
                    onBulkRecordUpTo = { index -> viewModel.bulkRecordUpTo(entry, index) }
                )
            }
        }
    }

    priorityTarget?.let { entry ->
        PriorityPickerDialog(
            title = entry.work.title,
            current = entry.priority,
            onSelect = { priority ->
                viewModel.setPriority(entry, priority)
                priorityTarget = null
            },
            onDismiss = { priorityTarget = null }
        )
    }
}

@Composable
private fun LibrarySectionHeader(priority: WorkPriority, count: Int) {
    Text(
        text = "${priority.toJapaneseLabel()}（$count）",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag("library_section_${priority.name}")
    )
}

@Composable
private fun PriorityPickerDialog(
    title: String,
    current: WorkPriority,
    onSelect: (WorkPriority) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                Text(
                    text = "優先度（この端末だけに保存されます）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                WorkPriority.entries.forEach { priority ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(priority) }
                            .padding(vertical = 12.dp)
                            .testTag("priority_option_${priority.name}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(32.dp)) {
                            if (priority == current) {
                                Icon(Icons.Default.Check, contentDescription = "選択中")
                            }
                        }
                        Text(priority.toJapaneseLabel(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("閉じる") }
        }
    )
}
