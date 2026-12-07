package com.zelretch.aniiiiict.ui.stats

import com.zelretch.aniiiiict.domain.stats.WatchCount
import com.zelretch.aniiiiict.domain.stats.WatchStats
import com.zelretch.aniiiiict.domain.stats.YearCount
import com.zelretch.aniiiiict.domain.usecase.GetWatchStatsUseCase
import com.zelretch.aniiiiict.domain.usecase.SyncWatchRecordsUseCase
import com.zelretch.aniiiiict.domain.usecase.SyncWatchedWorksUseCase
import com.zelretch.aniiiiict.ui.base.ErrorMapper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@DisplayName("StatsViewModel")
class StatsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var getWatchStatsUseCase: GetWatchStatsUseCase
    private lateinit var syncWatchRecordsUseCase: SyncWatchRecordsUseCase
    private lateinit var syncWatchedWorksUseCase: SyncWatchedWorksUseCase
    private lateinit var errorMapper: ErrorMapper

    private val stats = WatchStats(
        total = WatchCount(episodes = 30, works = 4),
        yearly = listOf(YearCount(2025, WatchCount(10, 2)), YearCount(2026, WatchCount(20, 3))),
        monthlyByYear = mapOf(
            2025 to List(WatchStats.MONTHS_IN_YEAR) { if (it == 0) WatchCount(10, 2) else WatchCount.ZERO },
            2026 to List(WatchStats.MONTHS_IN_YEAR) { if (it == 11) WatchCount(20, 3) else WatchCount.ZERO }
        )
    )

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(dispatcher)
        getWatchStatsUseCase = mockk()
        syncWatchRecordsUseCase = mockk()
        syncWatchedWorksUseCase = mockk()
        coEvery { syncWatchedWorksUseCase() } returns Result.success(Unit)
        errorMapper = mockk()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = StatsViewModel(
        getWatchStatsUseCase,
        syncWatchRecordsUseCase,
        syncWatchedWorksUseCase,
        errorMapper
    )

    @Test
    @DisplayName("取り込み中も、取り込み済みの統計をすぐに出す")
    fun showsCachedStatsWhileSyncing() = runTest(dispatcher) {
        // Given
        val syncDone = CompletableDeferred<Result<Unit>>()
        coEvery { getWatchStatsUseCase(any()) } returns stats
        coEvery { syncWatchRecordsUseCase(any()) } coAnswers { syncDone.await() }

        // When
        val viewModel = createViewModel()

        // Then
        val state = viewModel.uiState.value
        assertEquals(stats, state.stats)
        assertEquals(2026, state.selectedYear)
        assertTrue(state.isSyncing)

        syncDone.complete(Result.success(Unit))
        assertFalse(viewModel.uiState.value.isSyncing)
    }

    @Test
    @DisplayName("取り込みが終わると、最新の統計で出し直す")
    fun reloadsStatsAfterSync() = runTest(dispatcher) {
        // Given
        coEvery { getWatchStatsUseCase(any()) } returnsMany listOf(WatchStats.EMPTY, stats)
        coEvery { syncWatchRecordsUseCase(any()) } returns Result.success(Unit)

        // When
        val viewModel = createViewModel()

        // Then
        val state = viewModel.uiState.value
        assertEquals(stats, state.stats)
        assertEquals(2026, state.selectedYear)
        assertFalse(state.isSyncing)
        assertNull(state.error)
    }

    @Test
    @DisplayName("取り込みの進み具合を状態に反映する")
    fun reportsSyncProgress() = runTest(dispatcher) {
        // Given
        val syncDone = CompletableDeferred<Result<Unit>>()
        coEvery { getWatchStatsUseCase(any()) } returns WatchStats.EMPTY
        coEvery { syncWatchRecordsUseCase(any()) } coAnswers {
            firstArg<(Int, Int) -> Unit>().invoke(100, 250)
            syncDone.await()
        }

        // When
        val viewModel = createViewModel()

        // Then
        assertEquals(SyncProgress(100, 250), viewModel.uiState.value.syncProgress)
        syncDone.complete(Result.success(Unit))
        assertNull(viewModel.uiState.value.syncProgress)
    }

    @Test
    @DisplayName("取り込みに失敗したらエラーを出し、取り込み済みの統計は残す")
    fun keepsStatsOnSyncFailure() = runTest(dispatcher) {
        // Given
        val error = IOException("offline")
        coEvery { getWatchStatsUseCase(any()) } returns stats
        coEvery { syncWatchRecordsUseCase(any()) } returns Result.failure(error)
        every { errorMapper.toUserMessage(error, any()) } returns "ネットワークに接続できません"

        // When
        val viewModel = createViewModel()

        // Then
        val state = viewModel.uiState.value
        assertEquals("ネットワークに接続できません", state.error)
        assertEquals(stats, state.stats)
        assertFalse(state.isSyncing)
    }

    @Test
    @DisplayName("再試行するとエラーを消して取り込み直す")
    fun refreshRetriesSync() = runTest(dispatcher) {
        // Given
        val error = IOException("offline")
        coEvery { getWatchStatsUseCase(any()) } returns stats
        coEvery { syncWatchRecordsUseCase(any()) } returnsMany listOf(Result.failure(error), Result.success(Unit))
        every { errorMapper.toUserMessage(error, any()) } returns "ネットワークに接続できません"
        val viewModel = createViewModel()

        // When
        viewModel.refresh()

        // Then
        assertNull(viewModel.uiState.value.error)
        coVerify(exactly = 2) { syncWatchRecordsUseCase(any()) }
    }

    @Test
    @DisplayName("集計にある年を選ぶと月別の年が切り替わり、ない年は無視する")
    fun selectYearOnlyAcceptsKnownYears() = runTest(dispatcher) {
        // Given
        coEvery { getWatchStatsUseCase(any()) } returns stats
        coEvery { syncWatchRecordsUseCase(any()) } returns Result.success(Unit)
        val viewModel = createViewModel()

        // When
        viewModel.selectYear(2025)
        viewModel.selectYear(2010)

        // Then
        assertEquals(2025, viewModel.uiState.value.selectedYear)
    }

    @Test
    @DisplayName("取り込み後も、選んでいた年をそのまま残す")
    fun keepsSelectedYearAfterRefresh() = runTest(dispatcher) {
        // Given
        coEvery { getWatchStatsUseCase(any()) } returns stats
        coEvery { syncWatchRecordsUseCase(any()) } returns Result.success(Unit)
        val viewModel = createViewModel()
        viewModel.selectYear(2025)

        // When
        viewModel.refresh()

        // Then
        assertEquals(2025, viewModel.uiState.value.selectedYear)
    }

    @Test
    @DisplayName("グラフに出す値を作品数に切り替えられる")
    fun selectMetricSwitchesToWorks() = runTest(dispatcher) {
        // Given
        coEvery { getWatchStatsUseCase(any()) } returns stats
        coEvery { syncWatchRecordsUseCase(any()) } returns Result.success(Unit)
        val viewModel = createViewModel()

        // When
        viewModel.selectMetric(StatsMetric.WORKS)

        // Then
        assertEquals(StatsMetric.WORKS, viewModel.uiState.value.metric)
    }

    @Test
    @DisplayName("「見た」の作品の取り込みに失敗してもエラーを出す")
    fun showsErrorWhenWatchedWorksSyncFails() = runTest(dispatcher) {
        // Given
        val error = IOException("offline")
        coEvery { getWatchStatsUseCase(any()) } returns stats
        coEvery { syncWatchRecordsUseCase(any()) } returns Result.success(Unit)
        coEvery { syncWatchedWorksUseCase() } returns Result.failure(error)
        every { errorMapper.toUserMessage(error, any()) } returns "ネットワークに接続できません"

        // When
        val viewModel = createViewModel()

        // Then
        assertEquals("ネットワークに接続できません", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isSyncing)
    }
}
