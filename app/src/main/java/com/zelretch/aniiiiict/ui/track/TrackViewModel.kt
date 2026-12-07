package com.zelretch.aniiiiict.ui.track

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.annict.type.SeasonName
import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.model.ProgramWithWork
import com.zelretch.aniiiiict.data.model.Record
import com.zelretch.aniiiiict.domain.filter.FilterState
import com.zelretch.aniiiiict.domain.usecase.BulkRecordEpisodesUseCase
import com.zelretch.aniiiiict.domain.usecase.FinaleJudgmentInfo
import com.zelretch.aniiiiict.domain.usecase.JudgeFinaleUseCase
import com.zelretch.aniiiiict.domain.usecase.LoadProgramsUseCase
import com.zelretch.aniiiiict.domain.usecase.UpdateViewStateUseCase
import com.zelretch.aniiiiict.domain.usecase.WatchEpisodeUseCase
import com.zelretch.aniiiiict.domain.usecase.judgeOrNull
import com.zelretch.aniiiiict.ui.base.ErrorMapper
import com.zelretch.aniiiiict.ui.base.launchWithMinLoadingTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * 放送スケジュール画面のUI状態
 */
data class TrackUiState(
    val programs: List<ProgramWithWork> = emptyList(),
    val records: List<Record> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isRecording: Boolean = false,
    val recordingSuccess: String? = null,
    val filterState: FilterState = FilterState(),
    val isFilterVisible: Boolean = false,
    val availableMedia: List<String> = emptyList(),
    val availableSeasons: List<SeasonName> = emptyList(),
    val availableYears: List<Int> = emptyList(),
    val availableChannels: List<String> = emptyList(),
    val allPrograms: List<ProgramWithWork> = emptyList(),
    val showFinaleConfirmationForWorkId: String? = null,
    val showFinaleConfirmationForEpisodeNumber: Int? = null,
    val isSearchOnlyMode: Boolean = false
)

/**
 * 放送スケジュール画面のViewModel
 *
 * - launchWithMinLoadingTimeで最小ローディング時間を保証する
 * - エラーはErrorMapperでユーザー向けメッセージに変換する
 * - フィルタ・モーダル・フィナーレ判定など状態が多いため、
 *   UiState<T>ではなく画面専用のTrackUiStateで状態を持つ
 */
