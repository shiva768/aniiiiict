package com.zelretch.aniiiiict.data.repository

import com.annict.ViewerProgramsQuery
import com.annict.WorkDetailQuery
import com.annict.WorkSeriesListQuery
import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.model.Episode
import com.zelretch.aniiiiict.data.model.LibraryEntriesPage
import com.zelretch.aniiiiict.data.model.PaginatedRecords
import com.zelretch.aniiiiict.data.model.RecordTimestampsPage
import com.zelretch.aniiiiict.data.model.WatchedWorksPage
import com.zelretch.aniiiiict.data.model.WorksPage

@Suppress("TooManyFunctions")
interface AnnictRepository {
    suspend fun isAuthenticated(): Boolean
    suspend fun getAuthUrl(): String
    suspend fun handleAuthCallback(code: String): Result<Unit>

    /** 保存しているアクセストークンを Annict 側で失効させる。トークンがなければ何もしない */
    suspend fun revokeAccessToken(): Result<Unit>
    suspend fun createRecord(episodeId: String, workId: String): Result<Unit>
    suspend fun getRawProgramsData(): Result<List<ViewerProgramsQuery.Node?>>
    suspend fun getRecords(after: String? = null): Result<PaginatedRecords>

    /** 記録の日時だけを新しい順に取得する（統計の集計用） */
    suspend fun getRecordTimestamps(after: String? = null): Result<RecordTimestampsPage>

    /** 「見た」にした作品と、見たにした日時を取得する（統計の集計用） */
    suspend fun getWatchedWorks(after: String? = null): Result<WatchedWorksPage>
    suspend fun deleteRecord(recordId: String): Result<Unit>
    suspend fun updateWorkViewStatus(workId: String, state: StatusState): Result<Unit>
    suspend fun getWorkDetail(workId: String): Result<WorkDetailQuery.Node?>
    suspend fun getWorkSeriesList(workId: String): Result<WorkSeriesListQuery.Node?>

    /** seasons は Annict の "2024-autumn" 形式。指定するとそのシーズンの作品だけに絞る */
    suspend fun getLibraryEntries(
        states: List<StatusState>,
        after: String? = null,
        seasons: List<String>? = null
    ): Result<LibraryEntriesPage>

    /** 作品の全エピソードを話数順で取得する（ページングは内部で辿る） */
    suspend fun getWorkEpisodes(workId: String): Result<List<Episode>>

    /**
     * Annict 全体から作品を探す（ウォッチャー数の多い順）。
     * titles でタイトル検索、seasons（"2024-autumn" 形式）でシーズンを絞る。
     */
    suspend fun searchWorks(
        titles: List<String>? = null,
        seasons: List<String>? = null,
        after: String? = null
    ): Result<WorksPage>
}
