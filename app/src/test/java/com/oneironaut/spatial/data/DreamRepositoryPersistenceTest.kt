package com.oneironaut.spatial.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DreamRepositoryPersistenceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun jsonRepositorySurvivesReload() {
        val file = File(folder.root, "dreams.json")
        val repo = JsonDreamRepository(file)
        val dream =
            SeedDreams.catalog().first().copy(
                framePaths = listOf("/tmp/frame_0.png"),
                stage = PipelineStage.READY,
            )
        repo.upsert(dream)

        val reloaded = JsonDreamRepository(file).load()
        assertEquals(1, reloaded.size)
        assertEquals(dream.id, reloaded.first().id)
        assertEquals(dream.title, reloaded.first().title)
        assertEquals(dream.beats.size, reloaded.first().beats.size)
        assertEquals(listOf("/tmp/frame_0.png"), reloaded.first().framePaths)
        assertEquals(PipelineStage.READY, reloaded.first().stage)
    }

    @Test
    fun upsertReplacesExistingDream() {
        val repo = InMemoryDreamRepository()
        val original = SeedDreams.catalog().first()
        repo.upsert(original)
        repo.upsert(original.copy(title = "Revised title", stage = PipelineStage.RENDERING_VIDEO))
        val loaded = repo.load()
        assertEquals(1, loaded.size)
        assertEquals("Revised title", loaded.first().title)
        assertEquals(PipelineStage.RENDERING_VIDEO, loaded.first().stage)
        assertTrue(repo.find(original.id) != null)
    }
}
