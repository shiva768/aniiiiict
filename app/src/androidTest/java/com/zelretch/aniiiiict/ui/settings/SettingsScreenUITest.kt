package com.zelretch.aniiiiict.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zelretch.aniiiiict.domain.sync.SyncStatus
import com.zelretch.aniiiiict.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * SettingsScreen の Compose UI テスト。
 */
@RunWith(AndroidJUnit4::class)
class SettingsScreenUITest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var logoutCount = 0

    private fun setContent(initialTheme: ThemeMode = ThemeMode.SYSTEM) {
        composeTestRule.setContent {
            var themeMode by remember { mutableStateOf(initialTheme) }
            SettingsScreen(
                syncStatus = SyncStatus.Idle,
                themeMode = themeMode,
                onSyncLibrary = {},
                onThemeModeChange = { themeMode = it },
                onLogout = { logoutCount++ },
                onNavigateBack = {}
            )
        }
    }

    @Test
    fun settingsScreen_テーマの選択肢と現在の選択が表示される() {
        setContent(initialTheme = ThemeMode.DARK)

        composeTestRule.onNodeWithText("端末の設定に合わせる").assertIsDisplayed()
        composeTestRule.onNodeWithText("ライト").assertIsDisplayed()
        composeTestRule.onNodeWithText("ダーク").assertIsSelected()
    }

    @Test
    fun settingsScreen_テーマを選ぶと選択が切り替わる() {
        setContent()

        composeTestRule.onNodeWithText("ライト").performClick()

        composeTestRule.onNodeWithText("ライト").assertIsSelected()
    }

    @Test
    fun settingsScreen_ログアウトは確認してから実行される() {
        setContent()

        composeTestRule.onNodeWithText("ログアウト").performClick()
        composeTestRule.onNodeWithText("ログアウトしますか？").assertIsDisplayed()
        assertEquals(0, logoutCount)

        composeTestRule.onNodeWithTag(LOGOUT_CONFIRM_TEST_TAG).performClick()

        assertEquals(1, logoutCount)
    }

    @Test
    fun settingsScreen_ログアウトをキャンセルすると実行されない() {
        setContent()

        composeTestRule.onNodeWithText("ログアウト").performClick()
        composeTestRule.onNodeWithText("キャンセル").performClick()

        composeTestRule.onAllNodesWithText("ログアウトしますか？").assertCountEquals(0)
        assertEquals(0, logoutCount)
    }
}
