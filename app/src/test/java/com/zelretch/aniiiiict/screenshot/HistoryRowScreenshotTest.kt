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
import com.annict.type.StatusState
import com.github.takahirom.roborazzi.captureRoboImage
import com.zelretch.aniiiiict.data.model.Episode
import com.zelretch.aniiiiict.data.model.Record
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.data.model.WorkImage
import com.zelretch.aniiiiict.ui.history.DateGroupCard
import com.zelretch.aniiiiict.ui.history.HistoryScreenActions
import com.zelretch.aniiiiict.ui.theme.AniiiiictTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZonedDateTime

/**
 * 履歴画面の記録行（左端の作品画像）のビジュアル回帰テスト。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class HistoryRowScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val actions = HistoryScreenActions(
        onNavigateBack = {},
        onRetry = {},
        onDeleteRecord = {},
        onRefresh = {},
        onLoadNextPage = {},
        onSearchQueryChange = {},
        onRecordClick = {},
        onDismissRecordDetail = {}
    )

    private fun record(id: String, title: String, episode: String, image: WorkImage?) = Record(
        id = id,
        comment = null,
        rating = null,
        createdAt = ZonedDateTime.parse("2026-12-07T21:30:00+09:00"),
        episode = Episode(id = "ep$id", numberText = episode, title = "サブタイトル$id"),
        work = Work(
            id = "w$id",
            title = title,
            media = null,
            mediaText = "",
            viewerStatusState = StatusState.UNKNOWN__,
            seasonNameText = "",
            image = image
        )
    )

    private val records = listOf(
        record("1", "サンプルアニメ A", "第1話", null),
        record("2", "サンプルアニメ B", "第2話", null),
        record("3", "画像のない作品", "第3話", null)
    )

    @Test
    fun captureHistoryRows() {
        composeRule.setContent {
            AniiiiictTheme(darkTheme = false, dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(modifier = Modifier.width(420.dp)) {
                        DateGroupCard(records = records, actions = actions)
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/HistoryRows_light.png")
    }
}
