package com.esgi.sounddeck.ui.detail

private val forbiddenCharacters = Regex("""[\\/:*?"<>|]""")

/** Extension of the demo sounds, which are app resources whose URI has no extension. */
private const val RESOURCE_EXTENSION = "wav"

/**
 * File name proposed when exporting a sound: its name, without the characters that file systems refuse,
 * followed by the extension of its file.
 */
fun exportFileName(name: String, uri: String): String {
    val baseName = name.replace(forbiddenCharacters, "_").trim().ifEmpty { "son" }
    val lastSegment = uri.substringAfterLast('/')
    val extension = lastSegment.substringAfterLast('.', missingDelimiterValue = "").ifEmpty { RESOURCE_EXTENSION }
    return "$baseName.$extension"
}
