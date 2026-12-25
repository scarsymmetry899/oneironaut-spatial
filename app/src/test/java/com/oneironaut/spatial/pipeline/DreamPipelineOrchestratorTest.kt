package com.oneironaut.spatial.pipeline

import com.oneironaut.spatial.data.Dream
import com.oneironaut.spatial.data.DreamMood
import com.oneironaut.spatial.data.InMemoryDreamRepository
import com.oneironaut.spatial.data.PipelineStage
import com.oneironaut.spatial.data.StoryboardBeat
import com.oneironaut.spatial.data.StoryboardDraft
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamPipelineOrchestratorTest {
    @Test
    fun advancesThroughStoryboardFramesVideoAndReady() =
        runTest {
            val dream =
                Dream(
                    id = "d1",
                    title = "Rain hall",
                    transcript = "A rainy corridor at dusk.",
                    loggedAtEpochMs = 10L,
                    mood = DreamMood.MYSTERY,
                    emotionalTone = "",
                    symbols = emptyList(),
                    beats = emptyList(),
                    stage = PipelineStage.STORYBOARDING,
                )
            val repo = InMemoryDreamRepository(listOf(dream))
            val seen = mutableListOf<PipelineStage>()
            val orchestrator =
                DreamPipelineOrchestrator(
                    repository = repo,
                    storyboardClient = {
                        StoryboardDraft(
                            mood = DreamMood.MYSTERY,
                            emotionalTone = "Hushed",
                            symbols = listOf("rain"),
                            beats =
                                listOf(
                                    StoryboardBeat(0, "Pane", "Rain", "rain glass"),
                                    StoryboardBeat(1, "Lamp", "Warm lamp", "lamp"),
                                    StoryboardBeat(2, "Door", "Doorway", "door"),
                                ),
                        )
                    },
                    keyframeClient = { _, _, path -> path },
                    videoClient = { _, _ -> null },
                    mediaRoot = File("build/test-media"),
                    scope = this,
                    onDreamUpdated = { seen += it.stage },
                )

            orchestrator.runPipeline("d1")

            assertEquals(
                listOf(
                    PipelineStage.STORYBOARDING,
                    PipelineStage.GENERATING_FRAMES,
                    PipelineStage.RENDERING_VIDEO,
                    PipelineStage.READY,
                ),
                seen,
            )
            val stored = repo.find("d1")!!
            assertEquals(PipelineStage.READY, stored.stage)
            assertEquals(3, stored.framePaths.size)
            assertTrue(stored.beats.isNotEmpty())
        }

    @Test
    fun nextStageWalksTheDocumentedOrder() {
        assertEquals(PipelineStage.GENERATING_FRAMES, PipelineStage.STORYBOARDING.next())
        assertEquals(PipelineStage.RENDERING_VIDEO, PipelineStage.GENERATING_FRAMES.next())
        assertEquals(PipelineStage.READY, PipelineStage.RENDERING_VIDEO.next())
    }
}
