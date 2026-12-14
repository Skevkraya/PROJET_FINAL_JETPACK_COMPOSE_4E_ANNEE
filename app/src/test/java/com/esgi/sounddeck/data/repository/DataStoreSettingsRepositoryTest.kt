package com.esgi.sounddeck.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.esgi.sounddeck.domain.model.ThemeMode
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val file: File get() = File(tempFolder.root, "settings.preferences_pb")

    private fun dataStore(scope: CoroutineScope) =
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })

    private fun TestScope.createRepository() = DataStoreSettingsRepository(dataStore(backgroundScope))

    @Test
    fun `the theme follows the system until one is chosen`() = runTest {
        assertEquals(ThemeMode.SYSTEM, createRepository().themeMode.first())
    }

    @Test
    fun `the chosen theme is saved`() = runTest {
        val repository = createRepository()

        repository.setThemeMode(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, repository.themeMode.first())
    }

    @Test
    fun `an unknown saved value falls back to the system theme`() = runTest {
        val dataStore = dataStore(backgroundScope)
        dataStore.edit { it[stringPreferencesKey("theme_mode")] = "PINK" }

        assertEquals(ThemeMode.SYSTEM, DataStoreSettingsRepository(dataStore).themeMode.first())
    }
}
