package com.zelretch.aniiiiict.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.domain.season.AnimeSeason
import com.zelretch.aniiiiict.domain.usecase.SearchWorksUseCase
import com.zelretch.aniiiiict.ui.base.ErrorMapper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val season: AnimeSeason = AnimeSeason.of(LocalDate.now()),
    val works: List<Work> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNextPage: Boolean = false,
    val error: String? = null
) {
    /** タイトルを入力しているあいだはシーズンに関係なく Annict 全体から探す */
    val isTitleSearch: Boolean get() = query.isNotBlank()
}

/**
 * さがす画面の ViewModel。
 * タイトル未入力ならシーズンの作品をウォッチャー数の多い順に、入力中ならタイトルで Annict 全体から探す。
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchWorksUseCase: SearchWorksUseCase,
    private val errorMapper: ErrorMapper
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var endCursor: String? = null

    init {
        search()
    }

    /** 入力が止まってから検索する（1文字ごとに API を叩かない） */
    fun updateQuery(query: String) {
        _uiState.update { it.copy(query = query) }
        search(debounce = true)
    }

    fun previousSeason() = changeSeason(_uiState.value.season.previous())

    fun nextSeason() = changeSeason(_uiState.value.season.next())

    fun retry() = search()

    fun loadMore() {
        val state = _uiState.value
        if (!state.hasNextPage || state.isLoading || state.isLoadingMore) return
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, error = null) }
            searchWorksUseCase(state.query, state.season, endCursor)
                .onSuccess { page ->
                    endCursor = page.endCursor
                    _uiState.update {
                        it.copy(works = it.works + page.works, hasNextPage = page.hasNextPage, isLoadingMore = false)
                    }
                }
                .onFailure { e ->
                    Timber.e(e, "作品検索の続きの取得に失敗")
                    _uiState.update {
                        it.copy(isLoadingMore = false, error = errorMapper.toUserMessage(e, "SearchViewModel.loadMore"))
                    }
                }
        }
    }

    private fun changeSeason(season: AnimeSeason) {
        _uiState.update { it.copy(season = season) }
        search()
    }

    private fun search(debounce: Boolean = false) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MILLIS)
            val state = _uiState.value
            _uiState.update { it.copy(isLoading = true, error = null) }
            searchWorksUseCase(state.query, state.season)
                .onSuccess { page ->
                    endCursor = page.endCursor
                    _uiState.update {
                        it.copy(works = page.works, hasNextPage = page.hasNextPage, isLoading = false)
                    }
                }
                .onFailure { e ->
                    Timber.e(e, "作品検索に失敗")
                    _uiState.update {
                        it.copy(
                            works = emptyList(),
                            hasNextPage = false,
                            isLoading = false,
                            error = errorMapper.toUserMessage(e, "SearchViewModel.search")
                        )
                    }
                }
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 500L
    }
}
