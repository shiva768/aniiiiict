package com.zelretch.aniiiiict.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.annict.type.SeasonName
import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.domain.season.AnimeSeason
import com.zelretch.aniiiiict.ui.common.components.toJapaneseLabel
import com.zelretch.aniiiiict.ui.common.components.toStatusColor

data class SearchScreenActions(
    val onNavigateBack: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val onPreviousSeason: () -> Unit,
    val onNextSeason: () -> Unit,
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit,
    val onWorkClick: (String) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(uiState: SearchUiState, actions: SearchScreenActions) {
    Scaffold(topBar = {
        TopAppBar(
            title = {
                Text(text = "さがす", style = MaterialTheme.typography.headlineSmall)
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
            SearchQueryField(query = uiState.query, onQueryChange = actions.onQueryChange)
            if (uiState.isTitleSearch) {
                Text(
                    text = "Annict 全体から探しています",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            } else {
                SeasonSwitcher(
                    season = uiState.season,
                    onPrevious = actions.onPreviousSeason,
                    onNext = actions.onNextSeason
                )
            }
            if (uiState.isLoading && uiState.works.isNotEmpty()) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            SearchContent(uiState = uiState, actions = actions)
        }
    }
}

@Composable
private fun SearchQueryField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("search_query_field"),
        placeholder = {
            Text(text = "作品名で探す", style = MaterialTheme.typography.bodyMedium)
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
private fun SeasonSwitcher(season: AnimeSeason, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "前のシーズン")
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = season.toDisplayLabel(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("search_season_label")
            )
            Text(
                text = "見ている人が多い順",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "次のシーズン")
        }
    }
}

@Composable
private fun SearchContent(uiState: SearchUiState, actions: SearchScreenActions) {
    when {
        uiState.works.isEmpty() && uiState.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        uiState.works.isEmpty() && uiState.error != null -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = uiState.error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = actions.onRetry) { Text("再試行") }
            }
        }
        uiState.works.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "見つかりませんでした",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        else -> SearchResultList(uiState = uiState, actions = actions)
    }
}

@Composable
private fun SearchResultList(uiState: SearchUiState, actions: SearchScreenActions) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(uiState.works, key = { it.id }) { work ->
            SearchWorkCard(work = work, onClick = { actions.onWorkClick(work.id) })
        }
        if (uiState.hasNextPage || uiState.error != null) {
            item(key = "load_more") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (uiState.isLoadingMore) {
                        CircularProgressIndicator(modifier = Modifier.padding(8.dp))
                    } else {
                        TextButton(onClick = actions.onLoadMore) {
                            Text(if (uiState.error != null) "読み込みに失敗しました。もう一度" else "もっと見る")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchWorkCard(work: Work, onClick: () -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("search_work_${work.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchWorkImage(imageUrl = work.image?.imageUrl, workTitle = work.title)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = work.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildWorkMeta(work)
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val status = work.viewerStatusState
                if (status != StatusState.NO_STATE && status != StatusState.UNKNOWN__) {
                    Text(
                        text = status.toJapaneseLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = status.toStatusColor()
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchWorkImage(imageUrl: String?, workTitle: String) {
    Box(modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))) {
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = workTitle,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun buildWorkMeta(work: Work): String = buildString {
    AnimeSeason.of(work.seasonYear, work.seasonName)?.let { append(it.toDisplayLabel()) }
    work.media?.let {
        if (isNotEmpty()) append(" · ")
        append(it)
    }
}

/** 例: 2026年秋 */
internal fun AnimeSeason.toDisplayLabel(): String {
    val label = when (name) {
        SeasonName.WINTER -> "冬"
        SeasonName.SPRING -> "春"
        SeasonName.SUMMER -> "夏"
        SeasonName.AUTUMN -> "秋"
        else -> ""
    }
    return "${year}年$label"
}
