package com.weekflow.app.data.repository

import com.weekflow.app.data.local.db.dao.NotificationLogDao
import com.weekflow.app.data.local.db.entity.NotificationLogEntity
import com.weekflow.app.domain.model.NotificationLogCategory
import com.weekflow.app.domain.model.NotificationLogEntry
import com.weekflow.app.domain.repository.NotificationLogRepository
import com.weekflow.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class NotificationLogRepositoryImpl(
    private val dao: NotificationLogDao,
    private val preferencesRepository: PreferencesRepository
) : NotificationLogRepository {

    override fun getAllLogs(): Flow<List<NotificationLogEntry>> =
        dao.getAll().map { list -> list.map { it.toDomain() } }

    override fun getUnreadCount(): Flow<Int> = dao.getUnreadCount()

    override suspend fun logEvent(
        category: NotificationLogCategory,
        title: String,
        body: String,
        actionPayload: String?,
        markAsRead: Boolean
    ) {
        try {
            val prefs = preferencesRepository.userPreferences.first()
            if (!prefs.notificationLogEnabled) return

            val categoryAllowed = when (category) {
                NotificationLogCategory.USER_CHANGE -> prefs.logUserChanges
                NotificationLogCategory.UPDATE -> prefs.logUpdateNotifications
                NotificationLogCategory.LESSON,
                NotificationLogCategory.EVENT,
                NotificationLogCategory.TASK,
                NotificationLogCategory.REGULAR,
                NotificationLogCategory.SUMMARY -> prefs.logSystemNotifications
            }
            if (!categoryAllowed) return

            val entry = NotificationLogEntry(
                id = UUID.randomUUID().toString(),
                category = category,
                title = title.trim(),
                body = body.trim(),
                timestampMillis = System.currentTimeMillis(),
                isRead = markAsRead,
                actionPayload = actionPayload
            )
            dao.insert(NotificationLogEntity.fromDomain(entry))

            if (prefs.notificationLogRetentionDays > 0) {
                val cutoff = System.currentTimeMillis() - prefs.notificationLogRetentionDays * 24L * 60L * 60L * 1000L
                dao.deleteOlderThan(cutoff)
            }
        } catch (_: Exception) {
            // Logging must never crash primary app flows
        }
    }

    override suspend fun markRead(id: String) {
        try {
            dao.markRead(id)
        } catch (_: Exception) {}
    }

    override suspend fun markAllRead() {
        try {
            dao.markAllRead()
        } catch (_: Exception) {}
    }

    override suspend fun deleteById(id: String) {
        try {
            dao.deleteById(id)
        } catch (_: Exception) {}
    }

    override suspend fun deleteByCategories(categories: List<NotificationLogCategory>) {
        if (categories.isEmpty()) return
        try {
            dao.deleteByCategories(categories.map { it.name })
        } catch (_: Exception) {}
    }

    override suspend fun pruneExpired() {
        try {
            val prefs = preferencesRepository.userPreferences.first()
            if (prefs.notificationLogRetentionDays > 0) {
                val cutoff = System.currentTimeMillis() - prefs.notificationLogRetentionDays * 24L * 60L * 60L * 1000L
                dao.deleteOlderThan(cutoff)
            }
        } catch (_: Exception) {}
    }

    override suspend fun clearAll() {
        try {
            dao.clearAll()
        } catch (_: Exception) {}
    }
}
