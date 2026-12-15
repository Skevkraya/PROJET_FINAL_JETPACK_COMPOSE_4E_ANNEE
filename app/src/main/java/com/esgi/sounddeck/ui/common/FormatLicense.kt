package com.esgi.sounddeck.ui.common

private val versionPattern = Regex("""/(\d+\.\d+)/?$""")

/**
 * Turns a Creative Commons license URL, as given by Freesound, into a short label:
 * `https://creativecommons.org/licenses/by-nc/3.0/` becomes `CC BY-NC 3.0`.
 * Unknown URLs are returned unchanged.
 */
fun formatLicense(url: String): String {
    val path = url.lowercase()
    val version = versionPattern.find(path)?.groupValues?.get(1)
    return when {
        "/publicdomain/zero/" in path -> "CC0 (domaine public)"
        "/licenses/" in path -> {
            val code = path.substringAfter("/licenses/").substringBefore('/').uppercase()
            listOfNotNull("CC $code", version).joinToString(" ")
        }
        else -> url
    }
}
