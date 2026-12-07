package com.zelretch.aniiiiict.domain.stats

import java.time.Instant
import java.time.ZoneId

/** 1年分の視聴話数 */
data class YearCount(val year: Int, val count: Int)

/**
 * 記録から集計した視聴話数
 *
 * @property yearly 最初に記録した年から最後に記録した年まで、記録のない年も 0 で含める（古い順）
 * @property monthlyByYear 年ごとの1月〜12月の視聴話数
 */
data class WatchStats(
    val totalEpisodes: Int,
    val yearly: List<YearCount>,
    val monthlyByYear: Map<Int, List<Int>>
) {
    val years: List<Int> get() = yearly.map { it.year }

    fun monthlyOf(year: Int): List<Int> = monthlyByYear[year] ?: List(MONTHS_IN_YEAR) { 0 }

    companion object {
        const val MONTHS_IN_YEAR = 12
        val EMPTY = WatchStats(totalEpisodes = 0, yearly = emptyList(), monthlyByYear = emptyMap())
    }
}

object WatchStatsCalculator {
    /** 記録した日時を [zone] の暦で年別・月別に数える */
    fun calculate(watchedAt: List<Instant>, zone: ZoneId): WatchStats {
        if (watchedAt.isEmpty()) return WatchStats.EMPTY

        val dates = watchedAt.map { it.atZone(zone) }
        val countByYearMonth = dates.groupingBy { it.year to it.monthValue }.eachCount()
        val firstYear = dates.minOf { it.year }
        val lastYear = dates.maxOf { it.year }
        val years = firstYear..lastYear

        val monthlyByYear = years.associateWith { year ->
            (1..WatchStats.MONTHS_IN_YEAR).map { month -> countByYearMonth[year to month] ?: 0 }
        }
        return WatchStats(
            totalEpisodes = watchedAt.size,
            yearly = years.map { year -> YearCount(year, monthlyByYear.getValue(year).sum()) },
            monthlyByYear = monthlyByYear
        )
    }
}
