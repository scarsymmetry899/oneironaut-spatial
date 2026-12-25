package com.oneironaut.spatial.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class AutoTitleTest {
    @Test
    fun buildsTitleFromSpokenDream() {
        assertEquals(
            "I Walked The Rainy Glass Corridor",
            AutoTitle.fromTranscript("i walked the rainy glass corridor until the lamps dimmed"),
        )
    }
}
