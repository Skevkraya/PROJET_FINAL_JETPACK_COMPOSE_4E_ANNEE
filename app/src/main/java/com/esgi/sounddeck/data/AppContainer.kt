package com.esgi.sounddeck.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.esgi.sounddeck.BuildConfig
import com.esgi.sounddeck.audio.AudioEditor
import com.esgi.sounddeck.audio.AudioPlayer
import com.esgi.sounddeck.audio.AudioRecorder
import com.esgi.sounddeck.audio.ExoAudioPlayer
import com.esgi.sounddeck.audio.MediaAudioEditor
import com.esgi.sounddeck.audio.MediaAudioRecorder
import com.esgi.sounddeck.audio.MediaWaveformReader
import com.esgi.sounddeck.audio.WaveformReader
import com.esgi.sounddeck.data.file.ContentResolverSoundExporter
import com.esgi.sounddeck.data.file.InternalSoundFileStorage
import com.esgi.sounddeck.data.file.SoundFileStorage
import com.esgi.sounddeck.data.local.SoundDeckDatabase
import com.esgi.sounddeck.data.remote.FreesoundApi
import com.esgi.sounddeck.data.remote.FreesoundApiFactory
import com.esgi.sounddeck.data.remote.FreesoundAudioDownloader
import com.esgi.sounddeck.data.remote.FreesoundRemoteDataSource
import com.esgi.sounddeck.data.repository.CachedFreesoundRepository
import com.esgi.sounddeck.data.repository.DataStoreSettingsRepository
import com.esgi.sounddeck.data.repository.FreesoundSoundImporter
import com.esgi.sounddeck.data.repository.RoomSoundRepository
import com.esgi.sounddeck.data.repository.RoomSoundboardRepository
import com.esgi.sounddeck.domain.repository.FreesoundRepository
import com.esgi.sounddeck.domain.repository.SettingsRepository
import com.esgi.sounddeck.domain.repository.SoundExporter
import com.esgi.sounddeck.domain.repository.SoundImporter
import com.esgi.sounddeck.domain.repository.SoundRepository
import com.esgi.sounddeck.domain.repository.SoundboardRepository
import java.io.File

/** Single DataStore instance for the whole app: DataStore must not be opened twice on the same file. */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

interface AppContainer {
    val soundRepository: SoundRepository
    val soundboardRepository: SoundboardRepository
    val soundFileStorage: SoundFileStorage
    val freesoundRepository: FreesoundRepository
    val soundImporter: SoundImporter
    val soundExporter: SoundExporter
    val settingsRepository: SettingsRepository

    /** Creates a new player; the caller owns it and must release it. */
    fun createAudioPlayer(): AudioPlayer

    /** Creates a new recorder; the caller owns it and must release it. */
    fun createAudioRecorder(): AudioRecorder

    val waveformReader: WaveformReader

    val audioEditor: AudioEditor
}

/**
 * @param context application context, safe to keep for the whole app lifetime.
 */
class DefaultAppContainer(private val context: Context) : AppContainer {

    private val database: SoundDeckDatabase by lazy { SoundDeckDatabase.create(context) }

    override val soundFileStorage: SoundFileStorage by lazy {
        InternalSoundFileStorage(File(context.filesDir, SOUNDS_DIRECTORY))
    }

    override val soundRepository: SoundRepository by lazy {
        RoomSoundRepository(database.soundDao(), soundFileStorage)
    }

    override val soundboardRepository: SoundboardRepository by lazy {
        RoomSoundboardRepository(database.soundboardDao(), database.soundboardButtonDao())
    }

    private val freesoundApi: FreesoundApi by lazy {
        FreesoundApiFactory.create(
            apiKey = BuildConfig.FREESOUND_API_KEY,
            enableLogging = BuildConfig.DEBUG,
        )
    }

    override val freesoundRepository: FreesoundRepository by lazy {
        CachedFreesoundRepository(FreesoundRemoteDataSource(freesoundApi), database.searchCacheDao())
    }

    override val soundExporter: SoundExporter by lazy { ContentResolverSoundExporter(context) }

    override val soundImporter: SoundImporter by lazy {
        FreesoundSoundImporter(FreesoundAudioDownloader(freesoundApi), soundFileStorage, soundRepository)
    }

    override val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(context.settingsDataStore)
    }

    override fun createAudioPlayer(): AudioPlayer = ExoAudioPlayer(context)

    override fun createAudioRecorder(): AudioRecorder = MediaAudioRecorder(context)

    override val waveformReader: WaveformReader by lazy { MediaWaveformReader(context) }

    override val audioEditor: AudioEditor by lazy { MediaAudioEditor(context) }

    private companion object {
        const val SOUNDS_DIRECTORY = "sounds"
    }
}
