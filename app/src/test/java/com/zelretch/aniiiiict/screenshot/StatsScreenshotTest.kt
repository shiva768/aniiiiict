package com.zelretch.aniiiiict.screenshot

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.zelretch.aniiiiict.domain.stats.WatchStats
import com.zelretch.aniiiiict.domain.stats.YearCount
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

    private val monthly2026 = listOf(48, 36, 52, 61, 30, 22, 45, 58, 40, 66, 50, 18)

    private val stats = WatchStats(
        totalEpisodes = 1_834,
        yearly = listOf(
            YearCount(2021, 212),
            YearCount(2022, 305),
            YearCount(2023, 0),
            YearCount(2024, 410),
            YearCount(2025, 381),
            YearCount(2026, monthly2026.sum())
        ),
        monthlyByYear = mapOf(2026 to monthly2026)
    )

    private fun capture(darkTheme: Boolean, fileName: String) {
        composeRule.setContent {
            AniiiiictTheme(darkTheme = darkTheme, dynamicColor = false) {
                StatsScreen(
                    uiState = StatsUiState(stats = stats, selectedYear = 2026),
                    onYearSelect = {},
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
}
