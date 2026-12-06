package com.zelretch.aniiiiict.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.annict.type.SeasonName
import com.annict.type.StatusState
import com.github.takahirom.roborazzi.captureRoboImage
import com.zelretch.aniiiiict.data.model.Channel
import com.zelretch.aniiiiict.data.model.Episode
import com.zelretch.aniiiiict.data.model.LibraryEntry
import com.zelretch.aniiiiict.data.model.Program
import com.zelretch.aniiiiict.data.model.ProgramWithWork
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.domain.season.AnimeSeason
import com.zelretch.aniiiiict.ui.library.LibraryScreen
import com.zelretch.aniiiiict.ui.library.LibraryUiState
import com.zelretch.aniiiiict.ui.library.LibraryViewModel
import com.zelretch.aniiiiict.ui.search.SearchScreen
import com.zelretch.aniiiiict.ui.search.SearchScreenActions
import com.zelretch.aniiiiict.ui.search.SearchUiState
import com.zelretch.aniiiiict.ui.theme.AniiiiictTheme
import com.zelretch.aniiiiict.ui.track.TrackScreen
import com.zelretch.aniiiiict.ui.track.TrackUiState
import com.zelretch.aniiiiict.ui.track.TrackViewModel
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDateTime

/**
 * タブレット（横向き）幅での各タブの一覧のビジュアル回帰テスト。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp")
class TabletLayoutScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val titles = listOf(
        "サンプルアニメ タイトル",
        "とても長いタイトルのサンプルアニメ 第2期 ～副題もついている～",
        "もうひとつのサンプル",
        "四本目の作品",
        "五本目の作品",
        "六本目の作品"
    )

    private fun work(index: Int, status: StatusState = StatusState.WATCHING) = Work(
        id = "work$index",
        title = titles[index],
        seasonName = SeasonName.AUTUMN,
        seasonYear = 2026,
        media = "TV",
        viewerStatusState = status
    )

    private fun programs(): List<ProgramWithWork> = titles.indices.map { index ->
        ProgramWithWork(
            programs = listOf(
                Program(
                    id = "prog$index",
                    startedAt = LocalDateTime.of(2026, 10, 1 + index, 23, 0),
                    channel = Channel(name = "テレビ東京"),
                    episode = Episode(id = "ep$index", title = "エピソード1", numberText = "1", number = 1)
                )
            ),
            work = work(index)
        )
    }

    private fun libraryEntries(): List<LibraryEntry> = titles.indices.map { index ->
        LibraryEntry(
            id = "entry$index",
            work = work(index),
            nextEpisode = Episode(id = "next$index", title = "次のお話", numberText = "第2話", number = 2),
            statusState = StatusState.WATCHING
        )
    }

    @Composable
    private fun TabletHost(content: @Composable () -> Unit) {
        AniiiiictTheme(darkTheme = false, dynamicColor = false) {
            Surface(color = MaterialTheme.colorScheme.background) {
                Box(modifier = Modifier.size(width = 1280.dp, height = 800.dp)) { content() }
            }
        }
    }

    @Test
    fun tablet_放送スケジュール_light() {
        val viewModel = mockk<TrackViewModel>(relaxed = true)
        composeRule.setContent {
            TabletHost {
                TrackScreen(
                    viewModel = viewModel,
                    uiState = TrackUiState(programs = programs(), allPrograms = programs()),
                    onRecordEpisode = { _, _, _ -> },
                    onMenuClick = {}
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/Track_tablet_light.png")
    }

    @Test
    fun tablet_ライブラリ_light() {
        val viewModel = mockk<LibraryViewModel>(relaxed = true)
        composeRule.setContent {
            TabletHost {
                LibraryScreen(
                    viewModel = viewModel,
                    uiState = LibraryUiState(entries = libraryEntries(), allEntries = libraryEntries()),
                    onNavigateBack = {}
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/Library_tablet_light.png")
    }

    @Test
    fun tablet_さがす_light() {
        val actions = SearchScreenActions(
            onNavigateBack = {},
            onQueryChange = {},
            onPreviousSeason = {},
            onNextSeason = {},
            onRetry = {},
            onLoadMore = {},
            onWorkClick = {}
        )
        composeRule.setContent {
            TabletHost {
                SearchScreen(
                    uiState = SearchUiState(
                        season = AnimeSeason(2026, SeasonName.AUTUMN),
                        works = titles.indices.map { work(it) },
                        hasNextPage = true
                    ),
                    actions = actions
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/Search_tablet_light.png")
    }
}
