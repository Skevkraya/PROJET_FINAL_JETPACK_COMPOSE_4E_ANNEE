package com.esgi.sounddeck.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.esgi.sounddeck.data.local.entity.CachedSearchResultEntity
import com.esgi.sounddeck.data.local.entity.SoundboardButtonEntity
import com.esgi.sounddeck.domain.model.HOME_SOUNDBOARD_ID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SoundDeckDatabaseTest {

    private lateinit var database: SoundDeckDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SoundDeckDatabase::class.java)
            .addCallback(SeedCallback(context.packageName))
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun seedCreatesHomeSoundboardWithDemoButtons() = runTest {
        val home = database.soundboardDao().observeById(HOME_SOUNDBOARD_ID).first()
        val buttons = database.soundboardButtonDao().observeButtonsWithSounds(HOME_SOUNDBOARD_ID).first()

        assertEquals("Accueil", home?.name)
        assertEquals(listOf("Bip", "Ding", "Buzz"), buttons.map { it.sound.name })
    }

    @Test
    fun deletingSoundDeletesItsButtons() = runTest {
        val buttonsBefore = database.soundboardButtonDao().observeButtonsWithSounds(HOME_SOUNDBOARD_ID).first()
        val deletedSoundId = buttonsBefore.first().sound.id

        database.soundDao().deleteById(deletedSoundId)

        val buttonsAfter = database.soundboardButtonDao().observeButtonsWithSounds(HOME_SOUNDBOARD_ID).first()
        assertEquals(buttonsBefore.size - 1, buttonsAfter.size)
        assertEquals(false, buttonsAfter.any { it.sound.id == deletedSoundId })
    }

    @Test
    fun removingButtonKeepsTheSound() = runTest {
        val button = database.soundboardButtonDao().observeButtonsWithSounds(HOME_SOUNDBOARD_ID).first().first()

        database.soundboardButtonDao().deleteById(button.button.id)

        assertNotNull(database.soundDao().getById(button.sound.id))
    }

    @Test
    fun sameSoundCannotBeAddedTwiceToSameSoundboard() = runTest {
        val soundId = database.soundboardButtonDao().observeButtonsWithSounds(HOME_SOUNDBOARD_ID).first().first().sound.id

        val rowId = database.soundboardButtonDao().insert(
            SoundboardButtonEntity(soundboardId = HOME_SOUNDBOARD_ID, soundId = soundId, position = 99),
        )

        assertEquals(-1L, rowId)
        assertEquals(3, database.soundboardButtonDao().observeButtonsWithSounds(HOME_SOUNDBOARD_ID).first().size)
    }

    @Test
    fun nextPositionFollowsTheLastButton() = runTest {
        assertEquals(3, database.soundboardButtonDao().nextPosition(HOME_SOUNDBOARD_ID))
    }

    @Test
    fun favoriteFlagIsUpdated() = runTest {
        database.soundDao().setFavorite(id = 1, isFavorite = true)

        assertEquals(true, database.soundDao().getById(1)?.isFavorite)
        assertNull(database.soundDao().findByFreesoundId(123))
    }

    private fun cachedResult(searchText: String, position: Int, name: String, cachedAt: Long) =
        CachedSearchResultEntity(
            searchText = searchText,
            position = position,
            freesoundId = position.toLong(),
            name = name,
            durationMs = 1_000,
            author = "alice",
            previewUrl = "https://cdn.freesound.org/previews/$position-hq.mp3",
            license = null,
            cachedAt = cachedAt,
        )

    @Test
    fun replacingSearchResultsKeepsOnlyTheNewOnes() = runTest {
        val dao = database.searchCacheDao()
        dao.replaceResults(
            "applause",
            listOf(cachedResult("applause", 0, "Old 1", 1), cachedResult("applause", 1, "Old 2", 1)),
            keep = 10,
        )

        dao.replaceResults("applause", listOf(cachedResult("applause", 0, "New", 2)), keep = 10)

        assertEquals(listOf("New"), dao.getResults("applause").map { it.name })
    }

    @Test
    fun onlyTheMostRecentSearchesAreKept() = runTest {
        val dao = database.searchCacheDao()
        listOf("applause", "horn", "drum").forEachIndexed { index, search ->
            dao.replaceResults(search, listOf(cachedResult(search, 0, search, cachedAt = index.toLong())), keep = 2)
        }

        assertEquals(listOf("drum", "horn"), dao.observeRecentSearches(limit = 10).first())
        assertEquals(emptyList<CachedSearchResultEntity>(), dao.getResults("applause"))
    }
}
