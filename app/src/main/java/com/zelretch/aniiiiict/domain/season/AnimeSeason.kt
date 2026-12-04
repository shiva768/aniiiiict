package com.zelretch.aniiiiict.domain.season

import com.annict.type.SeasonName
import java.time.LocalDate

/**
 * 放送シーズン（年＋季節）。
 * Annict の seasons 引数は "2024-autumn" 形式なので [toAnnictParam] で変換する。
 */
data class AnimeSeason(val year: Int, val name: SeasonName) {

    fun toAnnictParam(): String = "$year-${name.rawValue.lowercase()}"

    fun previous(): AnimeSeason {
        val index = ORDER.indexOf(name)
        return if (index <= 0) {
            AnimeSeason(year - 1, ORDER.last())
        } else {
            AnimeSeason(year, ORDER[index - 1])
        }
    }

    fun next(): AnimeSeason {
        val index = ORDER.indexOf(name)
        return if (index == ORDER.lastIndex) {
            AnimeSeason(year + 1, ORDER.first())
        } else {
            AnimeSeason(year, ORDER[index + 1])
        }
    }

    companion object {
        private const val MONTHS_PER_SEASON = 3
        private val ORDER = listOf(SeasonName.WINTER, SeasonName.SPRING, SeasonName.SUMMER, SeasonName.AUTUMN)

        /** 1〜3月を冬、4〜6月を春、7〜9月を夏、10〜12月を秋とする */
        fun of(date: LocalDate): AnimeSeason = AnimeSeason(date.year, ORDER[(date.monthValue - 1) / MONTHS_PER_SEASON])

        /** 年か季節が無い（不明な）ときは null */
        fun of(year: Int?, name: SeasonName?): AnimeSeason? {
            if (year == null || name == null || name !in ORDER) return null
            return AnimeSeason(year, name)
        }
    }
}
