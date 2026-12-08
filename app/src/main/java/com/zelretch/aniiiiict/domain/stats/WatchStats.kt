package com.zelretch.aniiiiict.domain.stats

import java.time.Instant
import java.time.ZoneId

/**
 * ある期間の視聴量
 *
 * @property episodes 記録した話数
 * @property works 「見た」にした作品の数
 */
data class WatchCount(val episodes: Int, val works: Int) {
    companion object {
        val ZERO = WatchCount(episodes = 0, works = 0)
    }
}

/** 1年分の視聴量 */
data class YearCount(val year: Int, val count: WatchCount)

/**
 * 記録と「見た」にした作品から集計した視聴量
 *
 * @property total これまでの合計
 * @property yearly 最初の年から最後の年まで、記録のない年も 0 で含める（古い順）
 * @property monthlyByYear 年ごとの1月〜12月の視聴量
 */
data class WatchStats(
    val total: WatchCount,
    val yearly: List<YearCount>,
    val monthlyByYear: Map<Int, List<WatchCount>>
) {
    val years: List<Int> get() = yearly.map { it.year }

    val isEmpty: Boolean get() = total == WatchCount.ZERO

    fun monthlyOf(year: Int): List<WatchCount> = monthlyByYear[year] ?: List(MONTHS_IN_YEAR) { WatchCount.ZERO }

    companion object {
        const val MONTHS_IN_YEAR = 12
        val EMPTY = WatchStats(total = WatchCount.ZERO, yearly = emptyList(), monthlyByYear = emptyMap())
    }
}

object WatchStatsCalculator {
    /**
     * [zone] の暦で年別・月別に数える
     *
     * @param episodeWatchedAt 各話を記録した日時
     * @param workWatchedAt 各作品を「見た」にした日時
     */
    fun calculate(episodeWatchedAt: List<Instant>, workWatchedAt: List<Instant>, zone: ZoneId): WatchStats {
        if (episodeWatchedAt.isEmpty() && workWatchedAt.isEmpty()) return WatchStats.EMPTY

        val episodes = episodeWatchedAt.countByYearMonth(zone)
        val works = workWatchedAt.countByYearMonth(zone)
        val allYears = (episodes.keys + works.keys).map { it.first }
        val years = allYears.min()..allYears.max()

        val monthlyByYear = years.associateWith { year ->
            (1..WatchStats.MONTHS_IN_YEAR).map { month ->
                val key = year to month
                WatchCount(episodes = episodes[key] ?: 0, works = works[key] ?: 0)
            }
        }
        val yearly = years.map { year ->
            val months = monthlyByYear.getValue(year)
            YearCount(year, WatchCount(episodes = months.sumOf { it.episodes }, works = months.sumOf { it.works }))
        }
        return WatchStats(
            total = WatchCount(episodes = episodeWatchedAt.size, works = workWatchedAt.size),
            yearly = yearly,
            monthlyByYear = monthlyByYear
        )
    }

    private fun List<Instant>.countByYearMonth(zone: ZoneId): Map<Pair<Int, Int>, Int> =
        map { it.atZone(zone) }.groupingBy { it.year to it.monthValue }.eachCount()
}
