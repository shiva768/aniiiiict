package com.zelretch.aniiiiict.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class WatchRecordDao {
    @Query("SELECT id FROM watch_records")
    abstract suspend fun getAllIds(): List<String>

    @Query("SELECT watchedAt FROM watch_records")
    abstract suspend fun getAllWatchedAt(): List<Long>

    @Query("SELECT COUNT(*) FROM watch_records")
    abstract suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(records: List<WatchRecordEntity>)

    @Query("DELETE FROM watch_records")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun replaceAll(records: List<WatchRecordEntity>) {
        deleteAll()
        insertAll(records)
    }
}
