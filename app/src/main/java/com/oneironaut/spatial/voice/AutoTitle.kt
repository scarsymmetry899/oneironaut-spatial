package com.oneironaut.spatial.voice

object AutoTitle {
    fun fromTranscript(transcript: String, fallback: String = "Untitled dream"): String {
        val words =
            transcript
                .replace('\n', ' ')
                .split(' ')
                .map { it.trim().trim(',', '.', ';', ':', '"') }
                .filter { it.isNotBlank() }
        if (words.isEmpty()) return fallback
        return words.take(6).joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { it.uppercase() }
        }
    }
}
