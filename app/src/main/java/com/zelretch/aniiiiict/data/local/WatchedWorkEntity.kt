package com.zelretch.aniiiiict.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 統計用に持っておく「見た」にした作品。Annict から取り直せるキャッシュ。
 *
 * @property watchedAt 「見た」にした日時（エポックミリ秒）
 */
@Entity(tableName = "watched_works")
data class WatchedWorkEntity(
    @PrimaryKey val workId: String,
    val watchedAt: Long
)
