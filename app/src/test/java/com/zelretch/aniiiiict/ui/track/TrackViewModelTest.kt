package com.zelretch.aniiiiict.ui.track

import android.content.Context
import app.cash.turbine.test
import com.annict.type.SeasonName
import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.datastore.FilterPreferences
import com.zelretch.aniiiiict.data.model.Channel
import com.zelretch.aniiiiict.data.model.Episode
import com.zelretch.aniiiiict.data.model.Program
import com.zelretch.aniiiiict.data.model.ProgramWithWork
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.domain.filter.AvailableFilters
import com.zelretch.aniiiiict.domain.filter.FilterState
import com.zelretch.aniiiiict.domain.usecase.BulkRecordEpisodesUseCase
import com.zelretch.aniiiiict.domain.usecase.BulkRecordResult
import com.zelretch.aniiiiict.domain.usecase.FilterProgramsUseCase
import com.zelretch.aniiiiict.domain.usecase.JudgeFinaleResult
import com.zelretch.aniiiiict.domain.usecase.JudgeFinaleUseCase
import com.zelretch.aniiiiict.domain.usecase.LoadProgramsUseCase
import com.zelretch.aniiiiict.domain.usecase.UpdateViewStateUseCase
import com.zelretch.aniiiiict.domain.usecase.WatchEpisodeUseCase
import com.zelretch.aniiiiict.ui.base.ErrorMapper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
@DisplayName("TrackViewModel")
class TrackViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val filterStateFlow = MutableStateFlow(FilterState())
    private lateinit var filterPreferences: FilterPreferences
    private lateinit var loadProgramsUseCase: LoadProgramsUseCase
    private lateinit var watchEpisodeUseCase: WatchEpisodeUseCase
    private lateinit var bulkRecordEpisodesUseCase: BulkRecordEpisodesUseCase
    private lateinit var updateViewStateUseCase: UpdateViewStateUseCase
    private lateinit var filterProgramsUseCase: FilterProgramsUseCase
    private lateinit var judgeFinaleUseCase: JudgeFinaleUseCase
    private lateinit var errorMapper: ErrorMapper
    private lateinit var programFilterManager: ProgramFilterManager
    private lateinit var viewModel: TrackViewModel

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(dispatcher)

        filterPreferences = mockk {
            every { filterState } returns filterStateFlow
        }
        loadProgramsUseCase = mockk()
        watchEpisodeUseCase = mockk()
        bulkRecordEpisodesUseCase = mockk()
        updateViewStateUseCase = mockk()
        filterProgramsUseCase = mockk()
        judgeFinaleUseCase = mockk()
        errorMapper = mockk(relaxed = true)
        mockk<Context>(relaxed = true)

        // デフォルトで空リストを返すflow
        coEvery { loadProgramsUseCase.invoke() } returns Result.success(emptyList())
        every { filterProgramsUseCase.invoke(any(), any()) } answers { firstArg() }
        every { filterProgramsUseCase.extractAvailableFilters(any()) } returns AvailableFilters(
            emptyList(),
            emptyList(),
            emptyList(),
            emptyList()
        )

        programFilterManager = mockk<ProgramFilterManager>(relaxed = true) {
            every { filterState } returns filterPreferences.filterState
            every { filterPrograms(any(), any()) } answers { firstArg() }
            every { extractAvailableFilters(any()) } returns AvailableFilters(
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList()
            )
        }
        viewModel = TrackViewModel(
            loadProgramsUseCase,
            watchEpisodeUseCase,
            bulkRecordEpisodesUseCase,
            updateViewStateUseCase,
            programFilterManager,
            judgeFinaleUseCase,
            errorMapper
        )
        dispatcher.scheduler.advanceUntilIdle()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Nested
    @DisplayName("プログラム一覧ロード")
    inner class LoadPrograms {

        @Test
        @DisplayName("正常にロードできる場合UIStateにプログラムがセットされる")
        fun onSuccess() = runTest(dispatcher) {
            // Given
            val fakePrograms = listOf<ProgramWithWork>(mockk(relaxed = true))
            coEvery { loadProgramsUseCase.invoke() } returns Result.success(fakePrograms)
            every { filterProgramsUseCase.invoke(any(), any()) } returns fakePrograms
            every { filterProgramsUseCase.extractAvailableFilters(any()) } returns AvailableFilters(
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList()
            )

            // When
            filterStateFlow.value = filterStateFlow.value.copy(selectedMedia = setOf("dummy"))
            dispatcher.scheduler.advanceUntilIdle()

            // Then
            val updated = viewModel.uiState.value
            assertEquals(fakePrograms, updated.programs)
            assertFalse(updated.isLoading)
            assertNull(updated.error)
        }

        @Test
        @DisplayName("例外が発生する場合UIStateにエラーがセットされる")
        fun onException() = runTest(dispatcher) {
            // Given
            every { errorMapper.toUserMessage(any(), any()) } returns "処理中にエラーが発生しました"
            coEvery { loadProgramsUseCase.invoke() } returns Result.failure(LoadProgramsException("error"))

            // When
            filterStateFlow.value = filterStateFlow.value.copy(selectedMedia = setOf("dummy-error"))
            dispatcher.scheduler.advanceUntilIdle()

            // Then
            val errorState = viewModel.uiState.value
            assertFalse(errorState.isLoading)
            assertEquals("処理中にエラーが発生しました", errorState.error)
        }
    }

    @Nested
    @DisplayName("検索キーワードの入力")
    inner class SearchQueryInput {

        @Test
        @DisplayName("入力するとその場で一覧が絞り込まれる")
        fun filtersImmediately() = runTest(dispatcher) {
            // When
            viewModel.updateSearchQuery("フリーレン")

            // Then
            assertEquals("フリーレン", viewModel.uiState.value.filterState.searchQuery)
            verify { programFilterManager.filterPrograms(any(), match { it.searchQuery == "フリーレン" }) }
        }

        @Test
        @DisplayName("保存は打ち終わってから最後のキーワードで1回だけ行う")
        fun savesOnceAfterTyping() = runTest(dispatcher) {
            // When
            viewModel.updateSearchQuery("フ")
            viewModel.updateSearchQuery("フリ")
            viewModel.updateSearchQuery("フリー")
            dispatcher.scheduler.advanceUntilIdle()

            // Then
            coVerify(exactly = 1) { programFilterManager.updateFilterState(any()) }
            coVerify { programFilterManager.updateFilterState(match { it.searchQuery == "フリー" }) }
        }

        @Test
        @DisplayName("保存済みの値が入力より遅れて届いてもキーワードは巻き戻らない")
        fun staleSavedQueryDoesNotOverwrite() = runTest(dispatcher) {
            // Given - 一覧を読み込み済みにする
            coEvery { loadProgramsUseCase.invoke() } returns Result.success(listOf(createTestProgram("w1", "e1")))
            filterStateFlow.value = FilterState(selectedMedia = setOf("TV"))
            dispatcher.scheduler.advanceUntilIdle()

            // When - 「フリ」まで打った後に、ひとつ前の「フ」の保存値が届く
            viewModel.updateSearchQuery("フリ")
            filterStateFlow.value = FilterState(selectedMedia = setOf("TV"), searchQuery = "フ")

            // Then
            assertEquals("フリ", viewModel.uiState.value.filterState.searchQuery)
            assertEquals(setOf("TV"), viewModel.uiState.value.filterState.selectedMedia)
        }

        @Test
        @DisplayName("検索専用モードは打ち直しても保たれ、キーワードを空にすると解除される")
        fun searchOnlyModeKeptWhileTyping() = runTest(dispatcher) {
            // Given
            filterStateFlow.value = FilterState(searchQuery = "テスト", showOnlyAired = true)
            dispatcher.scheduler.advanceUntilIdle()
            viewModel.toggleSearchOnlyMode()

            // When / Then
            viewModel.updateSearchQuery("テス")
            assertEquals(true, viewModel.uiState.value.isSearchOnlyMode)
            verify { programFilterManager.filterPrograms(any(), match { it.searchQuery == "テス" && !it.showOnlyAired }) }

            viewModel.updateSearchQuery("")
            assertEquals(false, viewModel.uiState.value.isSearchOnlyMode)
        }
    }

    @Nested
    @DisplayName("タイトル検索のみモード")
    inner class SearchOnlyMode {

        @Test
        @DisplayName("toggleSearchOnlyModeでモードがオンになる")
        fun toggleOn() = runTest(dispatcher) {
            // Given
            val programs = listOf<ProgramWithWork>(mockk(relaxed = true))
            coEvery { loadProgramsUseCase.invoke() } returns Result.success(programs)
            filterStateFlow.value = FilterState(
                searchQuery = "テスト",
                selectedStatus = setOf(com.annict.type.StatusState.WATCHING)
            )
            dispatcher.scheduler.advanceUntilIdle()

            // When
            viewModel.toggleSearchOnlyMode()

            // Then
            assertEquals(true, viewModel.uiState.value.isSearchOnlyMode)
        }

        @Test
        @DisplayName("toggleSearchOnlyModeを2回呼ぶとオフに戻る")
        fun toggleOffAfterOn() = runTest(dispatcher) {
            // Given
            coEvery { loadProgramsUseCase.invoke() } returns Result.success(emptyList())
            dispatcher.scheduler.advanceUntilIdle()

            // When
            viewModel.toggleSearchOnlyMode()
            viewModel.toggleSearchOnlyMode()

            // Then
            assertEquals(false, viewModel.uiState.value.isSearchOnlyMode)
        }

        @Test
        @DisplayName("searchQueryをクリアするとisSearchOnlyModeがfalseにリセットされる")
        fun clearedSearchResetsMode() = runTest(dispatcher) {
            // Given
            coEvery { loadProgramsUseCase.invoke() } returns Result.success(emptyList())
            filterStateFlow.value = FilterState(searchQuery = "テスト")
            dispatcher.scheduler.advanceUntilIdle()
            viewModel.toggleSearchOnlyMode()
            assertEquals(true, viewModel.uiState.value.isSearchOnlyMode)

            // When
            viewModel.updateFilter(FilterState(searchQuery = ""))

            // Then
            assertEquals(false, viewModel.uiState.value.isSearchOnlyMode)
        }

        @Test
        @DisplayName("toggleSearchOnlyModeを有効にするとshowOnlyAiredも無効化されてフィルタされる")
        fun toggleOnDisablesShowOnlyAired() = runTest(dispatcher) {
            // Given - 「放送済のみ表示」がONのまま検索専用モードに切り替える
            coEvery { loadProgramsUseCase.invoke() } returns Result.success(emptyList())
            filterStateFlow.value = FilterState(
                searchQuery = "テスト",
                selectedStatus = setOf(StatusState.WATCHING),
                showOnlyAired = true
            )
            dispatcher.scheduler.advanceUntilIdle()

            // When
            viewModel.toggleSearchOnlyMode()
            dispatcher.scheduler.advanceUntilIdle()

            // Then - 未放送作品も検索でヒットするよう showOnlyAired=false でフィルタされる
            verify {
                programFilterManager.filterPrograms(
                    any(),
                    match { !it.showOnlyAired && it.searchQuery == "テスト" }
                )
            }
        }

        @Test
        @DisplayName("検索専用モード中にフィルターを明示的に適用するとisSearchOnlyModeが解除される")
        fun updateFilterWhileSearchOnlyModeResetsMode() = runTest(dispatcher) {
            // Given - 検索専用モードがオンの状態
            coEvery { loadProgramsUseCase.invoke() } returns Result.success(emptyList())
            filterStateFlow.value = FilterState(searchQuery = "テスト", showOnlyAired = true)
            dispatcher.scheduler.advanceUntilIdle()
            viewModel.toggleSearchOnlyMode()
            assertEquals(true, viewModel.uiState.value.isSearchOnlyMode)

            // When - ボトムシートで放送済のみ表示をOFFにして明示的に適用
            val explicitFilter = FilterState(searchQuery = "テスト", showOnlyAired = false)
            viewModel.updateFilter(explicitFilter)

            // Then - 検索専用モードは解除され、ユーザーが指定した通りのFilterStateでフィルタされる
            assertEquals(false, viewModel.uiState.value.isSearchOnlyMode)
            verify { programFilterManager.filterPrograms(any(), explicitFilter) }
        }
    }

    @Nested
    @DisplayName("フィナーレ判定ロジック")
    inner class FinaleJudgment {

        @Test
        @DisplayName("最終話を記録し確認ダイアログでいいえを選択するとステータスは更新されずダイアログが閉じる")
        fun finaleDialogNo() = runTest {
            // Given
            val workId = "work-finale-no"
            val episodeId = "ep-final-12-no"
            val fakePrograms = createTestProgram(workId, episodeId)
            coEvery { loadProgramsUseCase() } returns Result.success(listOf(fakePrograms))
            coEvery { watchEpisodeUseCase.invoke(any(), any(), any()) } returns Result.success(Unit)
            coEvery { judgeFinaleUseCase.invoke(any(), any(), any()) } returns JudgeFinaleResult(
                com.zelretch.aniiiiict.domain.usecase.FinaleState.FINALE_CONFIRMED
            )

            // When & Then
            viewModel.uiState.test {
                skipItems(1)
                viewModel.refresh()

                viewModel.recordEpisode(episodeId, workId, StatusState.WATCHING)

                // 最終話判定と一覧リフレッシュは並列に走るため、確認ダイアログ表示状態になるまで待つ
                var finaleConfirmationState = awaitItem()
                while (finaleConfirmationState.showFinaleConfirmationForWorkId == null) {
                    finaleConfirmationState = awaitItem()
                }
                assertEquals(workId, finaleConfirmationState.showFinaleConfirmationForWorkId)
                // 単話記録でも次の話の有無（Annict の nextEpisode）を判定に渡す
                coVerify { judgeFinaleUseCase.invoke(1, 123, false) }

                viewModel.dismissFinaleConfirmation()

                assertNull(expectMostRecentItem().showFinaleConfirmationForWorkId)

                coVerify(exactly = 0) { updateViewStateUseCase.invoke(any(), any()) }
            }
        }

        @Test
        @DisplayName("フィナーレ判定に失敗した場合フィナーレ確認は表示されずステータス更新もされない")
        fun finaleJudgmentFailure() = runTest {
            // Given
            val workId = "work-unk-ep"
            val episodeId = "ep5"
            val fakePrograms = createTestProgram(workId, episodeId)

            coEvery { loadProgramsUseCase() } returns Result.success(listOf(fakePrograms))
            coEvery { watchEpisodeUseCase.invoke(any(), any(), any()) } returns Result.success(Unit)
            coEvery { judgeFinaleUseCase.invoke(any(), any(), any()) } returns JudgeFinaleResult(
                com.zelretch.aniiiiict.domain.usecase.FinaleState.UNKNOWN
            )

            // When & Then
            viewModel.uiState.test {
                skipItems(1)
                viewModel.refresh()
                viewModel.recordEpisode(episodeId, workId, StatusState.WATCHING)

                skipItems(1)
                awaitItem() // isLoading=true
                val finalState = awaitItem() // isLoading=false
                assertFalse(finalState.isLoading)
                assertNull(finalState.showFinaleConfirmationForWorkId)

                coVerify(exactly = 0) { updateViewStateUseCase.invoke(any(), any()) }
            }
        }

        @Test
        @DisplayName("フィナーレ判定UNKNOWNの場合ステータス更新されない")
        fun finaleUnknown() = runTest {
            // Given
            val workId = "work1"
            val episodeId = "ep1"
            val fakePrograms = createTestProgram(workId, episodeId)

            coEvery { loadProgramsUseCase() } returns Result.success(listOf(fakePrograms))
            coEvery { watchEpisodeUseCase.invoke(any(), any(), any()) } returns Result.success(Unit)
            coEvery { judgeFinaleUseCase.invoke(any(), any(), any()) } returns JudgeFinaleResult(
                com.zelretch.aniiiiict.domain.usecase.FinaleState.UNKNOWN
            )

            // When & Then
            viewModel.uiState.test {
                skipItems(1)
                viewModel.refresh()

                viewModel.recordEpisode(episodeId, workId, StatusState.WATCHING)

                skipItems(1)
                awaitItem() // isLoading=true
                val finalState = awaitItem() // isLoading=false
                assertFalse(finalState.isLoading)
                assertNull(finalState.showFinaleConfirmationForWorkId)

                coVerify(exactly = 0) { updateViewStateUseCase.invoke(any(), any()) }
            }
        }
    }

    @Nested
    @DisplayName("まとめて記録")
    inner class BulkRecord {

        @Test
        @DisplayName("bulkRecordUpToで指定indexまでのエピソードがまとめて記録される")
        fun bulkRecordUpTo() = runTest {
            // Given - 3話分の未視聴プログラム
            val work = Work(id = "work1", title = "T", viewerStatusState = StatusState.WATCHING)
            val programs = (0..2).map { i ->
                Program("p$i", LocalDateTime.now(), Channel("ch"), Episode(id = "ep$i", number = i + 1))
            }
            val pww = ProgramWithWork(programs = programs, work = work)
            coEvery { loadProgramsUseCase() } returns Result.success(listOf(pww))
            coEvery { bulkRecordEpisodesUseCase(any(), any(), any(), any(), any()) } returns
                Result.success(BulkRecordResult())

            // When - index1まで（ep0, ep1）
            viewModel.refresh()
            dispatcher.scheduler.advanceUntilIdle()
            viewModel.bulkRecordUpTo(pww, 1)
            dispatcher.scheduler.advanceUntilIdle()

            // Then
            coVerify {
                bulkRecordEpisodesUseCase(
                    listOf("ep0", "ep1"),
                    "work1",
                    StatusState.WATCHING,
                    any(),
                    any()
                )
            }
        }

        @Test
        @DisplayName("記録処理が完了する前に連打しても2回目は弾かれ記録は1度だけ実行される")
        fun bulkRecordUpToIgnoresDoubleTap() = runTest {
            // Given
            val work = Work(id = "work1", title = "T", viewerStatusState = StatusState.WATCHING)
            val programs = (0..2).map { i ->
                Program("p$i", LocalDateTime.now(), Channel("ch"), Episode(id = "ep$i", number = i + 1))
            }
            val pww = ProgramWithWork(programs = programs, work = work)
            coEvery { loadProgramsUseCase() } returns Result.success(listOf(pww))
            // 1回目の記録が完了しないよう保留させ、処理中に2回目を叩く
            val gate = CompletableDeferred<Unit>()
            coEvery { bulkRecordEpisodesUseCase(any(), any(), any(), any(), any()) } coAnswers {
                gate.await()
                Result.success(BulkRecordResult())
            }

            viewModel.refresh()
            dispatcher.scheduler.advanceUntilIdle()

            // When - 1回目は処理中のまま、続けて2回目をタップ
            viewModel.bulkRecordUpTo(pww, 1)
            viewModel.bulkRecordUpTo(pww, 1)
            gate.complete(Unit)
            dispatcher.scheduler.advanceUntilIdle()

            // Then - 記録は1度だけ
            coVerify(exactly = 1) { bulkRecordEpisodesUseCase(any(), any(), any(), any(), any()) }
        }
    }
}

private fun createTestProgram(workId: String, episodeId: String): ProgramWithWork {
    val work = Work(
        id = workId,
        title = "Test Anime",
        seasonName = SeasonName.SPRING,
        seasonYear = 2024,
        media = "TV",
        mediaText = "TV",
        viewerStatusState = StatusState.WATCHING,
        malAnimeId = "123"
    )
    val episode = Episode(
        id = episodeId,
        title = "Episode Title",
        numberText = "1",
        number = 1
    )
    val program = Program(
        id = "prog1",
        startedAt = LocalDateTime.now(),
        channel = Channel(name = "Channel"),
        episode = episode
    )
    return ProgramWithWork(
        programs = listOf(program),
        work = work
    )
}

private class LoadProgramsException(message: String) : RuntimeException(message)
