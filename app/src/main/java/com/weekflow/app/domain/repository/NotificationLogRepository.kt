package com.weekflow.app.domain.repository

import com.weekflow.app.domain.model.NotificationLogCategory
import com.weekflow.app.domain.model.NotificationLogEntry
import kotlinx.coroutines.flow.Flow

interface NotificationLogRepository {
    fun getAllLogs(): Flow<List<NotificationLogEntry>>
    fun getUnreadCount(): Flow<Int>

    suspend fun logEvent(
        category: NotificationLogCategory,
        title: String,
        body: String,
        actionPayload: String? = null,
        markAsRead: Boolean = false
    )

    suspend fun markRead(id: String)
    suspend fun markAllRead()
    suspend fun deleteById(id: String)
    suspend fun deleteByCategories(categories: List<NotificationLogCategory>)
    suspend fun pruneExpired()
    suspend fun clearAll()
}
