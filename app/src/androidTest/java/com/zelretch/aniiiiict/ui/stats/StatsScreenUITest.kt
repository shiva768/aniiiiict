package com.zelretch.aniiiiict.ui.stats

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zelretch.aniiiiict.domain.stats.WatchCount
import com.zelretch.aniiiiict.domain.stats.WatchStats
import com.zelretch.aniiiiict.domain.stats.YearCount
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * StatsScreen の Compose UI テスト。
 */
@RunWith(AndroidJUnit4::class)
class StatsScreenUITest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val stats = WatchStats(
        total = WatchCount(episodes = 1_250, works = 43),
        yearly = listOf(YearCount(2024, WatchCount(480, 18)), YearCount(2025, WatchCount(770, 25))),
        monthlyByYear = mapOf(
            2024 to List(WatchStats.MONTHS_IN_YEAR) { WatchCount(40, 1) },
            2025 to List(WatchStats.MONTHS_IN_YEAR) { if (it < 7) WatchCount(110, 3) else WatchCount.ZERO }
        )
    )

    private var retryCount = 0

    private fun setContent(initialState: StatsUiState) {
        composeTestRule.setContent {
            var uiState by remember { mutableStateOf(initialState) }
            StatsScreen(
                uiState = uiState,
                onYearSelect = { uiState = uiState.copy(selectedYear = it) },
                onMetricSelect = { uiState = uiState.copy(metric = it) },
                onRetry = { retryCount++ },
                onNavigateBack = {}
            )
        }
    }

    @Test
    fun statsScreen_合計と最新の年の月別が表示される() {
        setContent(StatsUiState(stats = stats, selectedYear = 2025))

        composeTestRule.onNodeWithText("1,250話").assertIsDisplayed()
        composeTestRule.onNodeWithText("43作品").assertIsDisplayed()
        composeTestRule.onNodeWithText("2025年の月別の視聴話数").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("次の年").assertIsNotEnabled()
        composeTestRule.onNodeWithContentDescription("前の年").assertIsEnabled()
    }

    @Test
    fun statsScreen_年をタップするとその年の月別に切り替わる() {
        setContent(StatsUiState(stats = stats, selectedYear = 2025))

        composeTestRule.onNodeWithText("2024").performClick()

        composeTestRule.onNodeWithText("2024年の月別の視聴話数").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("前の年").assertIsNotEnabled()
    }

    @Test
    fun statsScreen_前の年と次の年のボタンで年を移動できる() {
        setContent(StatsUiState(stats = stats, selectedYear = 2025))

        composeTestRule.onNodeWithContentDescription("前の年").performClick()
        composeTestRule.onNodeWithText("2024年の月別の視聴話数").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("次の年").performClick()
        composeTestRule.onNodeWithText("2025年の月別の視聴話数").assertIsDisplayed()
    }

    @Test
    fun statsScreen_記録がないときはその旨を表示する() {
        setContent(StatsUiState())

        composeTestRule.onNodeWithText("まだ記録がありません").assertIsDisplayed()
    }

    @Test
    fun statsScreen_初回の取り込み中は件数を表示する() {
        setContent(StatsUiState(isSyncing = true, syncProgress = SyncProgress(fetched = 100, total = 1_250)))

        composeTestRule.onNodeWithText("記録を読み込んでいます").assertIsDisplayed()
        composeTestRule.onNodeWithText("100 / 1,250件").assertIsDisplayed()
    }

    @Test
    fun statsScreen_取り込みに失敗したら再試行できる() {
        setContent(StatsUiState(error = "ネットワークに接続できません"))

        composeTestRule.onNodeWithText("ネットワークに接続できません").assertIsDisplayed()
        composeTestRule.onNodeWithText("再試行").performClick()

        assertEquals(1, retryCount)
    }

    @Test
    fun statsScreen_作品数に切り替えるとグラフの見出しが変わる() {
        setContent(StatsUiState(stats = stats, selectedYear = 2025))

        composeTestRule.onNodeWithText("作品数").performClick()

        composeTestRule.onNodeWithText("年別の見た作品数").assertIsDisplayed()
        composeTestRule.onNodeWithText("2025年の月別の見た作品数").assertIsDisplayed()
    }
}
