package com.zelretch.aniiiiict.screenshot

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ImageResult
import coil.request.SuccessResult
import com.annict.type.StatusState
import com.github.takahirom.roborazzi.captureRoboImage
import com.zelretch.aniiiiict.data.model.Episode
import com.zelretch.aniiiiict.data.model.Record
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.data.model.WorkImage
import com.zelretch.aniiiiict.ui.history.DateGroupCard
import com.zelretch.aniiiiict.ui.history.HistoryScreenActions
import com.zelretch.aniiiiict.ui.theme.AniiiiictTheme
import org.junit.After
import org.junit.Before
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

    /** ネットワークを使わず、URL ごとに決まった色の画像を返す ImageLoader */
    @Before
    fun setUpImageLoader() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val colors = mapOf(IMAGE_A to Color.rgb(0xE5, 0x73, 0x73), IMAGE_B to Color.rgb(0x64, 0xB5, 0xF6))
        val loader = ImageLoader.Builder(context)
            .components {
                add(
                    object : Interceptor {
                        override suspend fun intercept(chain: Interceptor.Chain): ImageResult = SuccessResult(
                            drawable = ColorDrawable(colors[chain.request.data] ?: Color.GRAY),
                            request = chain.request,
                            dataSource = DataSource.MEMORY
                        )
                    }
                )
            }
            .build()
        Coil.setImageLoader(loader)
    }

    @After
    fun tearDownImageLoader() {
        Coil.reset()
    }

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
        record("1", "サンプルアニメ A", "第1話", WorkImage(null, IMAGE_A)),
        record("2", "サンプルアニメ B", "第2話", WorkImage(IMAGE_B, null)),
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

    private companion object {
        const val IMAGE_A = "https://example.com/a.png"
        const val IMAGE_B = "https://example.com/b.png"
    }
}
