package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.model.WorksPage
import com.zelretch.aniiiiict.data.repository.AnnictRepository
import com.zelretch.aniiiiict.domain.season.AnimeSeason
import javax.inject.Inject

class SearchWorksUseCase @Inject constructor(
    private val repository: AnnictRepository
) {
    /**
     * タイトルが空でなければ Annict 全体をタイトルで探す。
     * 空ならそのシーズンの作品を返す。どちらもウォッチャー数の多い順。
     */
    suspend operator fun invoke(title: String, season: AnimeSeason, after: String? = null): Result<WorksPage> {
        val trimmed = title.trim()
        return if (trimmed.isEmpty()) {
            repository.searchWorks(seasons = listOf(season.toAnnictParam()), after = after)
        } else {
            repository.searchWorks(titles = listOf(trimmed), after = after)
        }
    }
}
