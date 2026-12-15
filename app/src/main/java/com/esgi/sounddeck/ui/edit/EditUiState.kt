package com.esgi.sounddeck.ui.edit

sealed interface EditUiState {
    data object Loading : EditUiState

    data object NotFound : EditUiState

    /**
     * @property startMs and [endMs] delimit the part of the sound kept in the copy.
     * @property gainPercent volume of the copy, 100 keeping the original volume.
     * @property savedSoundId set once the copy is saved: the screen then opens it.
     */
    data class Editing(
        val durationMs: Long,
        val name: String,
        val startMs: Long,
        val endMs: Long,
        val gainPercent: Int = 100,
        val waveform: List<Float> = emptyList(),
        val isPreviewPlaying: Boolean = false,
        val isSaving: Boolean = false,
        val hasError: Boolean = false,
        val savedSoundId: Long? = null,
    ) : EditUiState {
        val selectionMs: Long get() = endMs - startMs

        val canSave: Boolean
            get() = name.isNotBlank() && selectionMs >= EditViewModel.MIN_SELECTION_MS && !isSaving
    }
}
