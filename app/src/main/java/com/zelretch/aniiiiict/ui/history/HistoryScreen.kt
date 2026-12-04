package com.zelretch.aniiiiict.ui.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zelretch.aniiiiict.data.model.Record
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val LOAD_MORE_THRESHOLD = 3
internal val PADDING_HORIZONTAL = 16.dp
private val PADDING_VERTICAL = 8.dp
private const val TEXT_ALPHA = 0.7f
private val PADDING_LARGE = 16.dp

data class HistoryScreenActions(
    val onNavigateBack: () -> Unit,
    val onRetry: () -> Unit,
    val onDeleteRecord: (String) -> Unit,
    val onRefresh: () -> Unit,
    val onLoadNextPage: () -> Unit,
    val onSearchQueryChange: (String) -> Unit,
    val onRecordClick: (Record) -> Unit,
    val onDismissRecordDetail: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(uiState: HistoryUiState, actions: HistoryScreenActions) {
    val listState = rememberLazyListState()
    val shouldLoadNextPage = remember {
        derivedStateOf {
            val lastItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()
            lastItem != null && lastItem.index >= listState.layoutInfo.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }

    LaunchedEffect(shouldLoadNextPage.value) {
        if (shouldLoadNextPage.value && uiState.hasNextPage && !uiState.isLoading) {
            actions.onLoadNextPage()
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = {
                Text(
                    text = "視聴履歴",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            navigationIcon = {
                IconButton(onClick = actions.onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                }
            }
        )
    }) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            HistorySearchBar(uiState.searchQuery, actions.onSearchQueryChange)
            HistoryContent(uiState, listState, actions)
        }
    }

    // Show detail modal when a record is selected
    if (uiState.isDetailModalVisible && uiState.selectedRecord != null) {
        RecordDetailModal(
            record = uiState.selectedRecord,
            onDismiss = actions.onDismissRecordDetail
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryContent(uiState: HistoryUiState, listState: LazyListState, actions: HistoryScreenActions) {
    PullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        isRefreshing = uiState.isLoading,
        onRefresh = actions.onRefresh,
        state = rememberPullToRefreshState()
    ) {
        when {
            uiState.records.isEmpty() &&
                !uiState.isLoading &&
                uiState.error == null &&
                !uiState.hasNextPage
            -> HistoryEmptyState()
            else -> HistoryList(uiState, listState, actions)
        }

        AnimatedVisibility(
            visible = uiState.error != null && uiState.records.isEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            HistoryErrorState(uiState.error, actions.onRetry)
        }
    }
}

@Composable
private fun HistorySearchBar(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PADDING_HORIZONTAL, vertical = PADDING_VERTICAL),
        placeholder = {
            Text(
                text = "作品名・エピソード名で検索",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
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
}

@Composable
private fun HistoryList(uiState: HistoryUiState, listState: LazyListState, actions: HistoryScreenActions) {
    val groups = remember(uiState.records) { groupRecordsByDate(uiState.records) }
    LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
        groups.forEach { group ->
            item(key = "header_${group.label}") {
                DateGroupHeader(label = group.label, count = group.records.size)
            }
            item(key = "group_${group.label}") {
                DateGroupCard(records = group.records, actions = actions)
            }
        }
        if (uiState.hasNextPage) {
            item {
                LoadMoreButton(uiState.isLoading, actions.onLoadNextPage)
            }
        }
    }
}

private data class DateGroup(val label: String, val records: List<Record>)

private fun groupRecordsByDate(records: List<Record>): List<DateGroup> {
    val zone = ZoneId.of("Asia/Tokyo")
    val today = LocalDate.now(zone)
    val yesterday = today.minusDays(1)
    val headerFormatter = DateTimeFormatter.ofPattern("M月d日(E)", Locale.JAPANESE)
    return records
        .groupBy { it.createdAt.withZoneSameInstant(zone).toLocalDate() }
        .toList()
        .sortedByDescending { it.first }
        .map { (date, recs) ->
            val label = when (date) {
                today -> "今日"
                yesterday -> "昨日"
                else -> date.format(headerFormatter)
            }
            DateGroup(label, recs.sortedByDescending { it.createdAt })
        }
}

@Composable
private fun DateGroupHeader(label: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PADDING_HORIZONTAL, vertical = PADDING_VERTICAL),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "${count}件",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LoadMoreButton(isLoading: Boolean, onLoadNextPage: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(PADDING_LARGE),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator()
        } else {
            TextButton(onClick = onLoadNextPage) {
                Text(
                    text = "もっと見る",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun HistoryEmptyState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "視聴履歴がありません",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "下にスワイプして更新",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = TEXT_ALPHA)
            )
        }
    }
}

@Composable
private fun HistoryErrorState(error: String?, onRetry: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(PADDING_LARGE)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = error ?: "エラーが発生しました",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(PADDING_LARGE))
            TextButton(onClick = onRetry) {
                Text(
                    text = "再試行",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
