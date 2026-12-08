package com.zelretch.aniiiiict.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 古いバージョンの DB から最新へ、ライブラリや優先度を消さずに移行できることを確認する。
 * スキーマは export していないので、v2 のテーブルは Room が生成していた DDL で直接作る。
 */
@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "migration-test.db"

    @Before
    fun setUp() {
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    /** Room が v2 で生成していた library_entries を作り、エントリーを 1 件入れておく */
    private fun createV2Database(): SQLiteDatabase {
        val db = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(dbName), null)
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `library_entries` (`id` TEXT NOT NULL, `workId` TEXT NOT NULL, " +
                "`workTitle` TEXT NOT NULL, `workMedia` TEXT, `workSeasonName` TEXT, `workSeasonYear` INTEGER, " +
                "`workViewerStatusState` TEXT NOT NULL, `workMalAnimeId` TEXT, " +
                "`workNoEpisodes` INTEGER NOT NULL, " +
                "`workImageUrl` TEXT, `nextEpisodeId` TEXT, `nextEpisodeNumber` INTEGER, " +
                "`nextEpisodeNumberText` TEXT, `nextEpisodeTitle` TEXT, `statusState` TEXT, " +
                "`fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)"
        )
        db.execSQL(
            "INSERT INTO library_entries (id, workId, workTitle, workViewerStatusState, workNoEpisodes, " +
                "fetchedAt) VALUES ('entry1', 'work1', 'テスト', 'WATCHING', 0, 0)"
        )
        db.version = 2
        return db
    }

    /** 本番と同じ設定で開く */
    private fun openDatabase(): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
        .addMigrations(AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5)
        .fallbackToDestructiveMigrationFrom(true, 1)
        .build()

    @Test
    fun migrate2ToLatest_ライブラリが残り優先度と統計のテーブルが使える() {
        // Arrange
        createV2Database().close()

        // Act
        val database = openDatabase()

        // Assert
        runBlocking {
            assertEquals(listOf("entry1"), database.libraryEntryDao().getAll().map { it.id })
            database.workPriorityDao().upsert(WorkPriorityEntity("work1", "TIER1"))
            assertEquals("TIER1", database.workPriorityDao().get("work1")?.priority)
            database.watchRecordDao().insertAll(listOf(WatchRecordEntity("record1", 0)))
            assertEquals(1, database.watchRecordDao().count())
            database.watchedWorkDao().insertAll(listOf(WatchedWorkEntity("work1", 0)))
            assertEquals(1, database.watchedWorkDao().count())
        }
        database.close()
    }

    @Test
    fun migrate3ToLatest_優先度が残る() {
        // Arrange: v3 の DB（優先度を 1 件設定済み）
        createV2Database().use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `work_priorities` " +
                    "(`workId` TEXT NOT NULL, `priority` TEXT NOT NULL, PRIMARY KEY(`workId`))"
            )
            db.execSQL("INSERT INTO work_priorities (workId, priority) VALUES ('work1', 'TIER2')")
            db.version = 3
        }

        // Act
        val database = openDatabase()

        // Assert
        runBlocking {
            assertEquals("TIER2", database.workPriorityDao().get("work1")?.priority)
            assertEquals(listOf("entry1"), database.libraryEntryDao().getAll().map { it.id })
            assertEquals(0, database.watchRecordDao().count())
            assertEquals(0, database.watchedWorkDao().count())
        }
        database.close()
    }

    @Test
    fun migrate4ToLatest_取り込み済みの記録が残り見た作品の表が使える() {
        // Arrange: v4 の DB（話数の統計だけの版で、記録を 1 件取り込み済み）
        createV2Database().use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `work_priorities` " +
                    "(`workId` TEXT NOT NULL, `priority` TEXT NOT NULL, PRIMARY KEY(`workId`))"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `watch_records` " +
                    "(`id` TEXT NOT NULL, `watchedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL("INSERT INTO work_priorities (workId, priority) VALUES ('work1', 'TIER3')")
            db.execSQL("INSERT INTO watch_records (id, watchedAt) VALUES ('record1', 0)")
            db.version = 4
        }

        // Act
        val database = openDatabase()

        // Assert
        runBlocking {
            assertEquals("TIER3", database.workPriorityDao().get("work1")?.priority)
            assertEquals(1, database.watchRecordDao().count())
            database.watchedWorkDao().insertAll(listOf(WatchedWorkEntity("work1", 0)))
            assertEquals(1, database.watchedWorkDao().count())
        }
        database.close()
    }
}
