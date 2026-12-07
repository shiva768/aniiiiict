package com.zelretch.aniiiiict.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.zelretch.aniiiiict.ui.common.components.NO_IMAGE_TEST_TAG
import com.zelretch.aniiiiict.ui.common.components.WorkCoverImage
import com.zelretch.aniiiiict.ui.theme.AniiiiictTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 作品画像がないときの「NO IMAGE」表示のビジュアル回帰テスト。
 * 履歴(40dp)・さがす(64dp)・放送スケジュール/ライブラリ(80dp)・作品詳細(120dp)の大きさで並べる。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class WorkCoverImageScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun render(dark: Boolean) {
        composeRule.setContent {
            AniiiiictTheme(darkTheme = dark, dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WorkCoverImage(imageUrl = null, contentDescription = "40", size = 40.dp)
                            WorkCoverImage(imageUrl = null, contentDescription = "64", size = 64.dp)
                            WorkCoverImage(imageUrl = null, contentDescription = "80", size = 80.dp)
                        }
                        WorkCoverImage(
                            imageUrl = null,
                            contentDescription = "120",
                            size = 120.dp,
                            shape = RectangleShape
                        )
                    }
                }
            }
        }
    }

    @Test
    fun captureNoImage_light() {
        render(dark = false)
        composeRule.onAllNodesWithTag(NO_IMAGE_TEST_TAG).assertCountEquals(4)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/NoImage_light.png")
    }

    @Test
    fun captureNoImage_dark() {
        render(dark = true)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/NoImage_dark.png")
    }
}
