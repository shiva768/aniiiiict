package com.zelretch.aniiiiict.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 統計用に持っておく記録の日時。Annict から取り直せるキャッシュ。
 *
 * @property watchedAt 記録した日時（エポックミリ秒）
 */
@Entity(tableName = "watch_records")
data class WatchRecordEntity(
    @PrimaryKey val id: String,
    val watchedAt: Long
)
