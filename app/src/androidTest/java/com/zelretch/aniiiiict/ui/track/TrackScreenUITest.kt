package com.zelretch.aniiiiict.ui.track

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.annict.type.SeasonName
import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.model.Channel
import com.zelretch.aniiiiict.data.model.Episode
import com.zelretch.aniiiiict.data.model.Program
import com.zelretch.aniiiiict.data.model.ProgramWithWork
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.domain.filter.FilterState
import com.zelretch.aniiiiict.domain.filter.SortOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

/**
 * TrackScreenの純粋なCompose UIテスト。
 * ViewModelをモック化し、特定のUI状態が与えられた際の
 * UIの描画とインタラクションを検証する。
 */
@RunWith(AndroidJUnit4::class)
class TrackScreenUITest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun trackScreen_初期状態_基本要素が表示される() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val initialState = TrackUiState()
        every { mockViewModel.uiState } returns MutableStateFlow(initialState)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = initialState,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Assert
        composeTestRule.onNodeWithText("放送スケジュール").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("フィルター").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("メニュー").assertIsDisplayed()
    }

    @Test
    fun trackScreen_エラー状態_スナックバーとエラーメッセージが表示される() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val errorState = TrackUiState(error = "ネットワークエラーが発生しました")
        every { mockViewModel.uiState } returns MutableStateFlow(errorState)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = errorState,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Assert
        composeTestRule.onNodeWithTag("snackbar").assertIsDisplayed()
        composeTestRule.onNodeWithText("ネットワークエラーが発生しました").assertIsDisplayed()
        composeTestRule.onNodeWithText("再読み込み").assertIsDisplayed()
    }

    @Test
    fun trackScreen_フィルターボタンクリック_ViewModelメソッドが呼ばれる() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val initialState = TrackUiState()
        every { mockViewModel.uiState } returns MutableStateFlow(initialState)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = initialState,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        composeTestRule.onNodeWithContentDescription("フィルター").performClick()

        // Assert
        verify { mockViewModel.toggleFilterVisibility() }
    }

    @Test
    fun trackScreen_番組リスト_プログラムカードが表示される() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)

        // Create sample program data
        val sampleWork = Work(
            id = "1",
            title = "テストアニメ",
            seasonName = SeasonName.SPRING,
            seasonYear = 2024,
            media = "TV",
            mediaText = "TV",
            viewerStatusState = StatusState.WATCHING
        )

        val sampleEpisode = Episode(
            id = "ep1",
            title = "第1話",
            numberText = "1",
            number = 1
        )

        val sampleChannel = Channel(
            name = "テストチャンネル"
        )

        val sampleProgram = Program(
            id = "prog1",
            startedAt = LocalDateTime.now(),
            channel = sampleChannel,
            episode = sampleEpisode
        )

        val programWithWork = ProgramWithWork(
            programs = listOf(sampleProgram),
            work = sampleWork
        )

        val stateWithPrograms = TrackUiState(programs = listOf(programWithWork))
        every { mockViewModel.uiState } returns MutableStateFlow(stateWithPrograms)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = stateWithPrograms,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Assert
        composeTestRule.onNodeWithText("テストアニメ").assertIsDisplayed()
    }

    @Test
    fun trackScreen_プログラムカードクリック_アニメ詳細コールバックが呼ばれる() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)

        // Create sample program data
        val sampleWork = Work(
            id = "1",
            title = "テストアニメ",
            seasonName = SeasonName.SPRING,
            seasonYear = 2024,
            media = "TV",
            mediaText = "TV",
            viewerStatusState = StatusState.WATCHING
        )

        val sampleEpisode = Episode(
            id = "ep1",
            title = "第1話",
            numberText = "1",
            number = 1
        )

        val sampleChannel = Channel(
            name = "テストチャンネル"
        )

        val sampleProgram = Program(
            id = "prog1",
            startedAt = LocalDateTime.now(),
            channel = sampleChannel,
            episode = sampleEpisode
        )

        val programWithWork = ProgramWithWork(
            programs = listOf(sampleProgram),
            work = sampleWork
        )

        val stateWithPrograms = TrackUiState(programs = listOf(programWithWork))
        every { mockViewModel.uiState } returns MutableStateFlow(stateWithPrograms)

        var detailCalled: ProgramWithWork? = null

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = stateWithPrograms,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {},
                onShowAnimeDetail = { detailCalled = it }
            )
        }

        // プログラムカードをクリック
        composeTestRule.onNodeWithTag("program_card_1").performClick()

        // Assert - onShowAnimeDetailが呼ばれることを確認
        assert(detailCalled == programWithWork)
    }

    @Test
    fun trackScreen_まとめてボタンクリック_インライン未視聴一覧が展開する() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)

        val sampleWork = Work(
            id = "1",
            title = "テストアニメ",
            seasonName = SeasonName.SPRING,
            seasonYear = 2024,
            media = "TV",
            mediaText = "TV",
            viewerStatusState = StatusState.WATCHING
        )
        val sampleEpisode = Episode(
            id = "ep1",
            title = "第1話",
            numberText = "1",
            number = 1
        )
        val sampleChannel = Channel(name = "テストチャンネル")
        val sampleProgram = Program(
            id = "prog1",
            startedAt = LocalDateTime.now(),
            channel = sampleChannel,
            episode = sampleEpisode
        )
        val programWithWork = ProgramWithWork(
            programs = listOf(sampleProgram),
            work = sampleWork
        )
        val stateWithPrograms = TrackUiState(programs = listOf(programWithWork))
        every { mockViewModel.uiState } returns MutableStateFlow(stateWithPrograms)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = stateWithPrograms,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // 「まとめて」ボタンをクリックするとカード内に未視聴一覧がインライン展開する
        composeTestRule.onNodeWithText("まとめて").performClick()

        // Assert - インライン一覧のヘッダーが表示される
        composeTestRule.onNodeWithText("未視聴 1話 ・ タップで記録").assertIsDisplayed()
    }

    @Test
    fun trackScreen_記録中はインライン未視聴行のタップが無効化され重複記録されない() {
        // Arrange - 2話分の未視聴プログラム
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val sampleWork = Work(
            id = "1",
            title = "テストアニメ",
            seasonName = SeasonName.SPRING,
            seasonYear = 2024,
            media = "TV",
            mediaText = "TV",
            viewerStatusState = StatusState.WATCHING
        )
        val programs = (0..1).map { i ->
            Program(
                id = "prog$i",
                startedAt = LocalDateTime.now(),
                channel = Channel(name = "テストチャンネル"),
                episode = Episode(id = "ep$i", title = "第${i + 1}話", numberText = "${i + 1}", number = i + 1)
            )
        }
        val programWithWork = ProgramWithWork(programs = programs, work = sampleWork)

        var state by mutableStateOf(TrackUiState(programs = listOf(programWithWork), isRecording = false))
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // まとめて展開 → 先頭行タップで1回記録
        composeTestRule.onNodeWithText("まとめて").performClick()
        composeTestRule.onNodeWithTag("inline_episode_0").performClick()
        composeTestRule.waitForIdle()
        verify(exactly = 1) { mockViewModel.bulkRecordUpTo(any(), 0) }

        // 記録中状態に切り替え（＝1回目の記録が進行中）
        state = state.copy(isRecording = true)
        composeTestRule.waitForIdle()

        // 記録中に同じ行を連打しても2回目は無効化されて呼ばれない
        composeTestRule.onNodeWithTag("inline_episode_0").performClick()
        composeTestRule.waitForIdle()
        verify(exactly = 1) { mockViewModel.bulkRecordUpTo(any(), 0) }
    }

    @Test
    fun trackScreen_フィナーレ確認_適切なスナックバーが表示される() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val finaleState = TrackUiState(
            showFinaleConfirmationForWorkId = "work1",
            showFinaleConfirmationForEpisodeNumber = 12
        )
        every { mockViewModel.uiState } returns MutableStateFlow(finaleState)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = finaleState,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        composeTestRule.waitForIdle()

        // Assert
        composeTestRule.onNodeWithTag("finale_confirmation_snackbar", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("はい", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("いいえ", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun trackScreen_フィナーレ確認_はいボタンクリック() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val finaleState = TrackUiState(
            showFinaleConfirmationForWorkId = "work1",
            showFinaleConfirmationForEpisodeNumber = 12
        )
        every { mockViewModel.uiState } returns MutableStateFlow(finaleState)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = finaleState,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        composeTestRule.onNodeWithText("はい").performClick()

        // Assert
        verify { mockViewModel.confirmWatchedStatus() }
    }

    @Test
    fun trackScreen_フィナーレ確認_いいえボタンクリックで閉じる() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val finaleState = TrackUiState(
            showFinaleConfirmationForWorkId = "work1",
            showFinaleConfirmationForEpisodeNumber = 12
        )
        every { mockViewModel.uiState } returns MutableStateFlow(finaleState)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = finaleState,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        composeTestRule.onNodeWithText("いいえ").performClick()

        // Assert
        verify { mockViewModel.dismissFinaleConfirmation() }
    }

    @Test
    fun trackScreen_エピソード記録ボタン_コールバックが正しく呼ばれる() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val onRecord = mockk<(String, String, StatusState) -> Unit>(relaxed = true)

        val sampleWork = Work(
            id = "work-123",
            title = "テストアニメ",
            seasonName = SeasonName.SPRING,
            seasonYear = 2024,
            media = "TV",
            mediaText = "TV",
            viewerStatusState = StatusState.WATCHING
        )
        val sampleEpisode = Episode(
            id = "ep-1",
            title = "第1話",
            numberText = "1",
            number = 1
        )
        val sampleProgram = Program(
            id = "prog-1",
            startedAt = LocalDateTime.now(),
            channel = Channel(name = "チャンネル"),
            episode = sampleEpisode
        )
        val programWithWork = ProgramWithWork(
            programs = listOf(sampleProgram),
            work = sampleWork
        )
        val state = TrackUiState(programs = listOf(programWithWork))
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = onRecord,
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // 記録ボタンを押下（ProgramCard内の contentDescription="この話を記録"）
        composeTestRule.onNodeWithContentDescription("この話を記録").performClick()

        // Assert
        verify {
            onRecord("ep-1", "work-123", StatusState.WATCHING)
        }
    }

    @Test
    fun trackScreen_ローディング状態_プルトゥリフレッシュが表示される() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val loadingState = TrackUiState(isLoading = true)
        every { mockViewModel.uiState } returns MutableStateFlow(loadingState)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = loadingState,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Assert
        // ローディング状態でもUIが適切に表示されることを確認
        composeTestRule.onNodeWithText("放送スケジュール").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("フィルター").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("メニュー").assertIsDisplayed()
    }

    @Test
    fun trackScreen_検索結果0件かつ他フィルター有効_オフにするボタンが表示される() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(
            programs = emptyList(),
            filterState = FilterState(
                searchQuery = "存在しない作品",
                selectedStatus = setOf(StatusState.WATCHING)
            ),
            isSearchOnlyMode = false
        )
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Assert
        composeTestRule.onNodeWithText("一致する作品が見つかりませんでした").assertIsDisplayed()
        composeTestRule.onNodeWithText("他のフィルターを一時的にオフにして検索").assertIsDisplayed()
    }

    @Test
    fun trackScreen_検索結果0件かつ放送済フィルターのみ有効_オフにするボタンが表示される() {
        // Arrange - 他のフィルターは未選択でも showOnlyAired（デフォルトON）が絞り込みの原因になりうる
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(
            programs = emptyList(),
            filterState = FilterState(searchQuery = "未放送作品", showOnlyAired = true),
            isSearchOnlyMode = false
        )
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Assert
        composeTestRule.onNodeWithText("一致する作品が見つかりませんでした").assertIsDisplayed()
        composeTestRule.onNodeWithText("他のフィルターを一時的にオフにして検索").assertIsDisplayed()
    }

    @Test
    fun trackScreen_オフにするボタンクリック_ViewModelのtoggleが呼ばれる() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(
            programs = emptyList(),
            filterState = FilterState(
                searchQuery = "テスト",
                selectedStatus = setOf(StatusState.WATCHING)
            ),
            isSearchOnlyMode = false
        )
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }
        composeTestRule.onNodeWithText("他のフィルターを一時的にオフにして検索").performClick()

        // Assert
        verify { mockViewModel.toggleSearchOnlyMode() }
    }

    @Test
    fun trackScreen_検索結果ありの場合_オフにするボタンが表示されない() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val sampleProgram = ProgramWithWork(
            programs = listOf(
                Program(
                    id = "prog1",
                    startedAt = LocalDateTime.now(),
                    channel = Channel(name = "チャンネル"),
                    episode = Episode(id = "ep1", title = "第1話", numberText = "1", number = 1)
                )
            ),
            work = Work(
                id = "1",
                title = "テストアニメ",
                seasonName = SeasonName.SPRING,
                seasonYear = 2024,
                media = "TV",
                mediaText = "TV",
                viewerStatusState = StatusState.WATCHING
            )
        )
        val state = TrackUiState(
            programs = listOf(sampleProgram),
            filterState = FilterState(
                searchQuery = "テスト",
                selectedStatus = setOf(StatusState.WATCHING)
            ),
            isSearchOnlyMode = false
        )
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Assert
        composeTestRule.onNodeWithText("他のフィルターを一時的にオフにして検索").assertIsNotDisplayed()
    }

    @Test
    fun trackScreen_isSearchOnlyModeがtrue_インジケーターと元に戻すボタンが表示される() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(
            programs = emptyList(),
            filterState = FilterState(searchQuery = "テスト"),
            isSearchOnlyMode = true
        )
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Assert
        composeTestRule.onNodeWithText("他のフィルターを一時的にオフにしています").assertIsDisplayed()
        composeTestRule.onNodeWithText("元に戻す").assertIsDisplayed()
    }

    @Test
    fun trackScreen_元に戻すボタンクリック_ViewModelのtoggleが呼ばれる() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(
            programs = emptyList(),
            filterState = FilterState(searchQuery = "テスト"),
            isSearchOnlyMode = true
        )
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }
        composeTestRule.onNodeWithText("元に戻す").performClick()

        // Assert
        verify { mockViewModel.toggleSearchOnlyMode() }
    }

    @Test
    fun trackScreen_フィルターが何も絞り込んでいない場合_オフにするボタンが表示されない() {
        // Arrange - selectedXxx系もshowOnlyAiredも絞り込みの原因になっていない状態
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(
            programs = emptyList(),
            filterState = FilterState(searchQuery = "存在しない作品", showOnlyAired = false),
            isSearchOnlyMode = false
        )
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        // Act
        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Assert（絞り込み要因が無いのでボタンは非表示）
        composeTestRule.onNodeWithText("他のフィルターを一時的にオフにして検索").assertIsNotDisplayed()
    }

    @Test
    fun trackScreen_エラーSnackbar_再読み込みクリック_ViewModelのrefreshが呼ばれる() {
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val errorState = TrackUiState(error = "通信エラー")
        every { mockViewModel.uiState } returns MutableStateFlow(errorState)

        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = errorState,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // スナックバーの「再読み込み」をクリック
        composeTestRule.onNodeWithText("再読み込み").performClick()

        // ViewModel.refresh が呼ばれる
        verify { mockViewModel.refresh() }
    }

    @Test
    fun trackScreen_インライン未視聴行タップ_bulkRecordUpToが呼ばれる() {
        // Arrange - 2話分の未視聴プログラム
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val work = Work(
            id = "1",
            title = "テストアニメ",
            viewerStatusState = StatusState.WATCHING
        )
        val programs = (0..1).map { i ->
            Program(
                id = "prog$i",
                startedAt = LocalDateTime.now(),
                channel = Channel(name = "ch"),
                episode = Episode(id = "ep$i", title = "話$i", numberText = "${i + 1}", number = i + 1)
            )
        }
        val programWithWork = ProgramWithWork(programs = programs, work = work)
        val state = TrackUiState(programs = listOf(programWithWork))
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // 「まとめて」でインライン展開し、2行目（index=1）をタップ
        composeTestRule.onNodeWithText("まとめて").performClick()
        composeTestRule.onNodeWithTag("inline_episode_1").performClick()

        // index=1 までの一括記録が呼ばれる
        verify { mockViewModel.bulkRecordUpTo(programWithWork, 1) }
    }

    @Test
    fun trackScreen_フィルターシート表示_カテゴリと件数ボタンが出る() {
        // Arrange - isFilterVisible=true でボトムシートを開いた状態
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(
            isFilterVisible = true,
            availableMedia = listOf("TV"),
            availableChannels = listOf("テレビ東京")
        )
        every { mockViewModel.uiState } returns MutableStateFlow(state)
        every { mockViewModel.previewCount(any()) } returns 3

        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }
        composeTestRule.waitForIdle()

        // Assert - シート内にカテゴリと「N件を表示」ボタン
        composeTestRule.onNodeWithText("ステータス").assertIsDisplayed()
        composeTestRule.onNodeWithText("3件を表示").assertIsDisplayed()
    }

    @Test
    fun trackScreen_検索適用中_検索欄にキーワードが表示される() {
        // Arrange - 検索クエリ適用中
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(filterState = FilterState(searchQuery = "ガンダム"))
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Assert - 一覧上部の検索欄にキーワードが出ている
        composeTestRule.onNodeWithTag("track_search_field").assertIsDisplayed()
        composeTestRule.onNodeWithText("ガンダム").assertIsDisplayed()
    }

    @Test
    fun trackScreen_検索アイコンタップ_検索欄が開き入力がその都度ViewModelに渡る() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState()
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }
        composeTestRule.onNodeWithTag("track_search_field").assertDoesNotExist()

        // Act
        composeTestRule.onNodeWithContentDescription("検索").performClick()
        composeTestRule.onNodeWithTag("track_search_field").performTextInput("ガン")

        // Assert - 適用ボタンを押さなくても入力した時点でViewModelに渡る
        verify { mockViewModel.updateSearchQuery("ガン") }
    }

    @Test
    fun trackScreen_検索欄の閉じるボタン_キーワードを消す() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(filterState = FilterState(searchQuery = "ガンダム"))
        every { mockViewModel.uiState } returns MutableStateFlow(state)

        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }

        // Act
        composeTestRule.onNodeWithContentDescription("検索を閉じる").performClick()

        // Assert
        verify { mockViewModel.updateSearchQuery("") }
    }

    @Test
    fun trackScreen_フィルターシート表示_放送済のみ表示トグルが出る() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(isFilterVisible = true)
        every { mockViewModel.uiState } returns MutableStateFlow(state)
        every { mockViewModel.previewCount(any()) } returns 5

        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }
        composeTestRule.waitForIdle()

        // Assert - 「放送済のみ表示」トグルが表示される（デフォルトはON）
        composeTestRule.onNodeWithText("放送済のみ表示").assertIsDisplayed()

        // Act - トグルをOFFにして適用
        composeTestRule.onNodeWithText("放送済のみ表示").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("5件を表示").performClick()
        composeTestRule.waitForIdle()

        // Assert - showOnlyAired=false でupdateFilterが呼ばれる
        verify { mockViewModel.updateFilter(match { !it.showOnlyAired }) }
    }

    @Test
    fun trackScreen_フィルターシート表示_並び順チップが出る() {
        // Arrange
        val mockViewModel = mockk<TrackViewModel>(relaxed = true)
        val state = TrackUiState(isFilterVisible = true)
        every { mockViewModel.uiState } returns MutableStateFlow(state)
        every { mockViewModel.previewCount(any()) } returns 5

        composeTestRule.setContent {
            TrackScreen(
                viewModel = mockViewModel,
                uiState = state,
                onRecordEpisode = { _, _, _ -> },
                onMenuClick = {},
                onRefresh = {}
            )
        }
        composeTestRule.waitForIdle()

        // Assert - 並び順チップが表示される
        composeTestRule.onNodeWithText("並び順").assertIsDisplayed()
        composeTestRule.onNodeWithText("昇順").assertIsDisplayed()
        composeTestRule.onNodeWithText("降順").assertIsDisplayed()

        // Act - 降順に切り替えて適用
        composeTestRule.onNodeWithText("降順").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("5件を表示").performClick()
        composeTestRule.waitForIdle()

        // Assert - sortOrder=START_TIME_DESC でupdateFilterが呼ばれる
        verify { mockViewModel.updateFilter(match { it.sortOrder == SortOrder.START_TIME_DESC }) }
    }
}
