package com.zelretch.aniiiiict.ui.search

import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.data.model.WorksPage
import com.zelretch.aniiiiict.domain.usecase.SearchWorksUseCase
import com.zelretch.aniiiiict.ui.base.ErrorMapper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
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

@OptIn(ExperimentalCoroutinesApi::class)
@DisplayName("SearchViewModel")
class SearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var searchWorksUseCase: SearchWorksUseCase
    private lateinit var errorMapper: ErrorMapper

    private fun work(id: String) = Work(id = id, title = "作品$id", viewerStatusState = StatusState.NO_STATE)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(dispatcher)
        searchWorksUseCase = mockk()
        errorMapper = mockk()
        every { errorMapper.toUserMessage(any(), any()) } returns "エラー"
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    @DisplayName("開くと今のシーズンの作品を読み込む")
    fun loadsCurrentSeasonOnInit() = runTest(dispatcher) {
        coEvery { searchWorksUseCase("", any(), null) } returns
            Result.success(WorksPage(listOf(work("1")), hasNextPage = true, endCursor = "c1"))

        val viewModel = SearchViewModel(searchWorksUseCase, errorMapper)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("1"), state.works.map { it.id })
        assertTrue(state.hasNextPage)
        assertFalse(state.isLoading)
        assertFalse(state.isTitleSearch)
    }

    @Test
    @DisplayName("シーズンを切り替えるとそのシーズンで探し直す")
    fun changeSeason() = runTest(dispatcher) {
        coEvery { searchWorksUseCase(any(), any(), any()) } returns
            Result.success(WorksPage(emptyList(), hasNextPage = false, endCursor = null))
        val viewModel = SearchViewModel(searchWorksUseCase, errorMapper)
        advanceUntilIdle()
        val initial = viewModel.uiState.value.season

        viewModel.previousSeason()
        advanceUntilIdle()

        assertEquals(initial.previous(), viewModel.uiState.value.season)
        coVerify { searchWorksUseCase("", initial.previous(), null) }
    }

    @Test
    @DisplayName("入力が止まってからタイトルで探し、途中の入力では探さない")
    fun debounceQuery() = runTest(dispatcher) {
        coEvery { searchWorksUseCase(any(), any(), any()) } returns
            Result.success(WorksPage(listOf(work("2")), hasNextPage = false, endCursor = null))
        val viewModel = SearchViewModel(searchWorksUseCase, errorMapper)
        advanceUntilIdle()

        viewModel.updateQuery("フ")
        advanceTimeBy(SearchViewModel.SEARCH_DEBOUNCE_MILLIS / 2)
        viewModel.updateQuery("フリーレン")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isTitleSearch)
        coVerify(exactly = 0) { searchWorksUseCase("フ", any(), any()) }
        coVerify(exactly = 1) { searchWorksUseCase("フリーレン", any(), null) }
    }

    @Test
    @DisplayName("もっと見るで続きを後ろに足す")
    fun loadMoreAppends() = runTest(dispatcher) {
        coEvery { searchWorksUseCase("", any(), null) } returns
            Result.success(WorksPage(listOf(work("1")), hasNextPage = true, endCursor = "c1"))
        coEvery { searchWorksUseCase("", any(), "c1") } returns
            Result.success(WorksPage(listOf(work("2")), hasNextPage = false, endCursor = null))
        val viewModel = SearchViewModel(searchWorksUseCase, errorMapper)
        advanceUntilIdle()

        viewModel.loadMore()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("1", "2"), state.works.map { it.id })
        assertFalse(state.hasNextPage)
        assertFalse(state.isLoadingMore)
    }

    @Test
    @DisplayName("失敗したらエラーを出し、再試行で探し直す")
    fun errorAndRetry() = runTest(dispatcher) {
        coEvery { searchWorksUseCase(any(), any(), any()) } returns Result.failure(RuntimeException("boom"))
        val viewModel = SearchViewModel(searchWorksUseCase, errorMapper)
        advanceUntilIdle()
        assertEquals("エラー", viewModel.uiState.value.error)

        coEvery { searchWorksUseCase(any(), any(), any()) } returns
            Result.success(WorksPage(listOf(work("3")), hasNextPage = false, endCursor = null))
        viewModel.retry()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.error)
        assertEquals(listOf("3"), viewModel.uiState.value.works.map { it.id })
    }
}
