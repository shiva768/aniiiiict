package com.zelretch.aniiiiict.domain.sync

import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.local.LibraryEntryDao
import com.zelretch.aniiiiict.data.local.LibraryEntryEntity
import com.zelretch.aniiiiict.data.local.toEntity
import com.zelretch.aniiiiict.data.model.Episode
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.data.repository.AnnictRepository
import com.zelretch.aniiiiict.domain.season.AnimeSeason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SyncStatus {
    object Idle : SyncStatus
    object Syncing : SyncStatus
    data class Error(val message: String) : SyncStatus
}

@Singleton
class LibrarySyncService @Inject constructor(
    private val repository: AnnictRepository,
    private val libraryEntryDao: LibraryEntryDao
) {
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    private val targetStates = listOf(StatusState.WANNA_WATCH, StatusState.WATCHING, StatusState.ON_HOLD)

    suspend fun sync() {
        if (_status.value is SyncStatus.Syncing) {
            Timber.w("既に同期中のためスキップ")
            return
        }
        _status.value = SyncStatus.Syncing
        Timber.i("ライブラリ同期開始")

        val result = fetchAllPages()
        result
            .onSuccess { entries ->
                libraryEntryDao.replaceAll(entries.map { it.toEntity() })
                Timber.i("ライブラリ同期完了: ${entries.size}件")
                _status.value = SyncStatus.Idle
            }
            .onFailure { e ->
                Timber.e(e, "ライブラリ同期失敗")
                _status.value = SyncStatus.Error(e.message ?: "同期に失敗しました")
            }
    }

    /**
     * 1件だけ Annict と同期する。
     * node(id:) で引くとエントリーが null になり消えてしまうことがあったので、
     * 全件同期と同じ一覧クエリを作品のシーズンで絞って探す。
     * 見つからない（視聴完了にした・シーズン不明など）ときは、消す判断を全件同期に任せる。
     */
    suspend fun syncEntry(libraryEntryId: String) {
        Timber.i("エントリー更新: id=$libraryEntryId")
        val season = libraryEntryDao.getById(libraryEntryId)?.annictSeason()
        if (season == null) {
            Timber.i("シーズン不明のため全件同期: id=$libraryEntryId")
            sync()
            return
        }
        fetchAllPages(seasons = listOf(season))
            .onSuccess { entries ->
                val entry = entries.firstOrNull { it.id == libraryEntryId }
                if (entry != null) {
                    libraryEntryDao.upsert(entry.toEntity())
                    Timber.i("エントリー更新完了: id=$libraryEntryId")
                } else {
                    Timber.i("シーズン内に見つからないため全件同期: id=$libraryEntryId, season=$season")
                    sync()
                }
            }
            .onFailure { e ->
                Timber.e(e, "エントリー更新失敗: id=$libraryEntryId")
            }
    }

    /**
     * ライブラリに無い作品にステータスを付けたとき（さがす画面から開いた作品など）、その作品のエントリーを手元に足す。
     * ライブラリの対象外のステータス・既に手元にある作品は何もしない。
     * syncEntry と同じく作品のシーズンで絞った一覧から探す。シーズン不明なら全件同期に任せる。
     */
    suspend fun addWorkIfMissing(work: Work, status: StatusState) {
        if (status !in targetStates) return
        if (libraryEntryDao.getByWorkId(work.id) != null) return
        val season = AnimeSeason.of(work.seasonYear, work.seasonName)
        if (season == null) {
            Timber.i("シーズン不明のため全件同期: workId=${work.id}")
            sync()
            return
        }
        fetchAllPages(seasons = listOf(season.toAnnictParam()))
            .onSuccess { entries ->
                val entry = entries.firstOrNull { it.work.id == work.id }
                if (entry != null) {
                    libraryEntryDao.upsert(entry.toEntity())
                    Timber.i("ライブラリに追加: workId=${work.id}")
                } else {
                    Timber.w("シーズン内に見つからないため追加しない: workId=${work.id}, season=$season")
                }
            }
            .onFailure { e ->
                Timber.e(e, "ライブラリへの追加に失敗: workId=${work.id}")
            }
    }

    /**
     * ライブラリで記録したあと、Annict に取り直しに行かず手元の行の「次の話」を進める。
     * 視聴予定の作品は記録時に視聴中へ変わるので、ステータスも合わせる。
     */
    suspend fun advanceEntry(libraryEntryId: String, nextEpisode: Episode?) {
        val entity = libraryEntryDao.getById(libraryEntryId) ?: return
        val watching = StatusState.WATCHING.name
        val wannaWatch = StatusState.WANNA_WATCH.name
        libraryEntryDao.upsert(
            entity.copy(
                nextEpisodeId = nextEpisode?.id,
                nextEpisodeNumber = nextEpisode?.number,
                nextEpisodeNumberText = nextEpisode?.numberText,
                nextEpisodeTitle = nextEpisode?.title,
                statusState = if (entity.statusState == wannaWatch) watching else entity.statusState,
                workViewerStatusState = if (entity.workViewerStatusState == wannaWatch) {
                    watching
                } else {
                    entity.workViewerStatusState
                }
            )
        )
        Timber.i("次の話を更新: id=$libraryEntryId, next=${nextEpisode?.number}")
    }

    /**
     * 詳細画面などでステータスを変えたとき、Annict に取り直しに行かず手元に反映する。
     * ライブラリの対象外（視聴完了・中止など）になったら手元から消す。
     */
    suspend fun applyStatus(libraryEntryId: String, status: StatusState) {
        if (status !in targetStates) {
            removeEntry(libraryEntryId)
            Timber.i("対象外ステータスのため削除: id=$libraryEntryId, status=$status")
            return
        }
        val entity = libraryEntryDao.getById(libraryEntryId) ?: return
        libraryEntryDao.upsert(entity.copy(statusState = status.name, workViewerStatusState = status.name))
        Timber.i("ステータスを更新: id=$libraryEntryId, status=$status")
    }

    /** 視聴完了にした等でライブラリの対象外になったエントリーを手元から消す */
    suspend fun removeEntry(libraryEntryId: String) {
        libraryEntryDao.deleteById(libraryEntryId)
    }

    private suspend fun fetchAllPages(
        seasons: List<String>? = null
    ): Result<List<com.zelretch.aniiiiict.data.model.LibraryEntry>> {
        val allEntries = mutableListOf<com.zelretch.aniiiiict.data.model.LibraryEntry>()
        var cursor: String? = null
        var hasNextPage = true
        while (hasNextPage) {
            val result = repository.getLibraryEntries(targetStates, cursor, seasons)
            if (result.isFailure) return Result.failure(result.exceptionOrNull()!!)
            val page = result.getOrThrow()
            allEntries.addAll(page.entries)
            hasNextPage = page.hasNextPage
            cursor = page.endCursor
            Timber.i("ページ取得: ${page.entries.size}件, hasNextPage=$hasNextPage")
        }
        return Result.success(allEntries)
    }
}

/** Annict の seasons 引数の形式（例: "2024-autumn"） */
private fun LibraryEntryEntity.annictSeason(): String? {
    val year = workSeasonYear ?: return null
    val name = workSeasonName ?: return null
    return "$year-${name.lowercase()}"
}
