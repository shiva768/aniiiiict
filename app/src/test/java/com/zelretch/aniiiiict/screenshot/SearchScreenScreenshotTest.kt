package com.zelretch.aniiiiict.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.annict.type.SeasonName
import com.annict.type.StatusState
import com.github.takahirom.roborazzi.captureRoboImage
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.domain.season.AnimeSeason
import com.zelretch.aniiiiict.ui.search.SearchScreen
import com.zelretch.aniiiiict.ui.search.SearchScreenActions
import com.zelretch.aniiiiict.ui.search.SearchUiState
import com.zelretch.aniiiiict.ui.theme.AniiiiictTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * さがす画面（シーズン一覧とタイトル検索）のビジュアル回帰テスト。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SearchScreenScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val season = AnimeSeason(2026, SeasonName.AUTUMN)

    private val works = listOf(
        work("1", "サンプルアニメ タイトル", StatusState.WATCHING),
        work("2", "とても長いタイトルのサンプルアニメ 第2期 ～副題もついている～", StatusState.WANNA_WATCH),
        work("3", "まだ登録していない作品", StatusState.NO_STATE),
        work("4", "見終わった作品", StatusState.WATCHED)
    )

    private val actions = SearchScreenActions(
        onNavigateBack = {},
        onQueryChange = {},
        onPreviousSeason = {},
        onNextSeason = {},
        onRetry = {},
        onLoadMore = {},
        onWorkClick = {}
    )

    private fun work(id: String, title: String, status: StatusState) = Work(
        id = id,
        title = title,
        seasonName = SeasonName.AUTUMN,
        seasonYear = 2026,
        media = "TV",
        viewerStatusState = status
    )

    private fun render(uiState: SearchUiState, dark: Boolean = false) {
        composeRule.setContent {
            AniiiiictTheme(darkTheme = dark, dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(modifier = Modifier.size(width = 420.dp, height = 760.dp)) {
                        SearchScreen(uiState = uiState, actions = actions)
                    }
                }
            }
        }
    }

    @Test
    fun searchScreen_シーズン一覧_light() {
        render(SearchUiState(season = season, works = works, hasNextPage = true))
        composeRule.onRoot().captureRoboImage("src/test/screenshots/SearchScreen_season_light.png")
    }

    @Test
    fun searchScreen_シーズン一覧_dark() {
        render(SearchUiState(season = season, works = works, hasNextPage = true), dark = true)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/SearchScreen_season_dark.png")
    }

    @Test
    fun searchScreen_タイトル検索_light() {
        render(SearchUiState(query = "サンプル", season = season, works = works.take(2)))
        composeRule.onRoot().captureRoboImage("src/test/screenshots/SearchScreen_title_light.png")
    }

    @Test
    fun searchScreen_見つからない_light() {
        render(SearchUiState(query = "存在しない作品", season = season))
        composeRule.onRoot().captureRoboImage("src/test/screenshots/SearchScreen_empty_light.png")
    }
}
