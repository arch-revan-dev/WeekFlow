package com.weekflow.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.weekflow.app.core.util.TaskAttachmentHelper
import com.weekflow.app.data.local.db.WeekFlowDatabase
import com.weekflow.app.data.local.db.entity.ActivityEntity
import com.weekflow.app.data.local.db.entity.EventEntity
import com.weekflow.app.data.local.db.entity.PresetEntity
import com.weekflow.app.data.local.db.entity.SlotEntity
import com.weekflow.app.data.local.db.entity.TaskEntity
import com.weekflow.app.data.local.db.entity.VacationEntity
import com.weekflow.app.data.serialization.JsonImportExportManager
import com.weekflow.app.domain.model.Activity
import com.weekflow.app.domain.model.ActivityDto
import com.weekflow.app.domain.model.CalendarEvent
import com.weekflow.app.domain.model.CleanSchedulePayload
import com.weekflow.app.domain.model.EventDto
import com.weekflow.app.domain.model.NotificationLogCategory
import com.weekflow.app.domain.model.SchedulePreset
import com.weekflow.app.domain.model.Slot
import com.weekflow.app.domain.model.SlotDto
import com.weekflow.app.domain.model.Task
import com.weekflow.app.domain.model.TaskDto
import com.weekflow.app.domain.model.Vacation
import com.weekflow.app.domain.repository.NotificationLogRepository
import com.weekflow.app.domain.repository.ScheduleRepository
import com.weekflow.app.domain.repository.UndoSnapshotInfo
import com.weekflow.app.widget.WeekFlowWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.UUID

@Serializable
private data class PersistedUndoSnapshot(
    val presetId: String,
    val actionLabel: String,
    val timestampMillis: Long,
    val payload: CleanSchedulePayload
)

