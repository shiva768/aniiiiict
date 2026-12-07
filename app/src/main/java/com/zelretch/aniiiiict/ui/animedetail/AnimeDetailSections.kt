package com.zelretch.aniiiiict.ui.animedetail

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.annict.WorkDetailQuery
import com.annict.WorkSeriesListQuery
import com.annict.type.Media
import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.model.AnimeDetailInfo
import com.zelretch.aniiiiict.ui.common.components.StatusChip
import timber.log.Timber

private const val CARD_ELEVATION = 2
private const val MEDIA_BADGE_RADIUS = 4

@Composable
internal fun AnimeDetailBasicInfo(animeDetailInfo: AnimeDetailInfo, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "基本情報",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            animeDetailInfo.work.mediaText?.let { mediaText ->
                InfoRow(label = "メディア", value = mediaText)
            }

            animeDetailInfo.malInfo?.status?.let { status ->
                InfoRow(label = "放送状況", value = status)
            }

            animeDetailInfo.malInfo?.mediaType?.let { mediaType ->
                InfoRow(label = "種別", value = mediaType)
            }

            animeDetailInfo.malInfo?.broadcast?.let { broadcast ->
                val broadcastText = buildString {
                    broadcast.dayOfTheWeek?.let { append("$it ") }
                    broadcast.time?.let { append(it) }
                }
                if (broadcastText.isNotEmpty()) {
                    InfoRow(label = "放送時間", value = broadcastText)
                }
            }
        }
    }
}

@Composable
internal fun AnimeDetailExternalLinks(animeDetailInfo: AnimeDetailInfo, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val links = listOfNotNull(
        normalizeExternalUrl(animeDetailInfo.officialSiteUrl)?.let { "公式サイト" to it },
        normalizeExternalUrl(animeDetailInfo.wikipediaUrl)?.let { "Wikipedia" to it }
    )

    if (links.isNotEmpty()) {
        Card(
            modifier = modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "外部リンク",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                links.forEach { (label, url) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                                } catch (e: ActivityNotFoundException) {
                                    Timber.w(e, "外部リンクを開けない: $url")
                                    Toast.makeText(context, "開けるアプリが見つかりません", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AnimeDetailPrograms(programs: List<WorkDetailQuery.Node1?>, modifier: Modifier = Modifier) {
    // チャンネル名の重複を排除
    val uniqueChannels = programs
        .filterNotNull()
        .map { it.channel.name }
        .distinct()
        .sorted()

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "配信プラットフォーム",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            uniqueChannels.forEach { channelName ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = channelName,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
internal fun AnimeDetailCasts(casts: List<WorkDetailQuery.Node2?>, modifier: Modifier = Modifier) {
    // 同一声優・同一キャラの重複を排除し、登場順（sortNumber順のAPI応答順）を維持
    val uniqueCasts = casts.filterNotNull().distinctBy { it.id }

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "キャスト",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            uniqueCasts.forEach { cast ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = cast.character.name.ifBlank { "―" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = cast.person.name,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End
                    )
                }
            }
        }
    }
}

@Composable
internal fun AnimeDetailRelatedWorks(
    seriesList: List<WorkSeriesListQuery.Node1?>,
    currentWorkId: String,
    onNavigateToWork: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // シリーズごとに、表示中の作品を除外した作品リストを構築（並び順はクエリの orderBy: SEASON に従う）
    val seriesWithWorks = seriesList.filterNotNull().map { series ->
        val works = series.works?.edges?.mapNotNull { it?.item }
            ?.filter { it.id != currentWorkId }
            .orEmpty()
        series to works
    }.filter { it.second.isNotEmpty() }

    if (seriesWithWorks.isEmpty()) return

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "関連作品",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            seriesWithWorks.forEach { (series, works) ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = series.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )

                    works.forEach { work ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToWork(work.id) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MediaBadge(media = work.media)
                            Text(
                                text = work.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            // 「この作品の過去作を見たか」がその場で分かるよう、自分のステータスを出す
                            work.viewerStatusState?.takeIf { it.isSet() }?.let { status ->
                                StatusChip(status = status)
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun StatusState.isSet(): Boolean = this != StatusState.NO_STATE && this != StatusState.UNKNOWN__

/** 関連作品のメディア種別（映画/TV/OVA/WEB/その他）を表す小さなバッジ。 */
@Composable
private fun MediaBadge(media: Media, modifier: Modifier = Modifier) {
    val label = when (media) {
        Media.MOVIE -> "映画"
        Media.TV -> "TV"
        Media.OVA -> "OVA"
        Media.WEB -> "WEB"
        Media.OTHER, Media.UNKNOWN__ -> "その他"
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        maxLines = 1,
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(MEDIA_BADGE_RADIUS.dp)
            )
            .padding(horizontal = 6.dp, vertical = 1.dp)
    )
}

@Composable
private fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
