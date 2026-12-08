package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.local.WatchRecordDao
import com.zelretch.aniiiiict.data.local.WatchRecordEntity
import com.zelretch.aniiiiict.data.model.RecordTimestamp
import com.zelretch.aniiiiict.data.repository.AnnictRepository
import timber.log.Timber
import javax.inject.Inject

/**
 * 統計用に、記録の日時を Annict から端末へ取り込む。
 *
 * 新しい順に取得し、取り込み済みの記録に当たったところで止める（2回目以降は差分だけ）。
 * それでも件数が Annict と合わないとき（記録を消したときなど）は全件を取り直す。
 */
class SyncWatchRecordsUseCase @Inject constructor(
    private val repository: AnnictRepository,
    private val watchRecordDao: WatchRecordDao
) {
    /**
     * @param onProgress 取得した件数と総数
     */
    suspend operator fun invoke(onProgress: (fetched: Int, total: Int) -> Unit = { _, _ -> }): Result<Unit> =
        runCatching {
            val knownIds = watchRecordDao.getAllIds().toHashSet()
            val total = fetchNewRecords(knownIds, onProgress)

            if (watchRecordDao.count() != total) {
                Timber.i("記録の件数が合わないため全件を取り直す: total=$total")
                watchRecordDao.replaceAll(fetchAllRecords(onProgress).map { it.toEntity() })
            }
        }

    /** 取り込み済みの記録に当たるまで新しい順に取り込み、Annict 上の総数を返す */
    private suspend fun fetchNewRecords(knownIds: Set<String>, onProgress: (Int, Int) -> Unit): Int {
        var after: String? = null
        var fetched = 0
        while (true) {
            val page = repository.getRecordTimestamps(after).getOrThrow()
            val newRecords = page.timestamps.filterNot { it.id in knownIds }
            watchRecordDao.insertAll(newRecords.map { it.toEntity() })
            fetched += page.timestamps.size
            onProgress(fetched.coerceAtMost(page.totalCount), page.totalCount)

            val reachedKnown = newRecords.size < page.timestamps.size
            if (reachedKnown || !page.hasNextPage) return page.totalCount
            after = page.endCursor
        }
    }

    private suspend fun fetchAllRecords(onProgress: (Int, Int) -> Unit): List<RecordTimestamp> {
        val all = mutableListOf<RecordTimestamp>()
        var after: String? = null
        while (true) {
            val page = repository.getRecordTimestamps(after).getOrThrow()
            all += page.timestamps
            onProgress(all.size.coerceAtMost(page.totalCount), page.totalCount)
            if (!page.hasNextPage) return all
            after = page.endCursor
        }
    }

    private fun RecordTimestamp.toEntity() = WatchRecordEntity(id = id, watchedAt = createdAt.toEpochMilli())
}
