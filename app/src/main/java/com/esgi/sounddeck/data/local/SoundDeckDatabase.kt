package com.esgi.sounddeck.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.esgi.sounddeck.data.local.dao.SoundDao
import com.esgi.sounddeck.data.local.dao.SoundboardButtonDao
import com.esgi.sounddeck.data.local.dao.SoundboardDao
import com.esgi.sounddeck.data.local.entity.SoundEntity
import com.esgi.sounddeck.data.local.entity.SoundboardButtonEntity
import com.esgi.sounddeck.data.local.entity.SoundboardEntity

@Database(
    entities = [SoundEntity::class, SoundboardEntity::class, SoundboardButtonEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SoundDeckDatabase : RoomDatabase() {

    abstract fun soundDao(): SoundDao

    abstract fun soundboardDao(): SoundboardDao

    abstract fun soundboardButtonDao(): SoundboardButtonDao

    companion object {
        const val HOME_SOUNDBOARD_ID = 1L
        private const val DATABASE_NAME = "sounddeck.db"

        fun create(context: Context): SoundDeckDatabase =
            Room.databaseBuilder(context, SoundDeckDatabase::class.java, DATABASE_NAME)
                .addCallback(SeedCallback(context.packageName))
                .build()
    }
}
