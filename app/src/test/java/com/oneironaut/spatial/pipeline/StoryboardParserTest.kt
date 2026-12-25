package com.oneironaut.spatial.pipeline

import com.oneironaut.spatial.data.DreamMood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryboardParserTest {
    @Test
    fun parsesStructuredGeminiJson() {
        val raw =
            """
            ```json
            {
              "mood": "Lucid",
              "emotionalTone": "Calm control",
              "symbols": ["hallway", "window"],
              "beats": [
                {"title": "Door", "caption": "A numbered door", "prompt": "hotel door"},
                {"title": "Hall", "caption": "The hall lengthens", "prompt": "long corridor"},
                {"title": "Window", "caption": "Rain on glass", "prompt": "rain window"}
              ]
            }
            ```
            """.trimIndent()
        val draft = StoryboardParser.parse(raw)
        assertEquals(DreamMood.LUCID, draft.mood)
        assertEquals("Calm control", draft.emotionalTone)
        assertEquals(listOf("hallway", "window"), draft.symbols)
        assertEquals(3, draft.beats.size)
        assertEquals("Door", draft.beats[0].title)
    }

    @Test
    fun fallsBackToPlainLanguageWhenJsonMissing() {
        val draft = StoryboardParser.parse("I walked a rainy corridor and remembered the kitchen radio.")
        assertTrue(draft.beats.size in 3..5)
        assertTrue(draft.emotionalTone.isNotBlank())
        assertTrue(draft.symbols.isNotEmpty())
    }
}
