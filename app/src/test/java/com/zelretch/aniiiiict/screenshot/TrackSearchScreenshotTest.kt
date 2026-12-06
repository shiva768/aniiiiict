package com.zelretch.aniiiiict.screenshot

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.annict.type.SeasonName
import com.annict.type.StatusState
import com.github.takahirom.roborazzi.captureRoboImage
import com.zelretch.aniiiiict.data.model.Channel
import com.zelretch.aniiiiict.data.model.Episode
import com.zelretch.aniiiiict.data.model.Program
import com.zelretch.aniiiiict.data.model.ProgramWithWork
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.domain.filter.FilterState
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
 * 放送スケジュールの検索欄（入力中に一覧を絞り込む）のビジュアル回帰テスト。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class TrackSearchScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val titles = listOf(
        "サンプルアニメ タイトル",
        "四本目の作品",
        "もうひとつのサンプル",
        "五本目の作品"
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
            work = Work(
                id = "work$index",
                title = titles[index],
                seasonName = SeasonName.AUTUMN,
                seasonYear = 2026,
                media = "TV",
                viewerStatusState = StatusState.WATCHING
            )
        )
    }

    private fun render(uiState: TrackUiState) {
        val viewModel = mockk<TrackViewModel>(relaxed = true)
        composeRule.setContent {
            AniiiiictTheme(darkTheme = false, dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    TrackScreen(
                        viewModel = viewModel,
                        uiState = uiState,
                        onRecordEpisode = { _, _, _ -> },
                        onMenuClick = {}
                    )
                }
            }
        }
    }

    @Test
    fun track_通常_light() {
        render(TrackUiState(programs = programs(), allPrograms = programs()))
        composeRule.onRoot().captureRoboImage("src/test/screenshots/Track_light.png")
    }

    @Test
    fun track_検索入力中_light() {
        val all = programs()
        render(
            TrackUiState(
                filterState = FilterState(searchQuery = "サンプル"),
                programs = all.filter { it.work.title.contains("サンプル") },
                allPrograms = all
            )
        )
        composeRule.onRoot().captureRoboImage("src/test/screenshots/Track_search_light.png")
    }
}
