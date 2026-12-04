package com.zelretch.aniiiiict.domain.season

import com.annict.type.SeasonName
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.LocalDate

@DisplayName("AnimeSeason")
class AnimeSeasonTest {

    @Test
    @DisplayName("日付から季節を決める（1〜3月冬、4〜6月春、7〜9月夏、10〜12月秋）")
    fun ofDate() {
        assertEquals(AnimeSeason(2026, SeasonName.WINTER), AnimeSeason.of(LocalDate.of(2026, 3, 31)))
        assertEquals(AnimeSeason(2026, SeasonName.SPRING), AnimeSeason.of(LocalDate.of(2026, 4, 1)))
        assertEquals(AnimeSeason(2026, SeasonName.SUMMER), AnimeSeason.of(LocalDate.of(2026, 9, 30)))
        assertEquals(AnimeSeason(2026, SeasonName.AUTUMN), AnimeSeason.of(LocalDate.of(2026, 12, 4)))
    }

    @Test
    @DisplayName("前後のシーズンは年をまたぐ")
    fun previousAndNext() {
        assertEquals(AnimeSeason(2025, SeasonName.AUTUMN), AnimeSeason(2026, SeasonName.WINTER).previous())
        assertEquals(AnimeSeason(2027, SeasonName.WINTER), AnimeSeason(2026, SeasonName.AUTUMN).next())
        assertEquals(AnimeSeason(2026, SeasonName.SUMMER), AnimeSeason(2026, SeasonName.SPRING).next())
    }

    @Test
    @DisplayName("Annict の seasons 引数の形式に変換する")
    fun toAnnictParam() {
        assertEquals("2026-autumn", AnimeSeason(2026, SeasonName.AUTUMN).toAnnictParam())
    }

    @Test
    @DisplayName("年か季節が無ければ null")
    fun ofNullable() {
        assertNull(AnimeSeason.of(null, SeasonName.AUTUMN))
        assertNull(AnimeSeason.of(2026, null))
        assertEquals(AnimeSeason(2026, SeasonName.SPRING), AnimeSeason.of(2026, SeasonName.SPRING))
    }
}
