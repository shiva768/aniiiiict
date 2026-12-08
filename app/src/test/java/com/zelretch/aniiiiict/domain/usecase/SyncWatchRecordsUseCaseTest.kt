package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.local.WatchRecordDao
import com.zelretch.aniiiiict.data.local.WatchRecordEntity
import com.zelretch.aniiiiict.data.model.RecordTimestamp
import com.zelretch.aniiiiict.data.model.RecordTimestampsPage
import com.zelretch.aniiiiict.data.repository.AnnictRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.Instant

@DisplayName("SyncWatchRecordsUseCase")
class SyncWatchRecordsUseCaseTest {

    private val repository = mockk<AnnictRepository>()
    private val watchRecordDao = mockk<WatchRecordDao>(relaxed = true)
    private val useCase = SyncWatchRecordsUseCase(repository, watchRecordDao)

    private fun record(id: String) = RecordTimestamp(id, Instant.parse("2026-01-01T00:00:00Z"))

    private fun page(total: Int, ids: List<String>, nextCursor: String? = null) = RecordTimestampsPage(
        totalCount = total,
        timestamps = ids.map(::record),
        hasNextPage = nextCursor != null,
        endCursor = nextCursor
    )

    @Test
    @DisplayName("取り込み済みの記録に当たったら、それより古いページは取得しない")
    fun stopsAtKnownRecord() = runTest {
        // Given
        coEvery { watchRecordDao.getAllIds() } returns listOf("r2", "r1")
        coEvery { repository.getRecordTimestamps(null) } returns
            Result.success(page(total = 4, ids = listOf("r4", "r3", "r2"), nextCursor = "c1"))
        coEvery { watchRecordDao.count() } returns 4

        // When
        val result = useCase()

        // Then
        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            watchRecordDao.insertAll(
                listOf(WatchRecordEntity("r4", 1_767_225_600_000), WatchRecordEntity("r3", 1_767_225_600_000))
            )
        }
        coVerify(exactly = 0) { repository.getRecordTimestamps("c1") }
        coVerify(exactly = 0) { watchRecordDao.replaceAll(any()) }
    }

    @Test
    @DisplayName("初回は最後のページまで取り込み、進み具合を知らせる")
    fun fetchesAllPagesOnFirstSync() = runTest {
        // Given
        coEvery { watchRecordDao.getAllIds() } returns emptyList()
        coEvery { repository.getRecordTimestamps(null) } returns
            Result.success(page(total = 3, ids = listOf("r3", "r2"), nextCursor = "c1"))
        coEvery { repository.getRecordTimestamps("c1") } returns Result.success(page(total = 3, ids = listOf("r1")))
        coEvery { watchRecordDao.count() } returns 3
        val progress = mutableListOf<Pair<Int, Int>>()

        // When
        val result = useCase { fetched, total -> progress += fetched to total }

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(2 to 3, 3 to 3), progress)
        coVerify(exactly = 2) { watchRecordDao.insertAll(any()) }
        coVerify(exactly = 0) { watchRecordDao.replaceAll(any()) }
    }

    @Test
    @DisplayName("件数が Annict と合わないときは全件を取り直して置き換える")
    fun refetchesAllWhenCountMismatches() = runTest {
        // Given: Annict 側で記録が消され、総数が減っている
        coEvery { watchRecordDao.getAllIds() } returns listOf("r3", "r2", "r1")
        coEvery { repository.getRecordTimestamps(null) } returns
            Result.success(page(total = 2, ids = listOf("r3", "r1")))
        coEvery { watchRecordDao.count() } returns 3

        // When
        val result = useCase()

        // Then
        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            watchRecordDao.replaceAll(
                listOf(WatchRecordEntity("r3", 1_767_225_600_000), WatchRecordEntity("r1", 1_767_225_600_000))
            )
        }
    }

    @Test
    @DisplayName("取得に失敗したら失敗を返す")
    fun returnsFailureWhenFetchFails() = runTest {
        // Given
        coEvery { watchRecordDao.getAllIds() } returns emptyList()
        coEvery { repository.getRecordTimestamps(null) } returns Result.failure(IOException("offline"))

        // When
        val result = useCase()

        // Then
        assertTrue(result.isFailure)
        coVerify(exactly = 0) { watchRecordDao.replaceAll(any()) }
    }
}
