package com.esgi.sounddeck.ui.settings

import com.esgi.sounddeck.domain.model.ThemeMode
import com.esgi.sounddeck.domain.repository.FakeFreesoundRepository
import com.esgi.sounddeck.domain.repository.FakeSettingsRepository
import com.esgi.sounddeck.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settingsRepository = FakeSettingsRepository()
    private val freesoundRepository = FakeFreesoundRepository().apply {
        recentSearches.value = listOf("rain", "applause")
    }

    private fun TestScope.createViewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(settingsRepository, freesoundRepository)
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `shows the saved theme and the number of cached searches`() = runTest {
        settingsRepository.themeMode.value = ThemeMode.DARK

        val state = createViewModel().uiState.value

        assertEquals(ThemeMode.DARK, state.themeMode)
        assertEquals(2, state.cachedSearchCount)
        assertTrue(state.canClearCache)
    }

    @Test
    fun `choosing a theme saves it`() = runTest {
        val viewModel = createViewModel()

        viewModel.onThemeModeChange(ThemeMode.LIGHT)

        assertEquals(ThemeMode.LIGHT, settingsRepository.themeMode.value)
        assertEquals(ThemeMode.LIGHT, viewModel.uiState.value.themeMode)
    }

    @Test
    fun `clearing the cache empties it and confirms`() = runTest {
        val viewModel = createViewModel()

        viewModel.onClearCache()

        val state = viewModel.uiState.value
        assertEquals(0, state.cachedSearchCount)
        assertFalse(state.canClearCache)
        assertEquals(SettingsMessage.CACHE_CLEARED, state.message)
    }

    @Test
    fun `a failure while clearing the cache shows an error and keeps the searches`() = runTest {
        freesoundRepository.failOnClear = true
        val viewModel = createViewModel()

        viewModel.onClearCache()

        assertEquals(SettingsMessage.ERROR, viewModel.uiState.value.message)
        assertEquals(2, viewModel.uiState.value.cachedSearchCount)
    }

    @Test
    fun `the message is cleared once shown`() = runTest {
        val viewModel = createViewModel()
        viewModel.onClearCache()

        viewModel.onMessageShown()

        assertNull(viewModel.uiState.value.message)
    }
}
