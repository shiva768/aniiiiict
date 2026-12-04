package com.zelretch.aniiiiict.domain.usecase

import com.annict.type.SeasonName
import com.zelretch.aniiiiict.data.model.WorksPage
import com.zelretch.aniiiiict.data.repository.AnnictRepository
import com.zelretch.aniiiiict.domain.season.AnimeSeason
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("SearchWorksUseCase")
class SearchWorksUseCaseTest {

    private lateinit var repository: AnnictRepository
    private lateinit var useCase: SearchWorksUseCase
    private val season = AnimeSeason(2026, SeasonName.AUTUMN)
    private val emptyPage = WorksPage(emptyList(), hasNextPage = false, endCursor = null)

    @BeforeEach
    fun setup() {
        repository = mockk()
        useCase = SearchWorksUseCase(repository)
        coEvery { repository.searchWorks(any(), any(), any()) } returns Result.success(emptyPage)
    }

    @Test
    @DisplayName("タイトルが空ならシーズンで探す")
    fun blankTitleSearchesSeason() = runTest {
        val result = useCase("  ", season)

        assertTrue(result.isSuccess)
        coVerify { repository.searchWorks(null, listOf("2026-autumn"), null) }
    }

    @Test
    @DisplayName("タイトルがあれば前後の空白を除いてタイトルで探す（シーズンでは絞らない）")
    fun titleSearchesAll() = runTest {
        useCase(" フリーレン ", season, after = "cursor1")

        coVerify { repository.searchWorks(listOf("フリーレン"), null, "cursor1") }
    }
}