class ScheduleRepositoryImpl(
    private val database: WeekFlowDatabase,
    private val context: Context? = null,
    private val notificationLogRepository: NotificationLogRepository? = null
) : ScheduleRepository {

    private suspend fun logUserChange(title: String, body: String) {
        notificationLogRepository?.logEvent(
            category = NotificationLogCategory.USER_CHANGE,
            title = title,
            body = body,
            markAsRead = true
        )
    }

    private val presetDao = database.presetDao()
    private val activityDao = database.activityDao()
    private val slotDao = database.slotDao()
    private val eventDao = database.eventDao()
    private val taskDao = database.taskDao()
    private val vacationDao = database.vacationDao()

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var inMemorySnapshot: PersistedUndoSnapshot? = null
    private val _lastUndoSnapshot = MutableStateFlow<UndoSnapshotInfo?>(null)
    override val lastUndoSnapshot: Flow<UndoSnapshotInfo?> = _lastUndoSnapshot.asStateFlow()

    private val undoFile: File?
        get() = context?.filesDir?.let { File(it, "weekflow_undo_snapshot.json") }

    init {
        ioScope.launch {
            loadPersistedUndoSnapshotIfRecent()
        }
    }

    private fun loadPersistedUndoSnapshotIfRecent() {
        try {
            val file = undoFile ?: return
            if (!file.exists()) return
            val raw = file.readText()
            val decoded = JsonImportExportManager.json.decodeFromString<PersistedUndoSnapshot>(raw)
            // Keep persisted undo available for 24 hours across app restarts
            if (System.currentTimeMillis() - decoded.timestampMillis <= 24 * 60 * 60 * 1000L) {
                inMemorySnapshot = decoded
                _lastUndoSnapshot.value = UndoSnapshotInfo(
                    presetId = decoded.presetId,
                    actionLabel = decoded.actionLabel,
                    timestampMillis = decoded.timestampMillis
                )
            } else {
                runCatching { file.delete() }
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun saveUndoSnapshot(presetId: String, actionLabel: String) {
        val targetPreset = presetId.ifBlank { SchedulePreset.DEFAULT_ID }
        val currentPayload = exportCleanSchedule(targetPreset)
        if (currentPayload.activities.isEmpty() &&
            currentPayload.slots.isEmpty() &&
            currentPayload.events.isEmpty() &&
            currentPayload.tasks.isEmpty()
        ) {
            return
        }
        val snapshot = PersistedUndoSnapshot(
            presetId = targetPreset,
            actionLabel = actionLabel,
            timestampMillis = System.currentTimeMillis(),
            payload = currentPayload
        )
        inMemorySnapshot = snapshot
        _lastUndoSnapshot.value = UndoSnapshotInfo(
            presetId = targetPreset,
            actionLabel = actionLabel,
            timestampMillis = snapshot.timestampMillis
        )
        withContext(Dispatchers.IO) {
            try {
                undoFile?.writeText(JsonImportExportManager.json.encodeToString(snapshot))
            } catch (_: Exception) {
            }
        }
    }

    override suspend fun dismissUndoSnapshot() {
        inMemorySnapshot = null
        _lastUndoSnapshot.value = null
        withContext(Dispatchers.IO) {
            try {
                undoFile?.delete()
            } catch (_: Exception) {
            }
            cleanupOrphanedAttachmentsInternal()
        }
    }

    private suspend fun cleanupOrphanedAttachmentsInternal() {
        val ctx = context ?: return
        runCatching {
            val dbPaths = taskDao.getAllList()
                .flatMap { it.toDomain().attachments }
                .map { it.localPath }
            val undoPaths = inMemorySnapshot?.payload?.tasks
                ?.flatMap { it.attachments }
                ?.map { it.localPath }
                .orEmpty()
            TaskAttachmentHelper.cleanupOrphanedAttachments(ctx, (dbPaths + undoPaths).toSet())
        }
    }

    override suspend fun restoreLastUndoSnapshot(): Boolean {
        val snapshot = inMemorySnapshot ?: return false
        val targetPreset = snapshot.presetId.ifBlank { SchedulePreset.DEFAULT_ID }
        val payload = snapshot.payload

        database.withTransaction {
            slotDao.deleteByPresetId(targetPreset)
            activityDao.deleteByPresetId(targetPreset)
            eventDao.deleteByPresetId(targetPreset)
            taskDao.deleteByPresetId(targetPreset)

            val actEntities = payload.activities.map { act ->
                ActivityEntity(
                    id = act.id,
                    name = act.name,
                    shortName = act.shortName,
                    category = act.category.name,
                    colorHex = act.colorHex,
                    defaultLocation = act.defaultLocation,
                    defaultInstructor = act.defaultInstructor,
                    defaultType = act.defaultType,
                    presetId = targetPreset
                )
            }
            activityDao.upsertAll(actEntities)

            val slotEntities = payload.slots.map { slot ->
                SlotEntity.fromDomain(
                    Slot(
                        id = slot.id,
                        activityTypeId = slot.activityTypeId,
                        dayOfWeek = slot.dayOfWeek,
                        weekCycle = slot.weekCycle,
                        startTime = slot.startTime,
                        endTime = slot.endTime,
                        customLocation = slot.customLocation,
                        customInstructor = slot.customInstructor,
                        customType = slot.customType,
                        customNote = slot.customNote,
                        periodOrder = slot.periodOrder,
                        presetId = targetPreset,
                        sessionItems = slot.sessionItems,
                        gradesByDate = resolveSlotGrades(slot)
                    )
                )
            }
            slotDao.upsertAll(slotEntities)

            val eventEntities = payload.events.map { evt ->
                eventDtoToEntity(evt, resolvedId = evt.id, targetPreset = targetPreset)
            }
            eventDao.upsertAll(eventEntities)

            val taskEntities = payload.tasks.map { task ->
                TaskEntity.fromDomain(
                    Task(
                        id = task.id,
                        title = task.title,
                        dueDateIso = task.dueDateIso,
                        linkedSlotId = task.linkedSlotId,
                        linkedActivityId = task.linkedActivityId,
                        isCompleted = task.isCompleted,
                        note = task.note,
                        priority = task.priority,
                        subtasks = task.subtasks,
                        presetId = targetPreset,
                        attachments = task.attachments
                    )
                )
            }
            taskDao.upsertAll(taskEntities)
        }

        logUserChange("Действие отменено", snapshot.actionLabel)
        dismissUndoSnapshot()
        notifyWidget()
        return true
    }

    private fun notifyWidget() {
        context?.let { ctx ->
            WeekFlowWidgetUpdater.requestUpdateAll(ctx)
        }
    }

    override fun getAllPresets(): Flow<List<SchedulePreset>> {
        return presetDao.getAll().map { list ->
            val domainList = list.map { it.toDomain() }
            if (domainList.none { it.id == SchedulePreset.DEFAULT_ID }) {
                listOf(SchedulePreset.DEFAULT_PRESET) + domainList
            } else {
                domainList
            }
        }
    }

    override suspend fun getPresetById(id: String): SchedulePreset? {
        return presetDao.getById(id)?.toDomain()
            ?: if (id == SchedulePreset.DEFAULT_ID) SchedulePreset.DEFAULT_PRESET else null
    }

    override suspend fun upsertPreset(preset: SchedulePreset) {
        val existed = presetDao.getById(preset.id) != null
        presetDao.upsert(PresetEntity.fromDomain(preset))
        logUserChange(
            if (existed) "Пресет обновлён" else "Создан пресет",
            "${preset.iconEmoji} ${preset.name}"
        )
        notifyWidget()
    }

    override suspend fun deletePreset(id: String) {
        if (id == SchedulePreset.DEFAULT_ID) return
        val existing = presetDao.getById(id)
        database.withTransaction {
            taskDao.deleteByPresetId(id)
            eventDao.deleteByPresetId(id)
            slotDao.deleteByPresetId(id)
            activityDao.deleteByPresetId(id)
            presetDao.deleteById(id)
        }
        if (existing != null) {
            logUserChange("Удалён пресет", "${existing.iconEmoji} ${existing.name}")
        }
        ioScope.launch { cleanupOrphanedAttachmentsInternal() }
        notifyWidget()
    }

    override suspend fun duplicatePreset(sourcePresetId: String, newPreset: SchedulePreset) {
        database.withTransaction {
            presetDao.upsert(PresetEntity.fromDomain(newPreset))

            val sourceActivities = activityDao.getByPresetList(sourcePresetId)
            val sourceSlots = slotDao.getByPresetList(sourcePresetId)

            val activityIdMap = mutableMapOf<String, String>()
            val clonedActivities = sourceActivities.map { act ->
                val newActId = UUID.randomUUID().toString()
                activityIdMap[act.id] = newActId
                act.copy(
                    id = newActId,
                    presetId = newPreset.id
                )
            }
            activityDao.upsertAll(clonedActivities)

            val clonedSlots = sourceSlots.mapNotNull { slot ->
                val mappedActId = activityIdMap[slot.activityTypeId] ?: return@mapNotNull null
                slot.copy(
                    id = UUID.randomUUID().toString(),
                    activityTypeId = mappedActId,
                    presetId = newPreset.id
                )
            }
            slotDao.upsertAll(clonedSlots)
        }
        notifyWidget()
    }

    override fun getAllActivities(): Flow<List<Activity>> {
        return activityDao.getAll().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getActivityById(id: String): Activity? {
        return activityDao.getById(id)?.toDomain()
    }

    override suspend fun upsertActivity(activity: Activity) {
        val existed = activityDao.getById(activity.id) != null
        activityDao.upsert(ActivityEntity.fromDomain(activity))
        logUserChange(
            if (existed) "Предмет изменён" else "Добавлен предмет",
            activity.name
        )
        notifyWidget()
    }

    override suspend fun deleteActivity(id: String) {
        val existing = activityDao.getById(id)
        if (existing != null) {
            saveUndoSnapshot(existing.presetId, "Удалён предмет «${existing.name.take(24)}»")
            logUserChange("Удалён предмет", existing.name)
        }
        activityDao.deleteById(id)
        notifyWidget()
    }

    override fun getAllSlots(): Flow<List<Slot>> {
        return slotDao.getAll().map { list -> list.map { it.toDomain() } }
    }

    override fun getSlotsByDay(dayOfWeek: Int): Flow<List<Slot>> {
        return slotDao.getByDay(dayOfWeek).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getSlotById(id: String): Slot? {
        return slotDao.getById(id)?.toDomain()
    }

    override suspend fun upsertSlot(slot: Slot) {
        val existed = slotDao.getById(slot.id) != null
        val actName = activityDao.getById(slot.activityTypeId)?.name ?: "Занятие"
        slotDao.upsert(SlotEntity.fromDomain(slot))
        logUserChange(
            if (existed) "Занятие изменено" else "Добавлено занятие",
            "$actName (${slot.startTime}–${slot.endTime})"
        )
        notifyWidget()
    }

    override suspend fun deleteSlot(id: String) {
        val existing = slotDao.getById(id)
        if (existing != null) {
            saveUndoSnapshot(existing.presetId, "Удалено занятие (${existing.startTime}–${existing.endTime})")
            val actName = activityDao.getById(existing.activityTypeId)?.name ?: "Занятие"
            logUserChange("Удалено занятие", "$actName (${existing.startTime}–${existing.endTime})")
        }
        slotDao.deleteById(id)
        notifyWidget()
    }

    override fun getAllEvents(): Flow<List<CalendarEvent>> {
        return eventDao.getAll().map { list -> list.map { it.toDomain() } }
    }

    override fun getEventsByDate(dateIso: String): Flow<List<CalendarEvent>> {
        return eventDao.getByDate(dateIso).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getEventById(id: String): CalendarEvent? {
        return eventDao.getById(id)?.toDomain()
    }

    override suspend fun upsertEvent(event: CalendarEvent) {
        val existed = eventDao.getById(event.id) != null
        eventDao.upsert(EventEntity.fromDomain(event))
        val timeRange = if (event.isAllDay) "Весь день" else listOfNotNull(event.startTime, event.endTime).joinToString("–")
        logUserChange(
            if (existed) "Событие изменено" else "Добавлено событие",
            "${event.title} • ${event.dateIso}${if (timeRange.isNotBlank()) " ($timeRange)" else ""}"
        )
        notifyWidget()
    }

    override suspend fun deleteEvent(id: String) {
        val existing = eventDao.getById(id)
        if (existing != null) {
            saveUndoSnapshot(existing.presetId, "Удалено событие «${existing.title.take(24)}»")
            logUserChange("Удалено событие", "${existing.title} • ${existing.dateIso}")
        }
        eventDao.deleteById(id)
        notifyWidget()
    }

    override fun getAllTasks(): Flow<List<Task>> {
        return taskDao.getAll().map { list -> list.map { it.toDomain() } }
    }

    override fun getTasksByDueDate(dateIso: String): Flow<List<Task>> {
        return taskDao.getByDueDate(dateIso).map { list -> list.map { it.toDomain() } }
    }

    override fun getTasksByActivity(activityId: String): Flow<List<Task>> {
        return taskDao.getByActivity(activityId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getTaskById(id: String): Task? {
        return taskDao.getById(id)?.toDomain()
    }

    override suspend fun upsertTask(task: Task) {
        val existing = taskDao.getById(task.id)
        taskDao.upsert(TaskEntity.fromDomain(task))
        val detail = buildString {
            append(task.title)
            if (!task.dueDateIso.isNullOrBlank()) {
                append(" • ")
                append(task.dueDateIso)
            }
        }
        val title = when {
            existing == null -> "Добавлена задача"
            existing.dueDateIso != task.dueDateIso -> "Перенесена задача"
            else -> "Изменена задача"
        }
        logUserChange(title, detail)
        notifyWidget()
    }

    override suspend fun toggleTaskCompleted(id: String, isCompleted: Boolean) {
        val existing = taskDao.getById(id)
        taskDao.updateCompleted(id, isCompleted)
        if (existing != null) {
            logUserChange(
                if (isCompleted) "Задача выполнена" else "Задача возвращена в работу",
                existing.title
            )
        }
        notifyWidget()
    }

    override suspend fun deleteTask(id: String) {
        val existing = taskDao.getById(id)
        if (existing != null) {
            saveUndoSnapshot(existing.presetId, "Удалена задача «${existing.title.take(24)}»")
            logUserChange("Удалена задача", existing.title)
        }
        taskDao.deleteById(id)
        notifyWidget()
    }

    override suspend fun deleteCompletedTasks(presetId: String?) {
        val targetPreset = presetId?.takeIf { it.isNotBlank() } ?: SchedulePreset.DEFAULT_ID
        saveUndoSnapshot(targetPreset, "Очищены выполненные задачи")
        val deleted = if (presetId.isNullOrBlank()) {
            taskDao.deleteCompleted()
        } else {
            taskDao.deleteCompletedByPreset(presetId)
        }
        if (deleted > 0) {
            logUserChange("Очищены выполненные задачи", "Удалено задач: $deleted")
        }
        notifyWidget()
    }

    override fun getAllVacations(): Flow<List<Vacation>> {
        return vacationDao.getAll().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun upsertVacation(vacation: Vacation) {
        vacationDao.upsert(VacationEntity.fromDomain(vacation))
        notifyWidget()
    }

    override suspend fun deleteVacation(id: String) {
        vacationDao.deleteById(id)
        notifyWidget()
    }

    private fun scopeId(rawId: String, presetId: String): String {
        val targetPreset = presetId.ifBlank { SchedulePreset.DEFAULT_ID }
        if (targetPreset == SchedulePreset.DEFAULT_ID) return rawId
        val prefix = "${targetPreset}_"
        return if (rawId.startsWith(prefix)) rawId else "$prefix$rawId"
    }

    private fun eventDtoToEntity(
        evt: EventDto,
        resolvedId: String,
        targetPreset: String
    ): EventEntity = EventEntity.fromDomain(
        CalendarEvent(
            id = resolvedId,
            title = evt.title,
            dateIso = evt.dateIso,
            startTime = evt.startTime,
            endTime = evt.endTime,
            isAllDay = evt.isAllDay,
            colorHex = evt.colorHex,
            location = evt.location,
            description = evt.description,
            category = evt.category,
            presetId = targetPreset,
            repeatType = evt.repeatType,
            repeatDays = evt.repeatDays,
            repeatEndDateIso = evt.repeatEndDateIso
        )
    )

    private fun resolveSlotGrades(slot: SlotDto): Map<String, String> {
        val cleaned = slot.gradesByDate.entries
            .mapNotNull { (k, v) ->
                val dateKey = k.trim()
                val gradeVal = v.trim()
                if (dateKey.isNotEmpty() && gradeVal.isNotEmpty()) dateKey to gradeVal else null
            }
            .toMap()
        if (cleaned.isNotEmpty()) return cleaned
        val legacyGrade = slot.grade?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyMap()
        val dayOffset = (slot.dayOfWeek.coerceIn(1, 7) - 1).toLong()
        val targetDate = LocalDate.now()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusDays(dayOffset)
            .toString()
        return mapOf(targetDate to legacyGrade)
    }

    override suspend fun replaceAllSchedule(payload: CleanSchedulePayload, presetId: String) {
        val targetPreset = presetId.ifBlank { SchedulePreset.DEFAULT_ID }
        saveUndoSnapshot(targetPreset, "Замена расписания")
        database.withTransaction {
            // Очищаем данные только выбранного пресета
            slotDao.deleteByPresetId(targetPreset)
            activityDao.deleteByPresetId(targetPreset)
            if (payload.events.isNotEmpty()) {
                eventDao.deleteByPresetId(targetPreset)
            }
            if (payload.tasks.isNotEmpty()) {
                taskDao.deleteByPresetId(targetPreset)
            }

            // Вставляем новые сущности с привязкой к пресету
            val actEntities = payload.activities.map { act ->
                ActivityEntity(
                    id = scopeId(act.id, targetPreset),
                    name = act.name,
                    shortName = act.shortName,
                    category = act.category.name,
                    colorHex = act.colorHex,
                    defaultLocation = act.defaultLocation,
                    defaultInstructor = act.defaultInstructor,
                    defaultType = act.defaultType,
                    presetId = targetPreset
                )
            }
            activityDao.upsertAll(actEntities)

            val slotEntities = payload.slots.map { slot ->
                SlotEntity.fromDomain(
                    Slot(
                        id = scopeId(slot.id, targetPreset),
                        activityTypeId = scopeId(slot.activityTypeId, targetPreset),
                        dayOfWeek = slot.dayOfWeek,
                        weekCycle = slot.weekCycle,
                        startTime = slot.startTime,
                        endTime = slot.endTime,
                        customLocation = slot.customLocation,
                        customInstructor = slot.customInstructor,
                        customType = slot.customType,
                        customNote = slot.customNote,
                        periodOrder = slot.periodOrder,
                        presetId = targetPreset,
                        sessionItems = slot.sessionItems,
                        gradesByDate = resolveSlotGrades(slot)
                    )
                )
            }
            slotDao.upsertAll(slotEntities)

            val eventEntities = payload.events.map { evt ->
                eventDtoToEntity(evt, resolvedId = scopeId(evt.id, targetPreset), targetPreset = targetPreset)
            }
            eventDao.upsertAll(eventEntities)

            val taskEntities = payload.tasks.map { task ->
                TaskEntity.fromDomain(
                    Task(
                        id = scopeId(task.id, targetPreset),
                        title = task.title,
                        dueDateIso = task.dueDateIso,
                        linkedSlotId = task.linkedSlotId?.let { scopeId(it, targetPreset) },
                        linkedActivityId = task.linkedActivityId?.let { scopeId(it, targetPreset) },
                        isCompleted = task.isCompleted,
                        note = task.note,
                        priority = task.priority,
                        subtasks = task.subtasks,
                        presetId = targetPreset,
                        attachments = task.attachments
                    )
                )
            }
            taskDao.upsertAll(taskEntities)
        }
        notifyWidget()
    }

    override suspend fun mergeSchedule(payload: CleanSchedulePayload, presetId: String) {
        val targetPreset = presetId.ifBlank { SchedulePreset.DEFAULT_ID }
        database.withTransaction {
            val actEntities = payload.activities.map { act ->
                ActivityEntity(
                    id = scopeId(act.id, targetPreset),
                    name = act.name,
                    shortName = act.shortName,
                    category = act.category.name,
                    colorHex = act.colorHex,
                    defaultLocation = act.defaultLocation,
                    defaultInstructor = act.defaultInstructor,
                    defaultType = act.defaultType,
                    presetId = targetPreset
                )
            }
            activityDao.upsertAll(actEntities)

            val slotEntities = payload.slots.map { slot ->
                SlotEntity.fromDomain(
                    Slot(
                        id = scopeId(slot.id, targetPreset),
                        activityTypeId = scopeId(slot.activityTypeId, targetPreset),
                        dayOfWeek = slot.dayOfWeek,
                        weekCycle = slot.weekCycle,
                        startTime = slot.startTime,
                        endTime = slot.endTime,
                        customLocation = slot.customLocation,
                        customInstructor = slot.customInstructor,
                        customType = slot.customType,
                        customNote = slot.customNote,
                        periodOrder = slot.periodOrder,
                        presetId = targetPreset,
                        sessionItems = slot.sessionItems,
                        gradesByDate = resolveSlotGrades(slot)
                    )
                )
            }
            slotDao.upsertAll(slotEntities)

            val eventEntities = payload.events.map { evt ->
                eventDtoToEntity(evt, resolvedId = scopeId(evt.id, targetPreset), targetPreset = targetPreset)
            }
            eventDao.upsertAll(eventEntities)

            val taskEntities = payload.tasks.map { task ->
                TaskEntity.fromDomain(
                    Task(
                        id = scopeId(task.id, targetPreset),
                        title = task.title,
                        dueDateIso = task.dueDateIso,
                        linkedSlotId = task.linkedSlotId?.let { scopeId(it, targetPreset) },
                        linkedActivityId = task.linkedActivityId?.let { scopeId(it, targetPreset) },
                        isCompleted = task.isCompleted,
                        note = task.note,
                        priority = task.priority,
                        subtasks = task.subtasks,
                        presetId = targetPreset,
                        attachments = task.attachments
                    )
                )
            }
            taskDao.upsertAll(taskEntities)
        }
        notifyWidget()
    }

    override suspend fun exportCleanSchedule(presetId: String): CleanSchedulePayload {
        val targetPreset = presetId.ifBlank { SchedulePreset.DEFAULT_ID }
        val activities = activityDao.getByPresetList(targetPreset)
            .map { it.toDomain() }
            .map { domain ->
                ActivityDto(
                    id = domain.id,
                    name = domain.name,
                    shortName = domain.shortName,
                    category = domain.category,
                    colorHex = domain.colorHex,
                    defaultLocation = domain.defaultLocation,
                    defaultInstructor = domain.defaultInstructor,
                    defaultType = domain.defaultType
                )
            }

        val slots = slotDao.getByPresetList(targetPreset)
            .map { it.toDomain() }
            .map { domain ->
                SlotDto(
                    id = domain.id,
                    activityTypeId = domain.activityTypeId,
                    dayOfWeek = domain.dayOfWeek,
                    weekCycle = domain.weekCycle,
                    startTime = domain.startTime,
                    endTime = domain.endTime,
                    customLocation = domain.customLocation,
                    customInstructor = domain.customInstructor,
                    customType = domain.customType,
                    customNote = domain.customNote,
                    periodOrder = domain.periodOrder,
                    sessionItems = domain.sessionItems,
                    gradesByDate = domain.gradesByDate,
                    grade = null
                )
            }

        val events = eventDao.getByPresetList(targetPreset)
            .map { it.toDomain() }
            .map { domain ->
                EventDto(
                    id = domain.id,
                    title = domain.title,
                    dateIso = domain.dateIso,
                    startTime = domain.startTime,
                    endTime = domain.endTime,
                    isAllDay = domain.isAllDay,
                    colorHex = domain.colorHex,
                    location = domain.location,
                    description = domain.description,
                    category = domain.category,
                    repeatType = domain.repeatType,
                    repeatDays = domain.repeatDays,
                    repeatEndDateIso = domain.repeatEndDateIso
                )
            }

        val tasks = taskDao.getByPresetList(targetPreset)
            .map { it.toDomain() }
            .map { domain ->
                TaskDto(
                    id = domain.id,
                    title = domain.title,
                    dueDateIso = domain.dueDateIso,
                    linkedSlotId = domain.linkedSlotId,
                    linkedActivityId = domain.linkedActivityId,
                    isCompleted = domain.isCompleted,
                    note = domain.note,
                    priority = domain.priority,
                    subtasks = domain.subtasks,
                    attachments = domain.attachments
                )
            }

        return CleanSchedulePayload(
            activities = activities,
            slots = slots,
            events = events,
            tasks = tasks
        )
    }
}
