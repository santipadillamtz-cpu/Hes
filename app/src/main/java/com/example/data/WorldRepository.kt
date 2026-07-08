package com.example.data

import kotlinx.coroutines.flow.Flow

class WorldRepository(private val worldDao: WorldDao) {
    val allWorlds: Flow<List<WorldEntity>> = worldDao.getAllWorlds()

    suspend fun insertWorld(world: WorldEntity): Long {
        return worldDao.insertWorld(world)
    }

    suspend fun deleteWorldById(id: Int): Int {
        return worldDao.deleteWorldById(id)
    }

    suspend fun deleteWorld(world: WorldEntity): Int {
        return worldDao.deleteWorld(world)
    }
}
