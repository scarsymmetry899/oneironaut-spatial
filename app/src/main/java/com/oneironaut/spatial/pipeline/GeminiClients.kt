package com.oneironaut.spatial.pipeline

import com.oneironaut.spatial.data.Dream
import com.oneironaut.spatial.data.MiniJson
import com.oneironaut.spatial.data.StoryboardBeat
import com.oneironaut.spatial.data.StoryboardDraft
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GeminiStoryboardClient(
    private val apiKey: String,
    private val fallback: StoryboardClient = DemoStoryboardClient(),
) : StoryboardClient {
    override suspend fun storyboard(dream: Dream): StoryboardDraft {
        if (apiKey.isBlank()) return fallback.storyboard(dream)
        return runCatching {
            val prompt =
                """
                Turn this dream journal entry into JSON only, with keys:
                mood (Wonder|Lucid|Surreal|Nostalgia|Mystery),
                emotionalTone (short phrase),
                symbols (array of 3-6 short tags),
                beats (array of 3-5 objects with title, caption, prompt).
                Keep imagery grounded and cinematic: weather, architecture, natural light.
                Dream title: ${dream.title}
                Dream: ${dream.transcript}
                """.trimIndent()
            val body = GeminiHttp.generateText(apiKey, "gemini-2.0-flash", prompt)
            StoryboardParser.parse(body)
        }.getOrElse { fallback.storyboard(dream) }
    }
}

class GeminiImageClient(
    private val apiKey: String,
    private val fallback: KeyframeClient,
) : KeyframeClient {
    override suspend fun renderBeat(dream: Dream, beat: StoryboardBeat, outputPath: String): String {
        if (apiKey.isBlank()) return fallback.renderBeat(dream, beat, outputPath)
        return runCatching {
            val prompt =
                "Cinematic photographic still, natural light, grounded atmosphere, no neon, no text. ${beat.prompt}"
            val bytes = GeminiHttp.generateImage(apiKey, prompt)
            if (bytes == null || bytes.isEmpty()) {
                fallback.renderBeat(dream, beat, outputPath)
            } else {
                File(outputPath).parentFile?.mkdirs()
                File(outputPath).writeBytes(bytes)
                outputPath
            }
        }.getOrElse { fallback.renderBeat(dream, beat, outputPath) }
    }
}

class VeoVideoClient(
    private val apiKey: String,
    private val fallback: VideoClient = LocalMotionVideoClient(),
) : VideoClient {
    override suspend fun renderVideo(dream: Dream, outputPath: String): String? {
        if (apiKey.isBlank()) return fallback.renderVideo(dream, outputPath)
        return runCatching {
            val prompt =
                "Slow cinematic camera move through a grounded dream: ${dream.title}. ${dream.transcript.take(280)}"
            GeminiHttp.generateVideo(apiKey, prompt, outputPath)
                ?: fallback.renderVideo(dream, outputPath)
        }.getOrElse { fallback.renderVideo(dream, outputPath) }
    }
}

internal object GeminiHttp {
    suspend fun generateText(apiKey: String, model: String, prompt: String): String =
        withContext(Dispatchers.IO) {
            val payload =
                """{"contents":[{"parts":[{"text":${jsonString(prompt)}}]}],"generationConfig":{"responseMimeType":"application/json"}}"""
            val response = postJson(modelUrl(model, apiKey), payload)
            extractText(response)
        }

    suspend fun generateImage(apiKey: String, prompt: String): ByteArray? =
        withContext(Dispatchers.IO) {
            val models = listOf(
                "gemini-2.0-flash-preview-image-generation",
                "gemini-2.0-flash-exp-image-generation",
            )
            for (model in models) {
                val payload =
                    """{"contents":[{"parts":[{"text":${jsonString(prompt)}}]}],"generationConfig":{"responseModalities":["TEXT","IMAGE"]}}"""
                val response = runCatching { postJson(modelUrl(model, apiKey), payload) }.getOrNull() ?: continue
                val bytes = extractInlineImage(response)
                if (bytes != null) return@withContext bytes
            }
            null
        }

    suspend fun generateVideo(apiKey: String, prompt: String, outputPath: String): String? =
        withContext(Dispatchers.IO) {
            val payload = """{"instances":[{"prompt":${jsonString(prompt)}}]}"""
            val start =
                runCatching {
                    postJson(
                        "https://generativelanguage.googleapis.com/v1beta/models/veo-2.0-generate-001:predictLongRunning?key=$apiKey",
                        payload,
                    )
                }.getOrNull() ?: return@withContext null
            val operation = (MiniJson.parse(start) as? MiniJson.Obj)?.string("name") ?: return@withContext null
            repeat(8) {
                Thread.sleep(1500)
                val poll =
                    runCatching {
                        get("https://generativelanguage.googleapis.com/v1beta/$operation?key=$apiKey")
                    }.getOrNull() ?: return@repeat
                val uri = extractVideoUri(poll) ?: return@repeat
                val bytes = download(uri) ?: return@repeat
                File(outputPath).parentFile?.mkdirs()
                File(outputPath).writeBytes(bytes)
                return@withContext outputPath
            }
            null
        }

    private fun modelUrl(model: String, apiKey: String) =
        "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"

    private fun postJson(url: String, payload: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        connection.outputStream.use { it.write(payload.toByteArray()) }
        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.readText().orEmpty()
        connection.disconnect()
        if (connection.responseCode !in 200..299) error("Gemini HTTP ${connection.responseCode}")
        return body
    }

    private fun get(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        val body = connection.inputStream.bufferedReader().readText()
        connection.disconnect()
        return body
    }

    private fun download(url: String): ByteArray? =
        runCatching {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 45_000
            }
            connection.inputStream.use { it.readBytes() }.also { connection.disconnect() }
        }.getOrNull()

    private fun extractText(response: String): String {
        val root = MiniJson.parse(response) as? MiniJson.Obj ?: return response
        val candidates = root.values["candidates"] as? MiniJson.Arr ?: return response
        val first = candidates.items.firstOrNull() as? MiniJson.Obj ?: return response
        val content = first.values["content"] as? MiniJson.Obj ?: return response
        val parts = content.values["parts"] as? MiniJson.Arr ?: return response
        return parts.items.mapNotNull { (it as? MiniJson.Obj)?.string("text") }.joinToString("\n")
    }

    private fun extractInlineImage(response: String): ByteArray? {
        val root = MiniJson.parse(response) as? MiniJson.Obj ?: return null
        val candidates = root.values["candidates"] as? MiniJson.Arr ?: return null
        val first = candidates.items.firstOrNull() as? MiniJson.Obj ?: return null
        val content = first.values["content"] as? MiniJson.Obj ?: return null
        val parts = (content.values["parts"] as? MiniJson.Arr)?.items.orEmpty()
        for (part in parts) {
            val obj = part as? MiniJson.Obj ?: continue
            val inline = (obj.values["inlineData"] ?: obj.values["inline_data"]) as? MiniJson.Obj ?: continue
            val data = inline.string("data") ?: continue
            return runCatching { Base64.getDecoder().decode(data) }.getOrNull()
        }
        return null
    }

    private fun extractVideoUri(response: String): String? {
        val match = Regex("\"uri\"\\s*:\\s*\"(https:[^\"]+)\"").find(response)
        return match?.groupValues?.get(1)?.replace("\\u0026", "&")
    }

    private fun jsonString(value: String): String =
        buildString {
            append('"')
            value.forEach { ch ->
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    else -> append(ch)
                }
            }
            append('"')
        }
}
