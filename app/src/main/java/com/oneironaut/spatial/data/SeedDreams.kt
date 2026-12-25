package com.oneironaut.spatial.data

object SeedDreams {
    fun catalog(nowEpochMs: Long = 1_735_689_600_000L): List<Dream> =
        listOf(
            dream(
                id = "seed-twilight-orchard",
                title = "Last Light Over the Orchard",
                transcript = "I walked the orchard after rain. The trees were dark, but the sky held a thin band of amber. Wet leaves shone like coins. I knew I was dreaming because the path kept returning to the same wooden gate.",
                loggedAtEpochMs = nowEpochMs - 86_400_000L * 1,
                mood = DreamMood.WONDER,
                emotionalTone = "Quiet awe after rain",
                symbols = listOf("wet leaves", "wooden gate", "amber horizon", "orchard path"),
                palette = ScenePalette.TWILIGHT,
                beats = listOf(
                    beat(0, "Wet path", "A gravel path shining after rain.", "cinematic dusk orchard path, wet gravel, amber horizon, natural light"),
                    beat(1, "Wooden gate", "The same gate appears at every turn.", "weathered wooden orchard gate at twilight, realistic, film still"),
                    beat(2, "Coin leaves", "Leaves catch the last light.", "close wet leaves reflecting dusk sky, photographic, shallow depth"),
                    beat(3, "Returning light", "The sky cools while the path stays warm.", "wide twilight orchard, natural color, grounded cinema"),
                ),
            ),
            dream(
                id = "seed-rain-corridor",
                title = "Rain on the Glass Corridor",
                transcript = "A long glass corridor ran beside a courtyard. Rain stitched the panes. Inside, the floor was dry stone. I counted doorways and lost the number somewhere past the third lamp.",
                loggedAtEpochMs = nowEpochMs - 86_400_000L * 2,
                mood = DreamMood.MYSTERY,
                emotionalTone = "Hushed attention",
                symbols = listOf("rain glass", "stone floor", "courtyard", "doorways"),
                palette = ScenePalette.RAIN,
                beats = listOf(
                    beat(0, "First pane", "Rain draws slow lines on glass.", "rain on a glass corridor, courtyard beyond, overcast daylight, photographic"),
                    beat(1, "Dry stone", "The interior stays dry and quiet.", "stone floor interior corridor, rain outside glass, natural materials"),
                    beat(2, "Third lamp", "A warm lamp interrupts the gray.", "practical wall lamp in a rainy corridor, realistic cinema lighting"),
                    beat(3, "Uncounted doors", "Doorways recede into weather.", "long glass hallway vanishing into rain, grounded, no neon"),
                ),
            ),
            dream(
                id = "seed-hotel-hall",
                title = "The Long Hotel Hallway",
                transcript = "I was lucid in a hotel I have never booked. The carpet was faded burgundy. Room numbers climbed, then skipped. At the end a window showed a courtyard of wet leaves. I raised my hand and the hallway lengthened.",
                loggedAtEpochMs = nowEpochMs - 86_400_000L * 3,
                mood = DreamMood.LUCID,
                emotionalTone = "Calm control",
                symbols = listOf("burgundy carpet", "room numbers", "courtyard window", "lengthening hall"),
                palette = ScenePalette.CORRIDOR,
                beats = listOf(
                    beat(0, "Faded carpet", "Burgundy carpet under warm sconces.", "hotel corridor with faded burgundy carpet, practical sconces, film still"),
                    beat(1, "Skipped numbers", "A door plate reads a number that should not exist.", "close hotel door and brass numbers, realistic wear"),
                    beat(2, "Courtyard window", "Wet leaves beyond the end window.", "end of corridor window onto rainy courtyard, natural light"),
                    beat(3, "Lengthening hall", "The hallway grows as I notice it.", "elongated hotel hallway, grounded perspective, cinematic"),
                ),
            ),
            dream(
                id = "seed-blue-coast",
                title = "Blue Hour on the Empty Coast",
                transcript = "The tide had gone out farther than it should. I walked the hard sand while the sky turned from pewter to ink. A single fishing boat sat above the waterline, dry and waiting. I remembered a kitchen radio from childhood and then the sound of the sea returned.",
                loggedAtEpochMs = nowEpochMs - 86_400_000L * 5,
                mood = DreamMood.NOSTALGIA,
                emotionalTone = "Soft homesickness",
                symbols = listOf("low tide", "fishing boat", "pewter sky", "kitchen radio"),
                palette = ScenePalette.COASTLINE,
                beats = listOf(
                    beat(0, "Hard sand", "Low tide leaves a wide dark beach.", "blue hour empty coastline, wet sand, natural dusk, photographic"),
                    beat(1, "Waiting boat", "A small boat rests above the waterline.", "beached fishing boat at blue hour, realistic, quiet"),
                    beat(2, "Pewter sky", "Clouds hold the last gray light.", "coastal sky at blue hour, grounded color, cinema"),
                    beat(3, "Returning sea", "The tide sound comes back with memory.", "wide coastline dusk, distant waterline, atmospheric but natural"),
                ),
            ),
        )

    private fun dream(
        id: String,
        title: String,
        transcript: String,
        loggedAtEpochMs: Long,
        mood: DreamMood,
        emotionalTone: String,
        symbols: List<String>,
        palette: ScenePalette,
        beats: List<StoryboardBeat>,
    ) = Dream(
        id = id,
        title = title,
        transcript = transcript,
        loggedAtEpochMs = loggedAtEpochMs,
        mood = mood,
        emotionalTone = emotionalTone,
        symbols = symbols,
        beats = beats,
        stage = PipelineStage.READY,
        seeded = true,
        palette = palette,
    )

    private fun beat(index: Int, title: String, caption: String, prompt: String) =
        StoryboardBeat(index, title, caption, prompt)
}
