package com.oneironaut.spatial.data

/**
 * Compact JSON codec for local dream persistence. Kept dependency-free so unit tests
 * can round-trip records on the JVM without Android's org.json stubs.
 */
object DreamJsonCodec {
    fun encodeAll(dreams: List<Dream>): String =
        buildString {
            append("{\"dreams\":[")
            dreams.forEachIndexed { index, dream ->
                if (index > 0) append(',')
                append(encodeDream(dream))
            }
            append("]}")
        }

    fun decodeAll(raw: String): List<Dream> {
        val root = MiniJson.parse(raw)
        val array = (root as? MiniJson.Obj)?.values?.get("dreams") as? MiniJson.Arr ?: return emptyList()
        return array.items.mapNotNull { item ->
            (item as? MiniJson.Obj)?.let { decodeDream(it) }
        }
    }

    fun encodeDream(dream: Dream): String =
        buildString {
            append('{')
            field("id", dream.id); append(',')
            field("title", dream.title); append(',')
            field("transcript", dream.transcript); append(',')
            append("\"loggedAtEpochMs\":").append(dream.loggedAtEpochMs).append(',')
            field("mood", dream.mood.name); append(',')
            field("emotionalTone", dream.emotionalTone); append(',')
            append("\"symbols\":").append(stringArray(dream.symbols)).append(',')
            append("\"beats\":[")
            dream.beats.forEachIndexed { index, beat ->
                if (index > 0) append(',')
                append('{')
                append("\"index\":").append(beat.index).append(',')
                field("title", beat.title); append(',')
                field("caption", beat.caption); append(',')
                field("prompt", beat.prompt)
                append('}')
            }
            append("],")
            field("stage", dream.stage.name); append(',')
            append("\"framePaths\":").append(stringArray(dream.framePaths)).append(',')
            if (dream.videoPath == null) {
                append("\"videoPath\":null,")
            } else {
                field("videoPath", dream.videoPath); append(',')
            }
            append("\"seeded\":").append(dream.seeded).append(',')
            field("palette", dream.palette.name)
            append('}')
        }

    private fun decodeDream(obj: MiniJson.Obj): Dream? {
        val id = obj.string("id") ?: return null
        val beats =
            (obj.values["beats"] as? MiniJson.Arr)?.items.orEmpty().mapIndexedNotNull { index, item ->
                val beat = item as? MiniJson.Obj ?: return@mapIndexedNotNull null
                StoryboardBeat(
                    index = beat.int("index") ?: index,
                    title = beat.string("title").orEmpty(),
                    caption = beat.string("caption").orEmpty(),
                    prompt = beat.string("prompt").orEmpty(),
                )
            }
        return Dream(
            id = id,
            title = obj.string("title").orEmpty(),
            transcript = obj.string("transcript").orEmpty(),
            loggedAtEpochMs = obj.long("loggedAtEpochMs") ?: 0L,
            mood = DreamMood.fromLabel(obj.string("mood")),
            emotionalTone = obj.string("emotionalTone").orEmpty(),
            symbols = obj.stringList("symbols"),
            beats = beats,
            stage = PipelineStage.fromName(obj.string("stage")),
            framePaths = obj.stringList("framePaths"),
            videoPath = obj.string("videoPath"),
            seeded = obj.bool("seeded") ?: false,
            palette = runCatching { ScenePalette.valueOf(obj.string("palette").orEmpty()) }
                .getOrDefault(ScenePalette.TWILIGHT),
        )
    }

    private fun StringBuilder.field(key: String, value: String) {
        append('"').append(key).append("\":\"").append(escape(value)).append('"')
    }

    private fun stringArray(values: List<String>): String =
        values.joinToString(prefix = "[", postfix = "]") { "\"${escape(it)}\"" }

    private fun escape(value: String): String =
        buildString(value.length) {
            value.forEach { ch ->
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
}

internal sealed class MiniJson {
    data class Obj(val values: Map<String, MiniJson>) : MiniJson() {
        fun string(key: String): String? = (values[key] as? Str)?.value
        fun int(key: String): Int? = (values[key] as? Num)?.value?.toInt()
        fun long(key: String): Long? = (values[key] as? Num)?.value?.toLong()
        fun bool(key: String): Boolean? = (values[key] as? Bool)?.value
        fun stringList(key: String): List<String> =
            (values[key] as? Arr)?.items.orEmpty().mapNotNull { (it as? Str)?.value }
    }

    data class Arr(val items: List<MiniJson>) : MiniJson()
    data class Str(val value: String) : MiniJson()
    data class Num(val value: Double) : MiniJson()
    data class Bool(val value: Boolean) : MiniJson()
    data object Null : MiniJson()

    companion object {
        fun parse(raw: String): MiniJson = Parser(raw).parseValue()
    }

    private class Parser(private val source: String) {
        private var index = 0

        fun parseValue(): MiniJson {
            skipWs()
            if (index >= source.length) return Null
            return when (source[index]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> Str(parseString())
                't' -> {
                    index += 4
                    Bool(true)
                }
                'f' -> {
                    index += 5
                    Bool(false)
                }
                'n' -> {
                    index += 4
                    Null
                }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Obj {
            index++
            val values = linkedMapOf<String, MiniJson>()
            skipWs()
            if (peek('}')) {
                index++
                return Obj(values)
            }
            while (index < source.length) {
                skipWs()
                val key = parseString()
                skipWs()
                if (peek(':')) index++
                values[key] = parseValue()
                skipWs()
                when {
                    peek(',') -> index++
                    peek('}') -> {
                        index++
                        break
                    }
                    else -> break
                }
            }
            return Obj(values)
        }

        private fun parseArray(): Arr {
            index++
            val items = mutableListOf<MiniJson>()
            skipWs()
            if (peek(']')) {
                index++
                return Arr(items)
            }
            while (index < source.length) {
                items += parseValue()
                skipWs()
                when {
                    peek(',') -> index++
                    peek(']') -> {
                        index++
                        break
                    }
                    else -> break
                }
            }
            return Arr(items)
        }

        private fun parseString(): String {
            if (!peek('"')) return ""
            index++
            val out = StringBuilder()
            while (index < source.length) {
                val ch = source[index++]
                when (ch) {
                    '"' -> return out.toString()
                    '\\' -> {
                        if (index >= source.length) break
                        when (val esc = source[index++]) {
                            '"', '\\', '/' -> out.append(esc)
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                val hex = source.substring(index, (index + 4).coerceAtMost(source.length))
                                index += hex.length
                                out.append(hex.toIntOrNull(16)?.toChar() ?: '?')
                            }
                            else -> out.append(esc)
                        }
                    }
                    else -> out.append(ch)
                }
            }
            return out.toString()
        }

        private fun parseNumber(): Num {
            val start = index
            if (peek('-')) index++
            while (index < source.length && (source[index].isDigit() || source[index] == '.' || source[index] == 'e' || source[index] == 'E' || source[index] == '+' || source[index] == '-')) {
                index++
            }
            val token = source.substring(start, index)
            return Num(token.toDoubleOrNull() ?: 0.0)
        }

        private fun skipWs() {
            while (index < source.length && source[index].isWhitespace()) index++
        }

        private fun peek(ch: Char): Boolean = index < source.length && source[index] == ch
    }
}
