package com.zelretch.aniiiiict.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * スキーマを変えるときは version を上げ、必ず Migration を書くこと。
 * work_priorities は端末内にしか無いデータなので、破壊的マイグレーションで消してはいけない。
 */
@Database(
    entities = [
        LibraryEntryEntity::class,
        WorkPriorityEntity::class,
        WatchRecordEntity::class,
        WatchedWorkEntity::class
    ],
    version = 5
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun libraryEntryDao(): LibraryEntryDao
    abstract fun workPriorityDao(): WorkPriorityDao
    abstract fun watchRecordDao(): WatchRecordDao
    abstract fun watchedWorkDao(): WatchedWorkDao

    companion object {
        @Suppress("MagicNumber") // スキーマのバージョン番号
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `work_priorities` " +
                        "(`workId` TEXT NOT NULL, `priority` TEXT NOT NULL, PRIMARY KEY(`workId`))"
                )
            }
        }

        @Suppress("MagicNumber") // スキーマのバージョン番号
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `watch_records` " +
                        "(`id` TEXT NOT NULL, `watchedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        @Suppress("MagicNumber") // スキーマのバージョン番号
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `watched_works` " +
                        "(`workId` TEXT NOT NULL, `watchedAt` INTEGER NOT NULL, PRIMARY KEY(`workId`))"
                )
            }
        }
    }
}
