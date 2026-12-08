package com.zelretch.aniiiiict.data.model

import java.time.Instant

/** 記録した日時だけを持つ軽い記録（統計の集計用） */
data class RecordTimestamp(
    val id: String,
    val createdAt: Instant
)

/**
 * 記録日時の1ページ分（新しい順）
 *
 * @property totalCount Annict 上の記録の総数
 */
data class RecordTimestampsPage(
    val totalCount: Int,
    val timestamps: List<RecordTimestamp>,
    val hasNextPage: Boolean,
    val endCursor: String?
)
