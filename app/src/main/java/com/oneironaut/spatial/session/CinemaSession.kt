package com.oneironaut.spatial.session

import android.content.Context
import com.oneironaut.spatial.BuildConfig
import com.oneironaut.spatial.data.Dream
import com.oneironaut.spatial.data.DreamMood
import com.oneironaut.spatial.data.DreamRepository
import com.oneironaut.spatial.data.JsonDreamRepository
import com.oneironaut.spatial.data.PipelineStage
import com.oneironaut.spatial.data.ScenePalette
import com.oneironaut.spatial.data.SeedDreams
import com.oneironaut.spatial.pipeline.DemoStoryboardClient
import com.oneironaut.spatial.pipeline.DreamPipelineOrchestrator
import com.oneironaut.spatial.pipeline.GeminiImageClient
import com.oneironaut.spatial.pipeline.GeminiStoryboardClient
import com.oneironaut.spatial.pipeline.LocalKeyframeClient
import com.oneironaut.spatial.pipeline.LocalMotionVideoClient
import com.oneironaut.spatial.pipeline.VeoVideoClient
import com.oneironaut.spatial.render.AtmosphericScenePainter
import com.oneironaut.spatial.voice.AutoTitle
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class WallSort { RECENT, MOOD }

data class CinemaUiState(
    val dreams: List<Dream> = emptyList(),
    val moodFilter: DreamMood? = null,
    val sort: WallSort = WallSort.RECENT,
    val dimCinema: Boolean = false,
    val focusedId: String? = null,
    val logOpen: Boolean = false,
    val playing: Boolean = true,
    val playhead: Float = 0f,
    val selectedBeat: Int = 0,
)

