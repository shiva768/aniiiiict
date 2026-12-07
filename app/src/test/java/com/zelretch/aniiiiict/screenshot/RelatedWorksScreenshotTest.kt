package com.zelretch.aniiiiict.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.annict.WorkSeriesListQuery
import com.annict.type.Media
import com.annict.type.SeasonName
import com.annict.type.StatusState
import com.github.takahirom.roborazzi.captureRoboImage
import com.zelretch.aniiiiict.ui.animedetail.AnimeDetailRelatedWorks
import com.zelretch.aniiiiict.ui.theme.AniiiiictTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 作品詳細の「関連作品」（同じシリーズの他の作品）のビジュアル回帰テスト。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class RelatedWorksScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun item(id: String, title: String, media: Media, year: Int, status: StatusState?) =
        WorkSeriesListQuery.Item(
            id = id,
            title = title,
            media = media,
            seasonName = SeasonName.SPRING,
            seasonYear = year,
            image = null,
            viewerStatusState = status
        )

    private fun series(): WorkSeriesListQuery.Node1 = WorkSeriesListQuery.Node1(
        id = "series1",
        name = "サンプルシリーズ",
        works = WorkSeriesListQuery.Works(
            edges = listOf(
                item("w1", "サンプルアニメ", Media.TV, 2020, StatusState.WATCHED),
                item("w2", "サンプルアニメ 劇場版", Media.MOVIE, 2021, StatusState.NO_STATE),
                item("w3", "サンプルアニメ 第2期", Media.TV, 2022, StatusState.WATCHED),
                item("w4", "サンプルアニメ 第3期", Media.TV, 2024, StatusState.STOP_WATCHING),
                item("current", "サンプルアニメ 第4期", Media.TV, 2026, StatusState.WATCHING)
            ).map { WorkSeriesListQuery.Edge(item = it) }
        )
    )

    @Test
    fun relatedWorks_light() {
        composeRule.setContent {
            AniiiiictTheme(darkTheme = false, dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(modifier = Modifier.width(400.dp)) {
                        AnimeDetailRelatedWorks(
                            seriesList = listOf(series()),
                            currentWorkId = "current",
                            onNavigateToWork = {}
                        )
                    }
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/RelatedWorks_light.png")
    }
}
