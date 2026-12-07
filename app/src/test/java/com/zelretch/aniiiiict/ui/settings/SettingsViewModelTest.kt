package com.zelretch.aniiiiict.ui.settings

import com.zelretch.aniiiiict.data.datastore.ThemePreferences
import com.zelretch.aniiiiict.domain.sync.LibrarySyncService
import com.zelretch.aniiiiict.domain.sync.SyncStatus
import com.zelretch.aniiiiict.domain.usecase.LogoutUseCase
import com.zelretch.aniiiiict.ui.theme.ThemeMode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
@DisplayName("SettingsViewModel")
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var librarySyncService: LibrarySyncService
    private lateinit var themePreferences: ThemePreferences
    private lateinit var logoutUseCase: LogoutUseCase
    private val storedTheme = MutableStateFlow(ThemeMode.SYSTEM)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(dispatcher)
        librarySyncService = mockk {
            every { status } returns MutableStateFlow<SyncStatus>(SyncStatus.Idle)
        }
        themePreferences = mockk {
            every { themeMode } returns storedTheme
            coEvery { setThemeMode(any()) } coAnswers { storedTheme.value = firstArg() }
        }
        logoutUseCase = mockk(relaxed = true)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = SettingsViewModel(librarySyncService, themePreferences, logoutUseCase)

    @Nested
    @DisplayName("テーマ")
    inner class Theme {

        @Test
        @DisplayName("保存されたテーマが反映される")
        fun reflectsStoredTheme() = runTest(dispatcher) {
            // Given
            storedTheme.value = ThemeMode.DARK

            // When
            val viewModel = createViewModel()
            advanceUntilIdle()

            // Then
            assertEquals(ThemeMode.DARK, viewModel.themeMode.value)
        }

        @Test
        @DisplayName("テーマを選ぶと保存され、表示も切り替わる")
        fun savesSelectedTheme() = runTest(dispatcher) {
            // Given
            val viewModel = createViewModel()
            advanceUntilIdle()

            // When
            viewModel.setThemeMode(ThemeMode.LIGHT)
            advanceUntilIdle()

            // Then
            coVerify(exactly = 1) { themePreferences.setThemeMode(ThemeMode.LIGHT) }
            assertEquals(ThemeMode.LIGHT, viewModel.themeMode.value)
        }
    }

    @Nested
    @DisplayName("ログアウト")
    inner class Logout {

        @Test
        @DisplayName("ログアウトするとUseCaseを呼び、ログアウト済みになる")
        fun logout() = runTest(dispatcher) {
            // Given
            val viewModel = createViewModel()
            assertFalse(viewModel.isLoggedOut.value)

            // When
            viewModel.logout()
            advanceUntilIdle()

            // Then
            coVerify(exactly = 1) { logoutUseCase() }
            assertTrue(viewModel.isLoggedOut.value)
        }
    }
}
