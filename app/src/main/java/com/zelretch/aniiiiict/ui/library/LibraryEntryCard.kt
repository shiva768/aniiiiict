package com.zelretch.aniiiiict.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.model.LibraryEntry
import com.zelretch.aniiiiict.data.model.WorkPriority
import com.zelretch.aniiiiict.ui.common.components.episode.InlineUnwatchedEpisodeList
import com.zelretch.aniiiiict.ui.common.components.toJapaneseLabel
import com.zelretch.aniiiiict.ui.common.components.toStatusColor

@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun LibraryEntryCard(
    entry: LibraryEntry,
    isRecording: Boolean,
    onClick: () -> Unit,
    onRecordNextEpisode: () -> Unit,
    onLongClick: () -> Unit = {},
    // null のときは「まとめて」が閉じている
    bulkEpisodes: BulkEpisodesState? = null,
    onToggleBulkRecord: () -> Unit = {},
    onBulkRecordUpTo: (Int) -> Unit = {}
) {
    val statusColor = entry.statusState?.toStatusColor()
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = "優先度を変更"),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // ステータス色レール（5dp）
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(statusColor ?: MaterialTheme.colorScheme.outlineVariant)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LibraryWorkImage(
                        imageUrl = entry.work.image?.imageUrl,
                        workTitle = entry.work.title
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = entry.work.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            entry.statusState?.let { status ->
                                StatusChip(
                                    text = status.toJapaneseLabel(),
                                    color = statusColor ?: status.toStatusColor()
                                )
                            }
                            PriorityChip(priority = entry.priority)
                        }
                        val seasonMeta = buildString {
                            entry.work.seasonYear?.let { append("${it}年") }
                            entry.work.seasonName?.let { append(it.rawValue) }
                            entry.work.media?.let {
                                if (isNotEmpty()) append(" · ")
                                append(it)
                            }
                        }
                        if (seasonMeta.isNotEmpty()) {
                            Text(
                                text = seasonMeta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                LibraryNextEpisodeRow(
                    entry = entry,
                    statusColor = statusColor,
                    isRecording = isRecording,
                    onRecordNextEpisode = onRecordNextEpisode,
                    onToggleBulkRecord = onToggleBulkRecord
                )
                AnimatedVisibility(visible = bulkEpisodes != null) {
                    LibraryBulkEpisodes(
                        state = bulkEpisodes,
                        isRecording = isRecording,
                        onBulkRecordUpTo = onBulkRecordUpTo
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryNextEpisodeRow(
    entry: LibraryEntry,
    statusColor: Color?,
    isRecording: Boolean,
    onRecordNextEpisode: () -> Unit,
    onToggleBulkRecord: () -> Unit
) {
    val episode = entry.nextEpisode
    // 視聴済み（WATCHED）作品はボタンなしの静的表示
    val isWatched = entry.statusState == StatusState.WATCHED
    // 映画等、Annict上にエピソード情報自体が存在しない作品（視聴済みとは別概念）
    val hasNoEpisodeData = entry.work.noEpisodes
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (episode == null && !isWatched && hasNoEpisodeData) {
            Text(
                text = "エピソード情報なし",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (episode == null || isWatched) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = statusColor ?: MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "すべて視聴済み",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val episodeText = buildString {
                episode.numberText?.let { append(it) } ?: episode.number?.let { append("第${it}話") }
                episode.title?.let {
                    if (isNotEmpty()) append("「$it」")
                }
            }
            Text(
                text = "次",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = episodeText,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            // 話のタイトルを削らないよう、Track の「まとめて」と同じアイコンだけのボタンにする
            OutlinedIconButton(
                onClick = onToggleBulkRecord,
                enabled = !isRecording,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(36.dp).testTag("library_bulk_record_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.List,
                    contentDescription = "まとめて記録",
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            FilledTonalButton(
                onClick = onRecordNextEpisode,
                enabled = !isRecording,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "見た", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun LibraryBulkEpisodes(state: BulkEpisodesState?, isRecording: Boolean, onBulkRecordUpTo: (Int) -> Unit) {
    val modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
    when (state) {
        null -> Unit
        BulkEpisodesState.Loading -> Box(
            modifier = modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        }
        is BulkEpisodesState.Error -> Text(
            text = state.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = modifier
        )
        is BulkEpisodesState.Loaded -> if (state.episodes.isEmpty()) {
            Text(
                text = "未視聴のエピソードはありません",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier
            )
        } else {
            InlineUnwatchedEpisodeList(
                episodes = state.episodes,
                isRecording = isRecording,
                onRecordUpTo = onBulkRecordUpTo,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Surface(
        color = color,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.height(22.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Tier を付けたときだけ出す小さな目印（無印は何も出さない） */
@Composable
private fun PriorityChip(priority: WorkPriority) {
    val color = when (priority) {
        WorkPriority.TIER1 -> MaterialTheme.colorScheme.tertiary
        WorkPriority.TIER2 -> MaterialTheme.colorScheme.primary
        WorkPriority.TIER3 -> MaterialTheme.colorScheme.outline
        WorkPriority.NONE -> return
    }
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color),
        modifier = Modifier.height(22.dp).testTag("library_priority_chip")
    ) {
        Text(
            text = priority.toJapaneseLabel(),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun LibraryWorkImage(imageUrl: String?, workTitle: String) {
    Box(
        modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp))
    ) {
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
