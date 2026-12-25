package com.oneironaut.spatial.pipeline

import com.oneironaut.spatial.data.DreamMood
import com.oneironaut.spatial.data.MiniJson
import com.oneironaut.spatial.data.StoryboardBeat
import com.oneironaut.spatial.data.StoryboardDraft

object StoryboardParser {
    fun parse(raw: String): StoryboardDraft {
        val json = extractJsonObject(raw)
        val root = MiniJson.parse(json) as? MiniJson.Obj
            ?: return fallbackFromPlainText(raw)
        val beatsJson = (root.values["beats"] as? MiniJson.Arr)?.items.orEmpty()
        val beats =
            beatsJson.mapIndexedNotNull { index, item ->
                val obj = item as? MiniJson.Obj ?: return@mapIndexedNotNull null
                StoryboardBeat(
                    index = obj.int("index") ?: index,
                    title = obj.string("title").orEmpty().ifBlank { "Beat ${index + 1}" },
                    caption = obj.string("caption").orEmpty(),
                    prompt = obj.string("prompt").orEmpty().ifBlank { obj.string("caption").orEmpty() },
                )
            }.ifEmpty { fallbackFromPlainText(raw).beats }
        val symbols =
            root.stringList("symbols").ifEmpty {
                root.string("symbols")
                    ?.split(',', ';')
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    .orEmpty()
            }
        return StoryboardDraft(
            mood = DreamMood.fromLabel(root.string("mood")),
            emotionalTone = root.string("emotionalTone")
                ?: root.string("tone")
                ?: "Quiet and cinematic",
            symbols = symbols.ifEmpty { listOf("threshold", "weather", "returning path") },
            beats = beats.take(5).ifEmpty { fallbackFromPlainText(raw).beats },
        )
    }

    fun fallbackFromPlainText(transcript: String): StoryboardDraft {
        val sentences =
            transcript.split('.', '!', '?')
                .map { it.trim() }
                .filter { it.length > 8 }
                .ifEmpty { listOf(transcript.ifBlank { "A quiet room after rain." }) }
        val beats =
            sentences.take(4).mapIndexed { index, sentence ->
                StoryboardBeat(
                    index = index,
                    title = sentence.split(' ').take(4).joinToString(" ").replaceFirstChar { it.uppercase() },
                    caption = sentence,
                    prompt = "grounded cinematic still, natural light, $sentence",
                )
            }.let { list ->
                if (list.size >= 3) list
                else list + List(3 - list.size) { offset ->
                    val index = list.size + offset
                    StoryboardBeat(
                        index = index,
                        title = "Afterimage ${index + 1}",
                        caption = "The dream settles into weather and architecture.",
                        prompt = "grounded cinematic still, dusk, rain, corridor or coast",
                    )
                }
            }
        val mood =
            when {
                transcript.contains("lucid", true) -> DreamMood.LUCID
                transcript.contains("child", true) || transcript.contains("remember", true) -> DreamMood.NOSTALGIA
                transcript.contains("lost", true) || transcript.contains("door", true) -> DreamMood.MYSTERY
                transcript.contains("sky", true) || transcript.contains("light", true) -> DreamMood.WONDER
                else -> DreamMood.SURREAL
            }
        return StoryboardDraft(
            mood = mood,
            emotionalTone = "Atmospheric and close to waking",
            symbols = beats.flatMap { it.title.lowercase().split(' ') }.distinct().take(5),
            beats = beats,
        )
    }

    internal fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val fenced = Regex("```(?:json)?\\s*([\\s\\S]*?)```").find(trimmed)?.groupValues?.get(1)?.trim()
        val source = fenced ?: trimmed
        val start = source.indexOf('{')
        val end = source.lastIndexOf('}')
        return if (start >= 0 && end > start) source.substring(start, end + 1) else source
    }
}
