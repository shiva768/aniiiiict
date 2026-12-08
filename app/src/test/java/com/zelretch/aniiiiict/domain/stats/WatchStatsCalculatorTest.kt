package com.zelretch.aniiiiict.domain.stats

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId

@DisplayName("WatchStatsCalculator")
class WatchStatsCalculatorTest {

    private val tokyo = ZoneId.of("Asia/Tokyo")

    private fun at(vararg times: String) = times.map(Instant::parse)

    @Test
    @DisplayName("記録も「見た」の作品もなければ空の統計を返す")
    fun returnsEmptyWhenNothing() {
        val stats = WatchStatsCalculator.calculate(emptyList(), emptyList(), tokyo)

        assertEquals(WatchStats.EMPTY, stats)
        assertTrue(stats.isEmpty)
    }

    @Test
    @DisplayName("年別・月別に話数と「見た」の作品数を数え、合計を出す")
    fun countsEpisodesAndWorksByYearAndMonth() {
        val episodes = at(
            "2025-01-10T12:00:00Z",
            "2025-01-20T12:00:00Z",
            "2025-03-05T12:00:00Z",
            "2026-12-01T12:00:00Z"
        )
        val works = at("2025-03-06T12:00:00Z", "2026-12-02T12:00:00Z", "2026-12-03T12:00:00Z")

        val stats = WatchStatsCalculator.calculate(episodes, works, tokyo)

        assertEquals(WatchCount(episodes = 4, works = 3), stats.total)
        assertEquals(
            listOf(YearCount(2025, WatchCount(episodes = 3, works = 1)), YearCount(2026, WatchCount(1, 2))),
            stats.yearly
        )
        assertEquals(WatchCount(episodes = 2, works = 0), stats.monthlyOf(2025)[0])
        assertEquals(WatchCount(episodes = 1, works = 1), stats.monthlyOf(2025)[2])
        assertEquals(WatchCount(episodes = 1, works = 2), stats.monthlyOf(2026)[11])
    }

    @Test
    @DisplayName("年の範囲は記録と「見た」の両方を合わせて決める")
    fun yearRangeCoversBothSources() {
        val stats = WatchStatsCalculator.calculate(at("2025-06-01T12:00:00Z"), at("2023-06-01T12:00:00Z"), tokyo)

        assertEquals(listOf(2023, 2024, 2025), stats.years)
        assertEquals(WatchCount.ZERO, stats.yearly.first { it.year == 2024 }.count)
        assertEquals(List(WatchStats.MONTHS_IN_YEAR) { WatchCount.ZERO }, stats.monthlyOf(2024))
    }

    @Test
    @DisplayName("年月は指定したタイムゾーンの暦で決める")
    fun usesGivenZoneForCalendar() {
        // UTC では 2025年12月31日だが、日本時間では 2026年1月1日
        val stats = WatchStatsCalculator.calculate(at("2025-12-31T16:00:00Z"), emptyList(), tokyo)

        assertEquals(listOf(2026), stats.years)
        assertEquals(WatchCount(episodes = 1, works = 0), stats.monthlyOf(2026)[0])
    }

    @Test
    @DisplayName("集計にない年の月別はすべて 0")
    fun monthlyOfUnknownYearIsZero() {
        assertEquals(List(WatchStats.MONTHS_IN_YEAR) { WatchCount.ZERO }, WatchStats.EMPTY.monthlyOf(2020))
    }
}
