package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.local.WatchRecordDao
import com.zelretch.aniiiiict.domain.stats.WatchStats
import com.zelretch.aniiiiict.domain.stats.WatchStatsCalculator
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** 端末に取り込んだ記録から、年別・月別の視聴話数を集計する */
class GetWatchStatsUseCase @Inject constructor(private val watchRecordDao: WatchRecordDao) {
    suspend operator fun invoke(zone: ZoneId = ZoneId.systemDefault()): WatchStats =
        WatchStatsCalculator.calculate(watchRecordDao.getAllWatchedAt().map(Instant::ofEpochMilli), zone)
}
