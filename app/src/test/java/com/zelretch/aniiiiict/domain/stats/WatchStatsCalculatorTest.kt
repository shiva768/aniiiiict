package com.zelretch.aniiiiict.domain.stats

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId

@DisplayName("WatchStatsCalculator")
class WatchStatsCalculatorTest {

    private val tokyo = ZoneId.of("Asia/Tokyo")

    @Test
    @DisplayName("記録がなければ空の統計を返す")
    fun returnsEmptyWhenNoRecords() {
        assertEquals(WatchStats.EMPTY, WatchStatsCalculator.calculate(emptyList(), tokyo))
    }

    @Test
    @DisplayName("年別・月別に数え、合計を出す")
    fun countsByYearAndMonth() {
        val records = listOf(
            Instant.parse("2025-01-10T12:00:00Z"),
            Instant.parse("2025-01-20T12:00:00Z"),
            Instant.parse("2025-03-05T12:00:00Z"),
            Instant.parse("2026-12-01T12:00:00Z")
        )

        val stats = WatchStatsCalculator.calculate(records, tokyo)

        assertEquals(4, stats.totalEpisodes)
        assertEquals(listOf(YearCount(2025, 3), YearCount(2026, 1)), stats.yearly)
        assertEquals(listOf(2, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0), stats.monthlyOf(2025))
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1), stats.monthlyOf(2026))
    }

    @Test
    @DisplayName("年月は指定したタイムゾーンの暦で決める")
    fun usesGivenZoneForCalendar() {
        // UTC では 2025年12月31日だが、日本時間では 2026年1月1日
        val record = Instant.parse("2025-12-31T16:00:00Z")

        val stats = WatchStatsCalculator.calculate(listOf(record), tokyo)

        assertEquals(listOf(YearCount(2026, 1)), stats.yearly)
        assertEquals(1, stats.monthlyOf(2026)[0])
    }

    @Test
    @DisplayName("記録のない年も 0 で含める")
    fun fillsYearsWithoutRecords() {
        val records = listOf(
            Instant.parse("2022-06-01T12:00:00Z"),
            Instant.parse("2025-06-01T12:00:00Z")
        )

        val stats = WatchStatsCalculator.calculate(records, tokyo)

        assertEquals(listOf(2022, 2023, 2024, 2025), stats.years)
        assertEquals(0, stats.yearly.first { it.year == 2023 }.count)
        assertEquals(List(WatchStats.MONTHS_IN_YEAR) { 0 }, stats.monthlyOf(2024))
    }

    @Test
    @DisplayName("集計にない年の月別はすべて 0")
    fun monthlyOfUnknownYearIsZero() {
        assertEquals(List(WatchStats.MONTHS_IN_YEAR) { 0 }, WatchStats.EMPTY.monthlyOf(2020))
    }
}
