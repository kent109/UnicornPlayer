package com.unicorn.player.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import com.unicorn.player.model.AiModelEntity
import com.unicorn.player.model.Song
import com.unicorn.player.model.Playlist
import com.unicorn.player.model.PlaylistSong
import com.unicorn.player.model.Cover

@Database(
    entities = [Song::class, Playlist::class, PlaylistSong::class, Cover::class, AiModelEntity::class],
    version = 7,
    exportSchema = false
)
abstract class MusicDatabase : RoomDatabase() {

    abstract fun songDao(): SongDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun coverDao(): CoverDao
    abstract fun aiModelDao(): AiModelDao

    companion object {
        @Volatile
        private var INSTANCE: MusicDatabase? = null

        /**
         * 版本 3 → 4：playlists 表新增 icon、updatedAt 列
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE playlists ADD COLUMN icon TEXT NOT NULL DEFAULT 'ic_playlist'")
                database.execSQL("ALTER TABLE playlists ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * 版本 4 → 5：playlists 表新增 coverPath 列；新增 covers 表（歌手/专辑自定义封面）
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE playlists ADD COLUMN coverPath TEXT NOT NULL DEFAULT ''")
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `covers` (" +
                        "`type` INTEGER NOT NULL, `name` TEXT NOT NULL, " +
                        "`coverPath` TEXT NOT NULL, PRIMARY KEY(`type`, `name`))"
                )
            }
        }

        /**
         * 版本 5 → 6：songs 表新增 genre 列（流派）
         */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE songs ADD COLUMN genre TEXT NOT NULL DEFAULT '<unknown>'")
            }
        }

        /**
         * 版本 6 → 7：新增 ai_models 表（AI 模型缓存）
         */
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ai_models` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`providerId` TEXT NOT NULL, `modelId` TEXT NOT NULL, " +
                        "`displayName` TEXT NOT NULL, `isCustom` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_ai_models_providerId_modelId` " +
                        "ON `ai_models` (`providerId`, `modelId`)"
                )
            }
        }

        fun getDatabase(context: Context): MusicDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MusicDatabase::class.java,
                    "music_database"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7) // 增量迁移，不清库
                    // 仅降级时允许破坏性迁移（正常 APK 升级不会降级）。
                    // 不要用 fallbackToDestructiveMigration()：未来漏写 Migration 时
                    // 它会静默清空用户数据；保留缺失时 Room 直接抛异常，问题立刻暴露
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}