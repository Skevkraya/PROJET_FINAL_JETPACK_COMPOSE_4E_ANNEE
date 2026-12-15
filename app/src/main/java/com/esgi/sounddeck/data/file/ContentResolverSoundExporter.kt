package com.esgi.sounddeck.data.file

import android.content.Context
import android.net.Uri
import com.esgi.sounddeck.domain.repository.SoundExporter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Copies with the [android.content.ContentResolver], which reads every kind of sound URI
 * (`file://`, app resources) and writes to the document the user picked in the system file picker,
 * so no storage permission is needed.
 */
class ContentResolverSoundExporter(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SoundExporter {

    override suspend fun export(sourceUri: String, targetUri: String) {
        withContext(ioDispatcher) {
            val resolver = context.contentResolver
            val input = checkNotNull(resolver.openInputStream(Uri.parse(sourceUri))) { "Cannot read $sourceUri" }
            input.use {
                // "wt" truncates the target: a shorter file must not keep the end of a previous one.
                val output = checkNotNull(resolver.openOutputStream(Uri.parse(targetUri), "wt")) { "Cannot write" }
                output.use { input.copyTo(it) }
            }
        }
    }
}
