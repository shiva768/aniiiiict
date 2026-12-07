package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.local.WatchedWorkDao
import com.zelretch.aniiiiict.data.local.WatchedWorkEntity
import com.zelretch.aniiiiict.data.model.WatchedWork
import com.zelretch.aniiiiict.data.model.WatchedWorksPage
import com.zelretch.aniiiiict.data.repository.AnnictRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.Instant

@DisplayName("SyncWatchedWorksUseCase")
class SyncWatchedWorksUseCaseTest {

    private val repository = mockk<AnnictRepository>()
    private val watchedWorkDao = mockk<WatchedWorkDao>(relaxed = true)
    private val useCase = SyncWatchedWorksUseCase(repository, watchedWorkDao)

    private val watchedAt = Instant.parse("2026-01-01T00:00:00Z")

    private fun page(total: Int, workIds: List<String>, nextCursor: String? = null) = WatchedWorksPage(
        totalCount = total,
        works = workIds.map { WatchedWork(it, watchedAt) },
        hasNextPage = nextCursor != null,
        endCursor = nextCursor
    )

    @Test
    @DisplayName("取り込み済みの数が Annict と同じなら、残りのページは取得しない")
    fun skipsWhenCountMatches() = runTest {
        // Given
        coEvery { repository.getWatchedWorks(null) } returns
            Result.success(page(total = 3, workIds = listOf("w1", "w2"), nextCursor = "c1"))
        coEvery { watchedWorkDao.count() } returns 3

        // When
        val result = useCase()

        // Then
        assertTrue(result.isSuccess)
        coVerify(exactly = 0) { repository.getWatchedWorks("c1") }
        coVerify(exactly = 0) { watchedWorkDao.replaceAll(any()) }
    }

    @Test
    @DisplayName("数が違えば全ページを取得して置き換える")
    fun refetchesAllWhenCountDiffers() = runTest {
        // Given
        coEvery { repository.getWatchedWorks(null) } returns
            Result.success(page(total = 3, workIds = listOf("w1", "w2"), nextCursor = "c1"))
        coEvery { repository.getWatchedWorks("c1") } returns Result.success(page(total = 3, workIds = listOf("w3")))
        coEvery { watchedWorkDao.count() } returns 0

        // When
        val result = useCase()

        // Then
        assertTrue(result.isSuccess)
        val millis = watchedAt.toEpochMilli()
        coVerify(exactly = 1) {
            watchedWorkDao.replaceAll(
                listOf("w1", "w2", "w3").map { WatchedWorkEntity(it, millis) }
            )
        }
    }

    @Test
    @DisplayName("取得に失敗したら失敗を返し、取り込み済みの分は残す")
    fun returnsFailureWhenFetchFails() = runTest {
        // Given
        coEvery { repository.getWatchedWorks(null) } returns Result.failure(IOException("offline"))

        // When
        val result = useCase()

        // Then
        assertTrue(result.isFailure)
        coVerify(exactly = 0) { watchedWorkDao.replaceAll(any()) }
    }
}
