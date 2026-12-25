package com.oneironaut.spatial.data

enum class DreamMood(val label: String) {
    WONDER("Wonder"),
    LUCID("Lucid"),
    SURREAL("Surreal"),
    NOSTALGIA("Nostalgia"),
    MYSTERY("Mystery");

    companion object {
        fun fromLabel(raw: String?): DreamMood {
            val needle = raw.orEmpty().trim()
            return entries.firstOrNull { it.label.equals(needle, ignoreCase = true) }
                ?: entries.firstOrNull { it.name.equals(needle, ignoreCase = true) }
                ?: SURREAL
        }
    }
}

enum class PipelineStage(val label: String, val progress: Float) {
    STORYBOARDING("Storyboarding", 0.18f),
    GENERATING_FRAMES("Generating frames", 0.48f),
    RENDERING_VIDEO("Rendering video", 0.78f),
    READY("Ready", 1f),
    FAILED("Needs attention", 0f);

    val isProcessing: Boolean
        get() = this == STORYBOARDING || this == GENERATING_FRAMES || this == RENDERING_VIDEO

    fun next(): PipelineStage =
        when (this) {
            STORYBOARDING -> GENERATING_FRAMES
            GENERATING_FRAMES -> RENDERING_VIDEO
            RENDERING_VIDEO -> READY
            READY -> READY
            FAILED -> FAILED
        }

    companion object {
        fun fromName(raw: String?): PipelineStage =
            entries.firstOrNull { it.name.equals(raw.orEmpty(), ignoreCase = true) } ?: STORYBOARDING
    }
}

data class StoryboardBeat(
    val index: Int,
    val title: String,
    val caption: String,
    val prompt: String,
)

data class Dream(
    val id: String,
    val title: String,
    val transcript: String,
    val loggedAtEpochMs: Long,
    val mood: DreamMood,
    val emotionalTone: String,
    val symbols: List<String>,
    val beats: List<StoryboardBeat>,
    val stage: PipelineStage,
    val framePaths: List<String> = emptyList(),
    val videoPath: String? = null,
    val seeded: Boolean = false,
    val palette: ScenePalette = ScenePalette.TWILIGHT,
)

enum class ScenePalette {
    TWILIGHT,
    RAIN,
    CORRIDOR,
    COASTLINE,
    INTERIOR,
}

data class StoryboardDraft(
    val mood: DreamMood,
    val emotionalTone: String,
    val symbols: List<String>,
    val beats: List<StoryboardBeat>,
)
