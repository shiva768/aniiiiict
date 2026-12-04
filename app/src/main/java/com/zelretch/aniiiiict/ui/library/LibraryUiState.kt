package com.zelretch.aniiiiict.ui.library

import com.annict.type.SeasonName
import com.annict.type.StatusState
import com.zelretch.aniiiiict.data.model.Episode
import com.zelretch.aniiiiict.data.model.LibraryEntry
import com.zelretch.aniiiiict.data.model.WorkPriority

enum class LibrarySortOrder {
    TITLE_ASC,
    SEASON_DESC,
    SEASON_ASC
}

data class LibraryFilterState(
    val selectedMedia: Set<String> = emptySet(),
    val selectedStatuses: Set<StatusState> = emptySet(),
    val selectedYears: Set<Int> = emptySet(),
    val selectedSeasons: Set<SeasonName> = emptySet(),
    val searchQuery: String = "",
    val sortOrder: LibrarySortOrder = LibrarySortOrder.SEASON_DESC
)

/** カードの「まとめて」で展開する未視聴エピソード一覧の状態 */
sealed interface BulkEpisodesState {
    data object Loading : BulkEpisodesState
    data class Loaded(val episodes: List<Episode>) : BulkEpisodesState
    data class Error(val message: String) : BulkEpisodesState
}

/** 最終話を記録したときに出す「視聴完了にしますか？」ダイアログの対象 */
data class FinaleConfirmation(
    val entryId: String,
    val workId: String,
    val episodeNumber: Int
)

/** 優先度を別端末へ渡す（QR / テキスト）ダイアログの状態 */
sealed interface PriorityTransferState {
    /** この端末の優先度を QR で見せている */
    data class Export(val payload: String, val counts: Map<WorkPriority, Int>) : PriorityTransferState

    /** 読み取った優先度で置き換えてよいか確認している */
    data class ConfirmImport(val priorities: Map<String, WorkPriority>) : PriorityTransferState {
        val counts: Map<WorkPriority, Int> get() = priorities.tierCounts()
    }
}

/** Tier1〜3 それぞれの件数（無印は数えない） */
fun Map<String, WorkPriority>.tierCounts(): Map<WorkPriority, Int> =
    listOf(WorkPriority.TIER1, WorkPriority.TIER2, WorkPriority.TIER3).associateWith { tier ->
        values.count { it == tier }
    }

data class LibraryUiState(
    val entries: List<LibraryEntry> = emptyList(),
    val allEntries: List<LibraryEntry> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSyncing: Boolean = false,
    val filterState: LibraryFilterState = LibraryFilterState(),
    val availableMedia: List<String> = emptyList(),
    val availableStatuses: List<StatusState> = emptyList(),
    val availableYears: List<Int> = emptyList(),
    val availableSeasons: List<SeasonName> = emptyList(),
    val isFilterVisible: Boolean = false,
    val recordingEntryId: String? = null,
    // 「まとめて」を展開中のエントリー（同時に展開するのは1件だけ）
    val bulkRecordEntryId: String? = null,
    val bulkEpisodes: BulkEpisodesState? = null,
    val finaleConfirmation: FinaleConfirmation? = null,
    val priorityTransfer: PriorityTransferState? = null,
    // 優先度の受け渡しで出す一言（トースト）。一覧を差し替える error とは分ける
    val priorityTransferMessage: String? = null
)
