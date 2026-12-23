package com.example.data.db

import kotlinx.coroutines.flow.Flow

interface CustomScheduleDao {
    fun observeAll(): Flow<List<CustomScheduleItem>>

    suspend fun getAllOnce(): List<CustomScheduleItem>

    suspend fun upsert(item: CustomScheduleItem): Long

    suspend fun upsertAll(items: List<CustomScheduleItem>)

    suspend fun updateCompletion(id: Long, completed: Boolean)

    suspend fun deleteById(id: Long)

    suspend fun deleteAll()

    suspend fun replaceAll(items: List<CustomScheduleItem>) {
        deleteAll()
        if (items.isNotEmpty()) {
            upsertAll(items)
        }
    }
}