@Suppress("TooManyFunctions", "LongParameterList")
@HiltViewModel
class TrackViewModel @Inject constructor(
    private val loadProgramsUseCase: LoadProgramsUseCase,
    private val watchEpisodeUseCase: WatchEpisodeUseCase,
    private val bulkRecordEpisodesUseCase: BulkRecordEpisodesUseCase,
    private val updateViewStateUseCase: UpdateViewStateUseCase,
    private val programFilterManager: ProgramFilterManager,
    private val judgeFinaleUseCase: JudgeFinaleUseCase,
    private val errorMapper: ErrorMapper
) : ViewModel(), TrackViewModelContract {

    companion object {
        private const val RECORDING_SUCCESS_MESSAGE_DURATION_MS = 2000L
        private const val SEARCH_QUERY_SAVE_DEBOUNCE_MS = 300L
    }

    private var saveSearchQueryJob: Job? = null

    private val _uiState = MutableStateFlow(TrackUiState())
    override val uiState: StateFlow<TrackUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            programFilterManager.filterState.collect { savedFilterState ->
                if (_uiState.value.allPrograms.isEmpty()) {
                    _uiState.update { it.copy(filterState = savedFilterState) }
                    loadingPrograms()
                } else {
                    _uiState.update {
                        // 検索キーワードは入力中に画面側の値が先に進むため、保存済みの値（入力より遅れて届く）で
                        // 巻き戻さないよう画面側の値を優先する
                        val filterState = savedFilterState.copy(searchQuery = it.filterState.searchQuery)
                        it.copy(
                            filterState = filterState,
                            programs = programFilterManager.filterPrograms(
                                it.allPrograms,
                                effectiveFilterState(filterState, it.isSearchOnlyMode)
                            )
                        )
                    }
                }
            }
        }
    }

    private fun effectiveFilterState(filterState: FilterState, isSearchOnlyMode: Boolean): FilterState =
        if (isSearchOnlyMode) {
            FilterState(
                searchQuery = filterState.searchQuery,
                sortOrder = filterState.sortOrder,
                showOnlyAired = false
            )
        } else {
            filterState
        }

    override fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun loadingPrograms() {
        launchWithMinLoadingTime {
            _uiState.update { it.copy(isLoading = true, error = null) }

            loadProgramsUseCase()
                .onSuccess { programs ->
                    _uiState.update { currentState ->
                        val availableFilters = programFilterManager.extractAvailableFilters(programs)
                        val filteredPrograms = programFilterManager.filterPrograms(
                            programs,
                            effectiveFilterState(currentState.filterState, currentState.isSearchOnlyMode)
                        )
                        currentState.copy(
                            programs = filteredPrograms,
                            availableMedia = availableFilters.media,
                            availableSeasons = availableFilters.seasons,
                            availableYears = availableFilters.years,
                            availableChannels = availableFilters.channels,
                            allPrograms = programs,
                            isLoading = false,
                            error = null
                        )
                    }
                }
                .onFailure { e ->
                    val msg = errorMapper.toUserMessage(e, "TrackViewModel.loadingPrograms")
                    _uiState.update { it.copy(isLoading = false, error = msg) }
                    Timber.e(e, "プログラム一覧の読み込みに失敗: $msg")
                }
        }
    }

    fun recordEpisode(episodeId: String, workId: String, currentStatus: StatusState) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRecording = true) }

            watchEpisodeUseCase(episodeId, workId, currentStatus)
                .onSuccess {
                    onRecordSuccess(episodeId, workId)
                }
                .onFailure { e ->
                    val msg = errorMapper.toUserMessage(e, "TrackViewModel.recordEpisode")
                    _uiState.update { it.copy(error = msg, isRecording = false) }
                    Timber.e(e, "エピソード記録に失敗: $msg")
                }
        }
    }

    private fun onRecordSuccess(episodeId: String, workId: String) {
        _uiState.update {
            it.copy(
                isRecording = false,
                recordingSuccess = episodeId,
                error = null
            )
        }
        viewModelScope.launch {
            delay(RECORDING_SUCCESS_MESSAGE_DURATION_MS)
            if (_uiState.value.recordingSuccess == episodeId) {
                _uiState.update { it.copy(recordingSuccess = null) }
            }
        }
        // 最終話判定(MAL)と一覧の再取得は独立しているので並列に走らせる
        handleFinaleJudgement(episodeId, workId)
        refresh()
    }

    /**
     * カード内インライン一括記録：未視聴一覧の index 番目までをまとめて記録する。
     */
    fun bulkRecordUpTo(program: ProgramWithWork, upToIndex: Int) {
        // 二重タップ防止: 記録中は弾く
        if (_uiState.value.isRecording) return
        val targets = program.programs.take(upToIndex + 1)
        if (targets.isEmpty()) return
        val episodeIds = targets.map { it.episode.id }
        val lastEpisode = targets.last().episode
        val finaleInfo = FinaleJudgmentInfo.of(
            malAnimeId = program.work.malAnimeId,
            episodeNumber = lastEpisode.number,
            hasNextEpisode = lastEpisode.hasNextEpisode
        )
        _uiState.update { it.copy(isRecording = true) }
        viewModelScope.launch {
            bulkRecordEpisodesUseCase(
                episodeIds = episodeIds,
                workId = program.work.id,
                currentStatus = program.work.viewerStatusState,
                finaleInfo = finaleInfo
            ).onSuccess { result ->
                _uiState.update { it.copy(isRecording = false, error = null) }
                val episodeNumber = lastEpisode.number
                if (result.finaleResult?.isFinale == true && episodeNumber != null) {
                    showFinaleConfirmation(program.work.id, episodeNumber)
                }
                refresh()
            }.onFailure { e ->
                val msg = errorMapper.toUserMessage(e, "TrackViewModel.bulkRecordUpTo")
                _uiState.update { it.copy(error = msg, isRecording = false) }
                Timber.e(e, "まとめて記録に失敗: $msg")
            }
        }
    }

    /**
     * 対象エピソードの特定はリフレッシュで allPrograms が置き換わる前に同期で行い、
     * MAL への問い合わせだけを別コルーチンで走らせる。
     */
    private fun handleFinaleJudgement(episodeId: String, workId: String) {
        val program = _uiState.value.allPrograms.find { it.work.id == workId } ?: return
        val episode = program.programs.find { it.episode.id == episodeId }?.episode
        val finaleInfo = FinaleJudgmentInfo.of(
            malAnimeId = program.work.malAnimeId,
            episodeNumber = episode?.number,
            hasNextEpisode = episode?.hasNextEpisode
        ) ?: return
        val episodeNumber = finaleInfo.lastEpisodeNumber ?: return

        viewModelScope.launch {
            if (judgeFinaleUseCase.judgeOrNull(finaleInfo)?.isFinale == true) {
                showFinaleConfirmation(workId, episodeNumber)
            }
        }
    }

    fun confirmWatchedStatus() {
        _uiState.value.showFinaleConfirmationForWorkId?.let { workId ->
            viewModelScope.launch {
                updateViewStateUseCase(workId, StatusState.WATCHED)
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                showFinaleConfirmationForWorkId = null,
                                showFinaleConfirmationForEpisodeNumber = null
                            )
                        }
                        // Refresh the programs list to show the updated status
                        refresh()
                    }
                    .onFailure { e ->
                        val msg = errorMapper.toUserMessage(e, "TrackViewModel.confirmWatchedStatus")
                        _uiState.update { it.copy(error = msg) }
                        Timber.e(e, "ステータス更新に失敗: $msg")
                    }
            }
        }
    }

    fun dismissFinaleConfirmation() {
        _uiState.update {
            it.copy(
                showFinaleConfirmationForWorkId = null,
                showFinaleConfirmationForEpisodeNumber = null
            )
        }
    }

    fun refresh() {
        Timber.i("プログラム一覧を再読み込み")
        loadingPrograms()
    }

    /**
     * フィルターを明示的に適用する（ボトムシートの「N件を表示」、検索チップの×など）。
     * ユーザーが自分でフィルターを設定し直した以上、検索専用モードの一時的な上書きは解除する。
     */
    fun updateFilter(newFilterState: FilterState) {
        _uiState.update { currentState ->
            currentState.copy(
                filterState = newFilterState,
                isSearchOnlyMode = false,
                programs = programFilterManager.filterPrograms(currentState.allPrograms, newFilterState)
            )
        }
        viewModelScope.launch {
            programFilterManager.updateFilterState(newFilterState)
        }
    }

    /**
     * 検索キーワードを変える。入力のたびに呼ばれ、一覧をその場で絞り込む。
     * 検索専用モード（他のフィルターを一時的にオフ）は打ち直しの間は保ち、キーワードが空になったら解除する。
     * 保存は打ち終わってからでよいので、少し待ってからまとめて行う。
     */
    fun updateSearchQuery(query: String) {
        _uiState.update { currentState ->
            val newFilterState = currentState.filterState.copy(searchQuery = query)
            val isSearchOnlyMode = currentState.isSearchOnlyMode && query.isNotEmpty()
            currentState.copy(
                filterState = newFilterState,
                isSearchOnlyMode = isSearchOnlyMode,
                programs = programFilterManager.filterPrograms(
                    currentState.allPrograms,
                    effectiveFilterState(newFilterState, isSearchOnlyMode)
                )
            )
        }
        saveSearchQueryJob?.cancel()
        saveSearchQueryJob = viewModelScope.launch {
            delay(SEARCH_QUERY_SAVE_DEBOUNCE_MS)
            programFilterManager.updateFilterState(_uiState.value.filterState)
        }
    }

    fun toggleSearchOnlyMode() {
        val newMode = !_uiState.value.isSearchOnlyMode
        _uiState.update { currentState ->
            currentState.copy(
                isSearchOnlyMode = newMode,
                programs = programFilterManager.filterPrograms(
                    currentState.allPrograms,
                    effectiveFilterState(currentState.filterState, newMode)
                )
            )
        }
    }

    override fun toggleFilterVisibility() {
        _uiState.update { it.copy(isFilterVisible = !it.isFilterVisible) }
    }

    override fun watchEpisode(program: ProgramWithWork, episodeNumber: Int) {
        val episode = program.programs.find { it.episode.number == episodeNumber }
        episode?.let {
            recordEpisode(it.episode.id, program.work.id, program.work.viewerStatusState)
        }
    }

    override fun showFinaleConfirmation(workId: String, episodeNumber: Int) {
        _uiState.update {
            it.copy(
                showFinaleConfirmationForWorkId = workId,
                showFinaleConfirmationForEpisodeNumber = episodeNumber
            )
        }
    }

    override fun hideFinaleConfirmation() {
        dismissFinaleConfirmation()
    }

    override fun recordFinale(workId: String, episodeNumber: Int) {
        confirmWatchedStatus()
    }

    fun getProgramWithWork(workId: String): ProgramWithWork? = _uiState.value.allPrograms.find { it.work.id == workId }

    /** フィルターシートの「N件を表示」用：ドラフト適用時の結果件数を事前計算する。 */
    fun previewCount(draft: FilterState): Int =
        programFilterManager.filterPrograms(_uiState.value.allPrograms, draft).size
}
