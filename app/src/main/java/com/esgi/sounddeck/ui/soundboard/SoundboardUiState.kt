package com.esgi.sounddeck.ui.soundboard

/** Number of tile colors in the palette (see `tileColorsLight` / `tileColorsDark`). */
const val TILE_COLOR_COUNT = 6

data class SoundboardUiState(
    val isLoading: Boolean = true,
    val tiles: List<SoundTileUi> = emptyList(),
) {
    val playingCount: Int get() = tiles.count { it.isPlaying }
    val isEmpty: Boolean get() = !isLoading && tiles.isEmpty()
}

data class SoundTileUi(
    val buttonId: Long,
    val soundId: Long,
    val name: String,
    val uri: String,
    val duration: String,
    val isPlaying: Boolean,
    val colorIndex: Int,
)
