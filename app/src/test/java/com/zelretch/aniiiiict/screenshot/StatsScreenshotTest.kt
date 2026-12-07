package com.zelretch.aniiiiict.screenshot

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.zelretch.aniiiiict.domain.stats.WatchCount
import com.zelretch.aniiiiict.domain.stats.WatchStats
import com.zelretch.aniiiiict.domain.stats.YearCount
import com.zelretch.aniiiiict.ui.stats.StatsMetric
import com.zelretch.aniiiiict.ui.stats.StatsScreen
import com.zelretch.aniiiiict.ui.stats.StatsUiState
import com.zelretch.aniiiiict.ui.theme.AniiiiictTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 視聴統計画面のビジュアル回帰テスト。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class StatsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val episodes2026 = listOf(48, 36, 52, 61, 30, 22, 45, 58, 40, 66, 50, 18)
    private val works2026 = listOf(2, 1, 4, 3, 1, 0, 2, 3, 1, 5, 2, 1)

    private fun year(year: Int, episodes: Int, works: Int) = YearCount(year, WatchCount(episodes, works))

    private val stats = WatchStats(
        total = WatchCount(episodes = 1_834, works = 112),
        yearly = listOf(
            year(2021, 212, 14),
            year(2022, 305, 21),
            year(2023, 0, 0),
            year(2024, 410, 25),
            year(2025, 381, 27),
            year(2026, episodes2026.sum(), works2026.sum())
        ),
        monthlyByYear = mapOf(2026 to episodes2026.zip(works2026) { e, w -> WatchCount(e, w) })
    )

    private fun capture(darkTheme: Boolean, fileName: String, metric: StatsMetric = StatsMetric.EPISODES) {
        composeRule.setContent {
            AniiiiictTheme(darkTheme = darkTheme, dynamicColor = false) {
                StatsScreen(
                    uiState = StatsUiState(stats = stats, selectedYear = 2026, metric = metric),
                    onYearSelect = {},
                    onMetricSelect = {},
                    onRetry = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$fileName")
    }

    @Test
    fun captureStats_light() {
        capture(darkTheme = false, fileName = "Stats_light.png")
    }

    @Test
    fun captureStats_dark() {
        capture(darkTheme = true, fileName = "Stats_dark.png")
    }

    @Test
    fun captureStats_works_light() {
        capture(darkTheme = false, fileName = "Stats_works_light.png", metric = StatsMetric.WORKS)
    }
}
