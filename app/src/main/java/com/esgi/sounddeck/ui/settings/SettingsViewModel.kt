package com.esgi.sounddeck.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi.sounddeck.SoundDeckApplication
import com.esgi.sounddeck.domain.model.ThemeMode
import com.esgi.sounddeck.domain.repository.FreesoundRepository
import com.esgi.sounddeck.domain.repository.SettingsRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val freesoundRepository: FreesoundRepository,
) : ViewModel() {

    private val message = MutableStateFlow<SettingsMessage?>(null)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            settingsRepository.themeMode,
            freesoundRepository.observeRecentSearches(),
            message,
        ) { themeMode, recentSearches, message ->
            SettingsUiState(themeMode = themeMode, cachedSearchCount = recentSearches.size, message = message)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SettingsUiState(),
        )

    fun onThemeModeChange(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun onClearCache() {
        viewModelScope.launch {
            message.value = try {
                freesoundRepository.clearCache()
                SettingsMessage.CACHE_CLEARED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SettingsMessage.ERROR
            }
        }
    }

    fun onMessageShown() {
        message.value = null
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SoundDeckApplication).container
                SettingsViewModel(container.settingsRepository, container.freesoundRepository)
            }
        }
    }
}
