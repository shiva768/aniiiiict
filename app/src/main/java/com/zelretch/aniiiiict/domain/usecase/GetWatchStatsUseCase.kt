package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.local.WatchRecordDao
import com.zelretch.aniiiiict.data.local.WatchedWorkDao
import com.zelretch.aniiiiict.domain.stats.WatchStats
import com.zelretch.aniiiiict.domain.stats.WatchStatsCalculator
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** 端末に取り込んだ記録と「見た」の作品から、年別・月別の視聴話数と作品数を集計する */
class GetWatchStatsUseCase @Inject constructor(
    private val watchRecordDao: WatchRecordDao,
    private val watchedWorkDao: WatchedWorkDao
) {
    suspend operator fun invoke(zone: ZoneId = ZoneId.systemDefault()): WatchStats = WatchStatsCalculator.calculate(
        episodeWatchedAt = watchRecordDao.getAllWatchedAt().map(Instant::ofEpochMilli),
        workWatchedAt = watchedWorkDao.getAllWatchedAt().map(Instant::ofEpochMilli),
        zone = zone
    )
}
