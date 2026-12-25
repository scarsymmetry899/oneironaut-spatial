package com.oneironaut.spatial.pipeline

import com.oneironaut.spatial.data.Dream
import com.oneironaut.spatial.data.DreamRepository
import com.oneironaut.spatial.data.PipelineStage
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DreamPipelineOrchestrator(
    private val repository: DreamRepository,
    private val storyboardClient: StoryboardClient,
    private val keyframeClient: KeyframeClient,
    private val videoClient: VideoClient,
    private val mediaRoot: File,
    private val scope: CoroutineScope,
    private val stageDelayMs: Long = 0L,
    private val onDreamUpdated: (Dream) -> Unit = {},
) {
    private val mutex = Mutex()
    private val jobs = mutableMapOf<String, Job>()
    private val _activeStages = MutableStateFlow<Map<String, PipelineStage>>(emptyMap())
    val activeStages: StateFlow<Map<String, PipelineStage>> = _activeStages

    fun enqueue(dreamId: String) {
        if (jobs[dreamId]?.isActive == true) return
        jobs[dreamId] = scope.launch { runPipeline(dreamId) }
    }

    fun resumeUnfinished() {
        repository.load()
            .filter { it.stage.isProcessing || it.stage == PipelineStage.FAILED }
            .forEach { enqueue(it.id) }
    }

    suspend fun runPipeline(dreamId: String) {
        val start = repository.find(dreamId) ?: return
        try {
            var current = update(start.copy(stage = PipelineStage.STORYBOARDING))
            pause()
            val draft = storyboardClient.storyboard(current)
            current =
                update(
                    current.copy(
                        mood = draft.mood,
                        emotionalTone = draft.emotionalTone,
                        symbols = draft.symbols,
                        beats = draft.beats,
                        stage = PipelineStage.GENERATING_FRAMES,
                    ),
                )
            pause()
            val frames = mutableListOf<String>()
            current.beats.forEach { beat ->
                val path = File(mediaRoot, "${current.id}/frame_${beat.index}.png").absolutePath
                frames += keyframeClient.renderBeat(current, beat, path)
            }
            current =
                update(
                    current.copy(
                        framePaths = frames,
                        stage = PipelineStage.RENDERING_VIDEO,
                    ),
                )
            pause()
            val videoPath = File(mediaRoot, "${current.id}/dream.mp4").absolutePath
            val rendered = videoClient.renderVideo(current, videoPath)
            update(
                current.copy(
                    videoPath = rendered,
                    stage = PipelineStage.READY,
                ),
            )
        } catch (error: Exception) {
            val failed = repository.find(dreamId) ?: return
            update(failed.copy(stage = PipelineStage.FAILED))
        } finally {
            mutex.withLock {
                _activeStages.value = _activeStages.value - dreamId
            }
        }
    }

    private suspend fun update(dream: Dream): Dream {
        mutex.withLock {
            repository.upsert(dream)
            _activeStages.value = _activeStages.value + (dream.id to dream.stage)
        }
        onDreamUpdated(dream)
        return dream
    }

    private suspend fun pause() {
        if (stageDelayMs > 0) delay(stageDelayMs)
    }
}
