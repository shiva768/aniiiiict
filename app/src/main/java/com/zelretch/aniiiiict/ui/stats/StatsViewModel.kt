package com.zelretch.aniiiiict.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zelretch.aniiiiict.domain.stats.WatchStats
import com.zelretch.aniiiiict.domain.usecase.GetWatchStatsUseCase
import com.zelretch.aniiiiict.domain.usecase.SyncWatchRecordsUseCase
import com.zelretch.aniiiiict.ui.base.ErrorMapper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/** 記録の取り込み状況（取得した件数 / 総数） */
data class SyncProgress(val fetched: Int, val total: Int)

/**
 * 視聴統計画面のUI状態
 *
 * @property selectedYear 月別グラフに出している年
 */
data class StatsUiState(
    val stats: WatchStats = WatchStats.EMPTY,
    val selectedYear: Int? = null,
    val isSyncing: Boolean = false,
    val syncProgress: SyncProgress? = null,
    val error: String? = null
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val getWatchStatsUseCase: GetWatchStatsUseCase,
    private val syncWatchRecordsUseCase: SyncWatchRecordsUseCase,
    private val errorMapper: ErrorMapper
) : ViewModel() {
    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // 取り込み済みの分をすぐに出してから、新しい記録を取り込む
            showStats()
            sync()
        }
    }

    fun refresh() {
        if (_uiState.value.isSyncing) return
        viewModelScope.launch { sync() }
    }

    fun selectYear(year: Int) {
        if (year in _uiState.value.stats.years) {
            _uiState.update { it.copy(selectedYear = year) }
        }
    }

    private suspend fun sync() {
        _uiState.update { it.copy(isSyncing = true, syncProgress = null, error = null) }
        syncWatchRecordsUseCase { fetched, total ->
            _uiState.update { it.copy(syncProgress = SyncProgress(fetched, total)) }
        }.onFailure { e ->
            val message = errorMapper.toUserMessage(e, "StatsViewModel.sync")
            Timber.e(e, "記録の取り込みに失敗: $message")
            _uiState.update { it.copy(error = message) }
        }
        showStats()
        _uiState.update { it.copy(isSyncing = false, syncProgress = null) }
    }

    private suspend fun showStats() {
        val stats = getWatchStatsUseCase()
        _uiState.update { current ->
            val year = current.selectedYear?.takeIf { it in stats.years } ?: stats.years.lastOrNull()
            current.copy(stats = stats, selectedYear = year)
        }
    }
}
