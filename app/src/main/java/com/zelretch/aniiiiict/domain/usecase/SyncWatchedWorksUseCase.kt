package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.local.WatchedWorkDao
import com.zelretch.aniiiiict.data.local.WatchedWorkEntity
import com.zelretch.aniiiiict.data.model.WatchedWork
import com.zelretch.aniiiiict.data.repository.AnnictRepository
import timber.log.Timber
import javax.inject.Inject

/**
 * 統計用に、「見た」にした作品を Annict から端末へ取り込む。
 *
 * 1ページ目で Annict 上の「見た」の作品数を確かめ、取り込み済みの数と同じなら残りは取得しない。
 * 違うときは全件を取り直して置き換える。
 */
class SyncWatchedWorksUseCase @Inject constructor(
    private val repository: AnnictRepository,
    private val watchedWorkDao: WatchedWorkDao
) {
    suspend operator fun invoke(): Result<Unit> = runCatching {
        val firstPage = repository.getWatchedWorks().getOrThrow()
        if (watchedWorkDao.count() == firstPage.totalCount) return@runCatching

        Timber.i("「見た」の作品数が変わったため取り直す: total=${firstPage.totalCount}")
        val all = firstPage.works.toMutableList()
        var page = firstPage
        while (page.hasNextPage) {
            page = repository.getWatchedWorks(page.endCursor).getOrThrow()
            all += page.works
        }
        watchedWorkDao.replaceAll(all.map { it.toEntity() })
    }

    private fun WatchedWork.toEntity() = WatchedWorkEntity(workId = workId, watchedAt = watchedAt.toEpochMilli())
}
