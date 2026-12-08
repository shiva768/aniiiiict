package com.zelretch.aniiiiict.ui.stats

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zelretch.aniiiiict.domain.stats.WatchCount
import com.zelretch.aniiiiict.domain.stats.YearCount
import java.util.Locale

private val CHART_HEIGHT = 168.dp
private val BAR_MAX_HEIGHT = 140.dp
private val YEAR_BAR_WIDTH = 52.dp
private const val BAR_WIDTH_FRACTION = 0.7f
private const val UNSELECTED_BAR_ALPHA = 0.35f

private fun formatCount(count: Int): String = String.format(Locale.JAPAN, "%,d", count)

private fun WatchCount.valueFor(metric: StatsMetric): Int = when (metric) {
    StatsMetric.EPISODES -> episodes
    StatsMetric.WORKS -> works
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    uiState: StatsUiState,
    onYearSelect: (Int) -> Unit,
    onMetricSelect: (StatsMetric) -> Unit,
    onRetry: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "視聴統計",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                    }
                }
            )
        }
    ) { paddingValues ->
        val modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
        val hasStats = !uiState.stats.isEmpty
        when {
            !hasStats && uiState.isSyncing -> SyncingContent(uiState.syncProgress, modifier)
            !hasStats && uiState.error != null -> ErrorContent(uiState.error, onRetry, modifier)
            !hasStats -> CenterMessage("まだ記録がありません", modifier)
            else -> StatsContent(uiState, onYearSelect, onMetricSelect, onRetry, modifier)
        }
    }
}

@Composable
private fun SyncingContent(progress: SyncProgress?, modifier: Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "記録を読み込んでいます", style = MaterialTheme.typography.bodyLarge)
        if (progress != null && progress.total > 0) {
            Text(
                text = "${formatCount(progress.fetched)} / ${formatCount(progress.total)}件",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorContent(error: String, onRetry: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = error, color = MaterialTheme.colorScheme.error)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) { Text("再試行") }
    }
}

@Composable
private fun CenterMessage(text: String, modifier: Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun StatsContent(
    uiState: StatsUiState,
    onYearSelect: (Int) -> Unit,
    onMetricSelect: (StatsMetric) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier
) {
    val stats = uiState.stats
    val metric = uiState.metric
    val selectedYear = uiState.selectedYear ?: stats.years.last()
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.isSyncing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        uiState.error?.let { error ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRetry) { Text("再試行") }
            }
        }

        TotalCard(stats.total)

        MetricSelector(selected = metric, onSelect = onMetricSelect)

        SectionTitle("年別の${metric.title}")
        YearlyChart(yearly = stats.yearly, metric = metric, selectedYear = selectedYear, onYearSelect = onYearSelect)
        Text(
            text = "年をタップすると、その年の月別を表示します",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        MonthlyHeader(years = stats.years, metric = metric, selectedYear = selectedYear, onYearSelect = onYearSelect)
        MonthlyChart(counts = stats.monthlyOf(selectedYear).map { it.valueFor(metric) })
    }
}

@Composable
private fun TotalCard(total: WatchCount) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp)) {
            TotalItem(label = "記録した話数", value = "${formatCount(total.episodes)}話", modifier = Modifier.weight(1f))
            TotalItem(label = "見た作品数", value = "${formatCount(total.works)}作品", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun TotalItem(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        Text(text = value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetricSelector(selected: StatsMetric, onSelect: (StatsMetric) -> Unit) {
    val metrics = StatsMetric.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        metrics.forEachIndexed { index, metric ->
            SegmentedButton(
                selected = metric == selected,
                onClick = { onSelect(metric) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = metrics.size)
            ) {
                Text(metric.label)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun YearlyChart(yearly: List<YearCount>, metric: StatsMetric, selectedYear: Int, onYearSelect: (Int) -> Unit) {
    val maxCount = yearly.maxOf { it.count.valueFor(metric) }
    // 最新の年が見えるように、右端から表示する
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = yearly.lastIndex)
    LazyRow(state = listState, modifier = Modifier.fillMaxWidth()) {
        items(yearly, key = { it.year }) { yearCount ->
            ChartBar(
                count = yearCount.count.valueFor(metric),
                maxCount = maxCount,
                label = yearCount.year.toString(),
                color = if (yearCount.year == selectedYear) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = UNSELECTED_BAR_ALPHA)
                },
                modifier = Modifier
                    .width(YEAR_BAR_WIDTH)
                    .clickable(role = Role.Button) { onYearSelect(yearCount.year) }
            )
        }
    }
}

@Composable
private fun MonthlyHeader(years: List<Int>, metric: StatsMetric, selectedYear: Int, onYearSelect: (Int) -> Unit) {
    val index = years.indexOf(selectedYear)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "${selectedYear}年の月別の${metric.title}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = { onYearSelect(years[index - 1]) }, enabled = index > 0) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "前の年")
        }
        IconButton(onClick = { onYearSelect(years[index + 1]) }, enabled = index in 0 until years.lastIndex) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "次の年")
        }
    }
}

@Composable
private fun MonthlyChart(counts: List<Int>) {
    val maxCount = counts.max()
    Row(modifier = Modifier.fillMaxWidth()) {
        counts.forEachIndexed { index, count ->
            ChartBar(
                count = count,
                maxCount = maxCount,
                label = "${index + 1}",
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
    }
    Text(
        text = "月",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.End
    )
}

@Composable
private fun ChartBar(count: Int, maxCount: Int, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.height(CHART_HEIGHT), contentAlignment = Alignment.BottomCenter) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (count > 0) {
                    Text(text = count.toString(), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                val fraction = if (maxCount > 0) count.toFloat() / maxCount else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = BAR_WIDTH_FRACTION)
                        .height(BAR_MAX_HEIGHT * fraction)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(color)
                )
            }
        }
        Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