class CinemaSession(
    private val repository: DreamRepository,
    private val orchestrator: DreamPipelineOrchestrator,
    private val mediaRoot: File,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(CinemaUiState())
    val state: StateFlow<CinemaUiState> = _state

    fun start() {
        scope.launch {
            seedIfNeeded()
            refresh()
            orchestrator.resumeUnfinished()
        }
    }

    fun visibleDreams(): List<Dream> {
        val current = _state.value
        val filtered =
            current.moodFilter?.let { mood -> current.dreams.filter { it.mood == mood } } ?: current.dreams
        return when (current.sort) {
            WallSort.RECENT -> filtered.sortedByDescending { it.loggedAtEpochMs }
            WallSort.MOOD -> filtered.sortedWith(compareBy<Dream> { it.mood.label }.thenByDescending { it.loggedAtEpochMs })
        }
    }

    fun setMoodFilter(mood: DreamMood?) {
        _state.value = _state.value.copy(moodFilter = mood)
    }

    fun toggleSort() {
        val next = if (_state.value.sort == WallSort.RECENT) WallSort.MOOD else WallSort.RECENT
        _state.value = _state.value.copy(sort = next)
    }

    fun setDimCinema(enabled: Boolean) {
        _state.value = _state.value.copy(dimCinema = enabled)
    }

    fun focus(id: String?) {
        _state.value = _state.value.copy(focusedId = id, selectedBeat = 0, playhead = 0f, playing = true)
    }

    fun setLogOpen(open: Boolean) {
        _state.value = _state.value.copy(logOpen = open)
    }

    fun setPlaying(playing: Boolean) {
        _state.value = _state.value.copy(playing = playing)
    }

    fun setPlayhead(value: Float) {
        val dream = focusedDream() ?: return
        val beats = dream.beats.size.coerceAtLeast(1)
        val clamped = value.coerceIn(0f, 1f)
        _state.value =
            _state.value.copy(
                playhead = clamped,
                selectedBeat = (clamped * (beats - 1).coerceAtLeast(0)).toInt().coerceIn(0, beats - 1),
            )
    }

    fun selectBeat(index: Int) {
        val dream = focusedDream() ?: return
        val beats = dream.beats.size.coerceAtLeast(1)
        val clamped = index.coerceIn(0, beats - 1)
        val playhead = if (beats == 1) 0f else clamped / (beats - 1).toFloat()
        _state.value = _state.value.copy(selectedBeat = clamped, playhead = playhead)
    }

    fun focusedDream(): Dream? = _state.value.dreams.firstOrNull { it.id == _state.value.focusedId }

    fun logDream(title: String, transcript: String) {
        val cleanTranscript = transcript.trim()
        if (cleanTranscript.isBlank()) return
        val cleanTitle = title.trim().ifBlank { AutoTitle.fromTranscript(cleanTranscript) }
        val dream =
            Dream(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                transcript = cleanTranscript,
                loggedAtEpochMs = System.currentTimeMillis(),
                mood = DreamMood.SURREAL,
                emotionalTone = "Still forming",
                symbols = emptyList(),
                beats = emptyList(),
                stage = PipelineStage.STORYBOARDING,
                palette = paletteFor(cleanTranscript),
            )
        repository.upsert(dream)
        refresh()
        _state.value = _state.value.copy(logOpen = false, focusedId = dream.id)
        orchestrator.enqueue(dream.id)
    }

    fun refresh() {
        _state.value = _state.value.copy(dreams = repository.load().sortedByDescending { it.loggedAtEpochMs })
    }

    private suspend fun seedIfNeeded() {
        if (repository.load().isNotEmpty()) {
            ensureSeedFrames()
            return
        }
        val seeded = SeedDreams.catalog()
        seeded.forEach { dream ->
            val frames =
                dream.beats.map { beat ->
                    val path = File(mediaRoot, "${dream.id}/frame_${beat.index}.png").absolutePath
                    withContext(Dispatchers.IO) {
                        AtmosphericScenePainter.writeBeatFrame(dream, beat, path)
                    }
                }
            repository.upsert(dream.copy(framePaths = frames, stage = PipelineStage.READY))
        }
    }

    private suspend fun ensureSeedFrames() {
        repository.load().filter { it.seeded && it.framePaths.isEmpty() }.forEach { dream ->
            val frames =
                dream.beats.map { beat ->
                    val path = File(mediaRoot, "${dream.id}/frame_${beat.index}.png").absolutePath
                    withContext(Dispatchers.IO) {
                        AtmosphericScenePainter.writeBeatFrame(dream, beat, path)
                    }
                }
            repository.upsert(dream.copy(framePaths = frames))
        }
    }

    private fun paletteFor(transcript: String): ScenePalette {
        val text = transcript.lowercase()
        return when {
            "rain" in text -> ScenePalette.RAIN
            "coast" in text || "sea" in text || "tide" in text -> ScenePalette.COASTLINE
            "hall" in text || "corridor" in text || "hotel" in text -> ScenePalette.CORRIDOR
            "kitchen" in text || "room" in text -> ScenePalette.INTERIOR
            else -> ScenePalette.TWILIGHT
        }
    }

    companion object {
        fun create(context: Context): CinemaSession {
            val files = context.filesDir
            val mediaRoot = File(files, "dreams")
            val repository = JsonDreamRepository(File(files, "dreams.json"))
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            lateinit var session: CinemaSession
            val localKeyframes =
                LocalKeyframeClient { dream, beat, path ->
                    withContext(Dispatchers.IO) {
                        AtmosphericScenePainter.writeBeatFrame(dream, beat, path)
                    }
                }
            val apiKey = BuildConfig.GEMINI_API_KEY
            val orchestrator =
                DreamPipelineOrchestrator(
                    repository = repository,
                    storyboardClient = GeminiStoryboardClient(apiKey, DemoStoryboardClient()),
                    keyframeClient = GeminiImageClient(apiKey, localKeyframes),
                    videoClient = VeoVideoClient(apiKey, LocalMotionVideoClient()),
                    mediaRoot = mediaRoot,
                    scope = scope,
                    stageDelayMs = if (apiKey.isBlank()) 900L else 250L,
                    onDreamUpdated = { session.refresh() },
                )
            session = CinemaSession(repository, orchestrator, mediaRoot, scope)
            return session
        }
    }
}
