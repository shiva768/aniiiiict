package com.zelretch.aniiiiict.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class WatchedWorkDao {
    @Query("SELECT watchedAt FROM watched_works")
    abstract suspend fun getAllWatchedAt(): List<Long>

    @Query("SELECT COUNT(*) FROM watched_works")
    abstract suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(works: List<WatchedWorkEntity>)

    @Query("DELETE FROM watched_works")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun replaceAll(works: List<WatchedWorkEntity>) {
        deleteAll()
        insertAll(works)
    }
}
