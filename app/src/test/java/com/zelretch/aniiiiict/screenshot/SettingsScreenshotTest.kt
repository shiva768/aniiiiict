package com.zelretch.aniiiiict.screenshot

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.zelretch.aniiiiict.domain.sync.SyncStatus
import com.zelretch.aniiiiict.ui.settings.SettingsScreen
import com.zelretch.aniiiiict.ui.theme.AniiiiictTheme
import com.zelretch.aniiiiict.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 設定画面のビジュアル回帰テスト。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SettingsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun captureSettings_light() {
        composeRule.setContent {
            AniiiiictTheme(darkTheme = false, dynamicColor = false) {
                SettingsScreen(
                    syncStatus = SyncStatus.Idle,
                    themeMode = ThemeMode.SYSTEM,
                    onSyncLibrary = {},
                    onThemeModeChange = {},
                    onLogout = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/Settings_light.png")
    }
}
