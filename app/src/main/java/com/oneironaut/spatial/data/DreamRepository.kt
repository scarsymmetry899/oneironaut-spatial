package com.oneironaut.spatial.data

import java.io.File

interface DreamRepository {
    fun load(): List<Dream>
    fun save(dreams: List<Dream>)
    fun upsert(dream: Dream): List<Dream>
    fun find(id: String): Dream?
}

class InMemoryDreamRepository(
    initial: List<Dream> = emptyList(),
) : DreamRepository {
    private var dreams: List<Dream> = initial

    override fun load(): List<Dream> = dreams

    override fun save(dreams: List<Dream>) {
        this.dreams = dreams
    }

    override fun upsert(dream: Dream): List<Dream> {
        val next = dreams.filterNot { it.id == dream.id } + dream
        dreams = next.sortedByDescending { it.loggedAtEpochMs }
        return dreams
    }

    override fun find(id: String): Dream? = dreams.firstOrNull { it.id == id }
}

class JsonDreamRepository(
    private val storeFile: File,
) : DreamRepository {
    override fun load(): List<Dream> {
        if (!storeFile.exists()) return emptyList()
        return runCatching { DreamJsonCodec.decodeAll(storeFile.readText()) }.getOrDefault(emptyList())
    }

    override fun save(dreams: List<Dream>) {
        storeFile.parentFile?.mkdirs()
        val tmp = File(storeFile.parentFile, "${storeFile.name}.tmp")
        tmp.writeText(DreamJsonCodec.encodeAll(dreams))
        if (storeFile.exists()) storeFile.delete()
        tmp.renameTo(storeFile)
    }

    override fun upsert(dream: Dream): List<Dream> {
        val next = (load().filterNot { it.id == dream.id } + dream)
            .sortedByDescending { it.loggedAtEpochMs }
        save(next)
        return next
    }

    override fun find(id: String): Dream? = load().firstOrNull { it.id == id }
}
