package com.zelretch.aniiiiict.ui.animedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.model.AnimeDetailInfo
import com.zelretch.aniiiiict.data.model.ProgramWithWork
import com.zelretch.aniiiiict.data.model.WorkPriority
import com.zelretch.aniiiiict.domain.sync.LibrarySyncService
import com.zelretch.aniiiiict.domain.usecase.GetAnimeDetailUseCase
import com.zelretch.aniiiiict.domain.usecase.GetWorkPriorityUseCase
import com.zelretch.aniiiiict.domain.usecase.SetWorkPriorityUseCase
import com.zelretch.aniiiiict.domain.usecase.UpdateViewStateUseCase
import com.zelretch.aniiiiict.ui.base.ErrorMapper
import com.zelretch.aniiiiict.ui.base.UiState
import com.zelretch.aniiiiict.ui.base.launchWithMinLoadingTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * アニメ詳細画面のデータクラス
 */
data class AnimeDetailData(
    val animeDetailInfo: AnimeDetailInfo,
    val selectedStatus: StatusState? = null,
    val isStatusChanging: Boolean = false,
    val statusChangeError: String? = null,
    // この画面でステータス変更が成功したか（閉じる時に遷移元へ反映するために使う）
    val statusChanged: Boolean = false,
    // 端末内に保存している優先度
    val priority: WorkPriority = WorkPriority.NONE,
    // この画面で優先度変更が成功したか（閉じる時に遷移元へ反映するために使う）
    val priorityChanged: Boolean = false
)

/**
 * アニメ詳細画面のViewModel
 *
 * - UiState<T>（Loading / Success / Error）で状態を持つ
 * - エラーはErrorMapperでユーザー向けメッセージに変換する
 */
@HiltViewModel
class AnimeDetailViewModel @Inject constructor(
    private val getAnimeDetailUseCase: GetAnimeDetailUseCase,
    private val updateViewStateUseCase: UpdateViewStateUseCase,
    private val getWorkPriorityUseCase: GetWorkPriorityUseCase,
    private val setWorkPriorityUseCase: SetWorkPriorityUseCase,
    private val librarySyncService: LibrarySyncService,
    private val errorMapper: ErrorMapper
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<AnimeDetailData>>(UiState.Loading)
    val uiState: StateFlow<UiState<AnimeDetailData>> = _uiState.asStateFlow()

    private var workId: String = ""

    fun loadAnimeDetail(programWithWork: ProgramWithWork) {
        workId = programWithWork.work.id
        launchWithMinLoadingTime {
            _uiState.value = UiState.Loading
            getAnimeDetailUseCase(programWithWork)
                .onSuccess { animeDetailInfo ->
                    val priority = getWorkPriorityUseCase(workId)
                    _uiState.value = UiState.Success(
                        AnimeDetailData(
                            animeDetailInfo = animeDetailInfo,
                            selectedStatus = programWithWork.work.viewerStatusState,
                            priority = priority
                        )
                    )
                    Timber.i("アニメ詳細情報を取得しました: ${animeDetailInfo.work.title}")
                }
                .onFailure { error ->
                    val message = errorMapper.toUserMessage(error, "AnimeDetailViewModel.loadAnimeDetail")
                    _uiState.value = UiState.Error(message)
                    Timber.e(error, "アニメ詳細情報の取得に失敗: $message")
                }
        }
    }

    fun loadAnimeDetailById(id: String) {
        workId = id
        launchWithMinLoadingTime {
            _uiState.value = UiState.Loading
            getAnimeDetailUseCase(id)
                .onSuccess { animeDetailInfo ->
                    val priority = getWorkPriorityUseCase(workId)
                    _uiState.value = UiState.Success(
                        AnimeDetailData(
                            animeDetailInfo = animeDetailInfo,
                            selectedStatus = animeDetailInfo.work.viewerStatusState,
                            priority = priority
                        )
                    )
                    Timber.i("アニメ詳細情報を取得しました: ${animeDetailInfo.work.title}")
                }
                .onFailure { error ->
                    val message = errorMapper.toUserMessage(error, "AnimeDetailViewModel.loadAnimeDetailById")
                    _uiState.value = UiState.Error(message)
                    Timber.e(error, "アニメ詳細情報の取得に失敗: $message")
                }
        }
    }

    /**
     * 作品のステータスを変更する
     *
     * @param status 変更後のステータス
     */
    fun changeStatus(status: StatusState) {
        val currentData = (_uiState.value as? UiState.Success)?.data ?: return
        val previous = currentData.selectedStatus
        _uiState.value = UiState.Success(
            currentData.copy(
                isStatusChanging = true,
                statusChangeError = null,
                selectedStatus = status
            )
        )
        viewModelScope.launch {
            updateViewStateUseCase(workId, status)
                .onSuccess {
                    Timber.i("ステータスを変更しました: $status")
                }
                .onFailure { e ->
                    val message = errorMapper.toUserMessage(e, "AnimeDetailViewModel.changeStatus")
                    (_uiState.value as? UiState.Success)?.data?.let { data ->
                        _uiState.value = UiState.Success(
                            data.copy(
                                selectedStatus = previous,
                                isStatusChanging = false,
                                statusChangeError = message
                            )
                        )
                    }
                    Timber.e(e, "ステータス変更に失敗: $message")
                    return@launch
                }
            // ライブラリに無かった作品（さがす画面から開いた作品など）は手元のライブラリに足す
            librarySyncService.addWorkIfMissing(currentData.animeDetailInfo.work, status)
            (_uiState.value as? UiState.Success)?.data?.let { data ->
                _uiState.value = UiState.Success(data.copy(isStatusChanging = false, statusChanged = true))
            }
        }
    }

    /**
     * 作品の優先度（端末内のみ）を変更する
     *
     * @param priority 変更後の優先度
     */
    fun changePriority(priority: WorkPriority) {
        val currentData = (_uiState.value as? UiState.Success)?.data ?: return
        val previous = currentData.priority
        if (previous == priority) return
        _uiState.value = UiState.Success(
            currentData.copy(priority = priority, statusChangeError = null)
        )
        viewModelScope.launch {
            setWorkPriorityUseCase(workId, priority)
                .onSuccess {
                    (_uiState.value as? UiState.Success)?.data?.let { data ->
                        _uiState.value = UiState.Success(data.copy(priorityChanged = true))
                    }
                    Timber.i("優先度を変更しました: $priority")
                }
                .onFailure { e ->
                    val message = errorMapper.toUserMessage(e, "AnimeDetailViewModel.changePriority")
                    (_uiState.value as? UiState.Success)?.data?.let { data ->
                        _uiState.value = UiState.Success(
                            data.copy(priority = previous, statusChangeError = message)
                        )
                    }
                    Timber.e(e, "優先度の変更に失敗: $message")
                }
        }
    }
}
