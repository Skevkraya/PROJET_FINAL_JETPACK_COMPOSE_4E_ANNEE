package com.esgi.sounddeck.data.local

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.esgi.sounddeck.data.local.SoundDeckDatabase.Companion.HOME_SOUNDBOARD_ID
import com.esgi.sounddeck.domain.model.SoundOrigin

/** Inserts the "Accueil" soundboard and the bundled demo sounds when the database is first created. */
internal class SeedCallback(private val packageName: String) : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        db.execSQL(
            "INSERT INTO soundboards (id, name, createdAt) VALUES (?, ?, ?)",
            arrayOf<Any?>(HOME_SOUNDBOARD_ID, HOME_SOUNDBOARD_NAME, now),
        )
        DEMO_SOUNDS.forEachIndexed { index, demo ->
            val soundId = index + 1L
            db.execSQL(
                "INSERT INTO sounds (id, name, uri, durationMs, origin, createdAt, isFavorite, author) " +
                    "VALUES (?, ?, ?, ?, ?, ?, 0, ?)",
                arrayOf<Any?>(
                    soundId,
                    demo.name,
                    "android.resource://$packageName/raw/${demo.resourceName}",
                    demo.durationMs,
                    SoundOrigin.IMPORTED.name,
                    now - index,
                    DEMO_AUTHOR,
                ),
            )
            db.execSQL(
                "INSERT INTO soundboard_buttons (soundboardId, soundId, position) VALUES (?, ?, ?)",
                arrayOf<Any?>(HOME_SOUNDBOARD_ID, soundId, index),
            )
        }
    }

    private data class DemoSound(val name: String, val resourceName: String, val durationMs: Long)

    private companion object {
        const val HOME_SOUNDBOARD_NAME = "Accueil"
        const val DEMO_AUTHOR = "SoundDeck"
        val DEMO_SOUNDS = listOf(
            DemoSound(name = "Bip", resourceName = "demo_beep", durationMs = 600),
            DemoSound(name = "Ding", resourceName = "demo_ding", durationMs = 1500),
            DemoSound(name = "Buzz", resourceName = "demo_buzz", durationMs = 800),
        )
    }
}
