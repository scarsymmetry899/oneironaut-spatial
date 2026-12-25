package com.oneironaut.spatial.pipeline

import com.oneironaut.spatial.data.Dream
import com.oneironaut.spatial.data.StoryboardBeat
import com.oneironaut.spatial.data.StoryboardDraft

fun interface StoryboardClient {
    suspend fun storyboard(dream: Dream): StoryboardDraft
}

fun interface KeyframeClient {
    suspend fun renderBeat(dream: Dream, beat: StoryboardBeat, outputPath: String): String
}

fun interface VideoClient {
    suspend fun renderVideo(dream: Dream, outputPath: String): String?
}

class DemoStoryboardClient : StoryboardClient {
    override suspend fun storyboard(dream: Dream): StoryboardDraft =
        StoryboardParser.fallbackFromPlainText(dream.transcript.ifBlank { dream.title })
}

class LocalKeyframeClient(
    private val painter: suspend (Dream, StoryboardBeat, String) -> String,
) : KeyframeClient {
    override suspend fun renderBeat(dream: Dream, beat: StoryboardBeat, outputPath: String): String =
        painter(dream, beat, outputPath)
}

class LocalMotionVideoClient : VideoClient {
    override suspend fun renderVideo(dream: Dream, outputPath: String): String? = null
}
