package com.esgi.sounddeck.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.esgi.sounddeck.data.local.dao.SearchCacheDao
import com.esgi.sounddeck.data.local.dao.SoundDao
import com.esgi.sounddeck.data.local.dao.SoundboardButtonDao
import com.esgi.sounddeck.data.local.dao.SoundboardDao
import com.esgi.sounddeck.data.local.entity.CachedSearchResultEntity
import com.esgi.sounddeck.data.local.entity.SoundEntity
import com.esgi.sounddeck.data.local.entity.SoundboardButtonEntity
import com.esgi.sounddeck.data.local.entity.SoundboardEntity

@Database(
    entities = [
        SoundEntity::class,
        SoundboardEntity::class,
        SoundboardButtonEntity::class,
        CachedSearchResultEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class SoundDeckDatabase : RoomDatabase() {

    abstract fun soundDao(): SoundDao

    abstract fun soundboardDao(): SoundboardDao

    abstract fun soundboardButtonDao(): SoundboardButtonDao

    abstract fun searchCacheDao(): SearchCacheDao

    companion object {
        private const val DATABASE_NAME = "sounddeck.db"

        /** Version 2 adds the search cache; the user's sounds and soundboards are kept. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_search_results` (
                        `searchText` TEXT NOT NULL,
                        `position` INTEGER NOT NULL,
                        `freesoundId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `author` TEXT NOT NULL,
                        `previewUrl` TEXT NOT NULL,
                        `license` TEXT,
                        `cachedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`searchText`, `position`)
                    )
                    """.trimIndent(),
                )
            }
        }

        fun create(context: Context): SoundDeckDatabase =
            Room.databaseBuilder(context, SoundDeckDatabase::class.java, DATABASE_NAME)
                .addCallback(SeedCallback(context.packageName))
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
