package com.zelretch.aniiiiict.data.model

import java.time.Instant

/**
 * 「見た」にした作品（統計の集計用）
 *
 * @property watchedAt 「見た」にした日時
 */
data class WatchedWork(
    val workId: String,
    val watchedAt: Instant
)

/**
 * 「見た」にした作品の1ページ分
 *
 * @property totalCount Annict 上の「見た」の作品数
 */
data class WatchedWorksPage(
    val totalCount: Int,
    val works: List<WatchedWork>,
    val hasNextPage: Boolean,
    val endCursor: String?
)
