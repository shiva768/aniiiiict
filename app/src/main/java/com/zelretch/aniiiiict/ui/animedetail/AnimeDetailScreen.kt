package com.zelretch.aniiiiict.ui.animedetail

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.model.AnimeDetailInfo
import com.zelretch.aniiiiict.data.model.ProgramWithWork
import com.zelretch.aniiiiict.data.model.WorkPriority
import com.zelretch.aniiiiict.ui.base.UiState
import com.zelretch.aniiiiict.ui.common.components.WorkCoverImage
import com.zelretch.aniiiiict.ui.common.components.toJapaneseLabel
import com.zelretch.aniiiiict.ui.common.components.toStatusColor

private const val IMAGE_SIZE = 120

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimeDetailScreen(
    workId: String,
    programWithWork: ProgramWithWork? = null,
    onNavigateBack: () -> Unit,
    onNavigateToWork: (String) -> Unit = {},
    viewModel: AnimeDetailViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel<AnimeDetailViewModel>()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(workId) {
        if (programWithWork != null) {
            viewModel.loadAnimeDetail(programWithWork)
        } else {
            viewModel.loadAnimeDetailById(workId)
        }
    }

    val title = when (val state = uiState) {
        is UiState.Success -> state.data.animeDetailInfo.work.title
        else -> programWithWork?.work?.title ?: ""
    }

    Scaffold(
        topBar = {
            AnimeDetailTopAppBar(
                title = title,
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("loading_indicator"),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                is UiState.Success -> {
                    AnimeDetailContent(
                        animeDetailInfo = state.data.animeDetailInfo,
                        selectedStatus = state.data.selectedStatus,
                        isStatusChanging = state.data.isStatusChanging,
                        statusChangeError = state.data.statusChangeError,
                        onStatusChange = viewModel::changeStatus,
                        priority = state.data.priority,
                        onPriorityChange = viewModel::changePriority,
                        onNavigateToWork = onNavigateToWork,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimeDetailContent(
    animeDetailInfo: AnimeDetailInfo,
    selectedStatus: StatusState?,
    isStatusChanging: Boolean,
    statusChangeError: String?,
    onStatusChange: (StatusState) -> Unit,
    priority: WorkPriority,
    onPriorityChange: (WorkPriority) -> Unit,
    onNavigateToWork: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AnimeDetailHeader(
            animeDetailInfo = animeDetailInfo,
            selectedStatus = selectedStatus,
            isStatusChanging = isStatusChanging,
            statusChangeError = statusChangeError,
            onStatusChange = onStatusChange,
            priority = priority,
            onPriorityChange = onPriorityChange
        )

        AnimeDetailBasicInfo(animeDetailInfo = animeDetailInfo)

        animeDetailInfo.casts?.let { casts ->
            if (casts.isNotEmpty()) {
                AnimeDetailCasts(casts = casts)
            }
        }

        AnimeDetailExternalLinks(animeDetailInfo = animeDetailInfo)

        animeDetailInfo.programs?.let { programs ->
            if (programs.isNotEmpty()) {
                AnimeDetailPrograms(programs = programs)
            }
        }

        animeDetailInfo.seriesList?.let { seriesList ->
            if (seriesList.isNotEmpty()) {
                AnimeDetailRelatedWorks(
                    seriesList = seriesList,
                    currentWorkId = animeDetailInfo.work.id,
                    onNavigateToWork = onNavigateToWork
                )
            }
        }
    }
}

@Composable
private fun AnimeDetailHeader(
    animeDetailInfo: AnimeDetailInfo,
    selectedStatus: StatusState?,
    isStatusChanging: Boolean,
    statusChangeError: String?,
    onStatusChange: (StatusState) -> Unit,
    priority: WorkPriority,
    onPriorityChange: (WorkPriority) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 画像
            WorkCoverImage(
                imageUrl = animeDetailInfo.imageUrl,
                contentDescription = animeDetailInfo.work.title,
                size = IMAGE_SIZE.dp,
                shape = RectangleShape
            )

            // 基本情報
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = animeDetailInfo.work.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                animeDetailInfo.work.seasonNameText?.let { seasonText ->
                    Text(
                        text = seasonText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Text(
                    text = animeDetailInfo.episodeCount?.let { "全${it}話" } ?: "話数不明",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // ステータス変更（色付きFilterChipの横並び1タップ切替）
        StatusChipRow(
            selectedStatus = selectedStatus,
            isChanging = isStatusChanging,
            onStatusChange = onStatusChange
        )

        // 優先度（端末内のみ・Annict には送らない）
        PriorityChipRow(
            selectedPriority = priority,
            onPriorityChange = onPriorityChange
        )

        statusChangeError?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StatusChipRow(
    selectedStatus: StatusState?,
    isChanging: Boolean,
    onStatusChange: (StatusState) -> Unit,
    modifier: Modifier = Modifier
) {
    val statuses = listOf(
        StatusState.WATCHING,
        StatusState.WANNA_WATCH,
        StatusState.WATCHED,
        StatusState.ON_HOLD,
        StatusState.STOP_WATCHING
    )
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        statuses.forEach { status ->
            val selected = selectedStatus == status
            FilterChip(
                selected = selected,
                enabled = !isChanging,
                onClick = { if (status != selectedStatus) onStatusChange(status) },
                label = { Text(status.toJapaneseLabel()) },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    null
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = status.toStatusColor(),
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriorityChipRow(
    selectedPriority: WorkPriority,
    onPriorityChange: (WorkPriority) -> Unit,
    modifier: Modifier = Modifier
) {
    // 折り返さず1行に並べ、入りきらない画面では横スクロールで届くようにする
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "優先度",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        WorkPriority.entries.forEach { priority ->
            val selected = selectedPriority == priority
            FilterChip(
                selected = selected,
                onClick = { if (priority != selectedPriority) onPriorityChange(priority) },
                label = { Text(priority.toJapaneseLabel()) },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier.testTag("priority_chip_${priority.name}")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnimeDetailTopAppBar(title: String, onNavigateBack: () -> Unit) {
    TopAppBar(
        title = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}
