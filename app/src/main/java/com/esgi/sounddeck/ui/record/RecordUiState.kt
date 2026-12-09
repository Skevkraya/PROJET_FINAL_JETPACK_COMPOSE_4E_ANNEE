package com.esgi.sounddeck.ui.record

import com.esgi.sounddeck.ui.common.formatDuration

enum class RecordPhase {
    READY,
    RECORDING,

    /** A recording is waiting to be played back, named and saved, or discarded. */
    RECORDED,
}

/** One-shot feedback, cleared by the screen once shown. */
enum class RecordMessage {
    TOO_SHORT,
    SAVED,
    ERROR,
}

data class RecordUiState(
    val phase: RecordPhase = RecordPhase.READY,
    val elapsedMs: Long = 0,
    val name: String = "",
    val isPreviewPlaying: Boolean = false,
    val isSaving: Boolean = false,
    val message: RecordMessage? = null,
) {
    /** Elapsed time as `m:ss`, rounded down like a stopwatch. */
    val elapsed: String get() = formatDuration((elapsedMs / 1_000).toDouble())

    val canSave: Boolean get() = phase == RecordPhase.RECORDED && name.isNotBlank() && !isSaving
}
