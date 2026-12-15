package com.esgi.sounddeck.data.remote

import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface AudioDownloader {
    /** Downloads [url] into [target]. Throws on network errors. */
    suspend fun download(url: String, target: File)
}

/**
 * Streams the response straight into the file, so a sound never has to fit in memory.
 * Writing happens on [ioDispatcher], as file access must not block the main thread.
 */
class FreesoundAudioDownloader(
    private val api: FreesoundApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AudioDownloader {

    override suspend fun download(url: String, target: File) {
        val body = api.download(url)
        withContext(ioDispatcher) {
            body.use { response ->
                response.byteStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }
}
