package com.weekflow.app.data.serialization

import com.weekflow.app.domain.model.ActivityCategory
import com.weekflow.app.domain.model.ActivityDto
import com.weekflow.app.domain.model.CleanSchedulePayload
import com.weekflow.app.domain.model.EventDto
import com.weekflow.app.domain.model.EventRepeatType
import com.weekflow.app.domain.model.SlotDto
import com.weekflow.app.domain.model.TaskDto
import com.weekflow.app.domain.model.WeekCycle
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.UUID

sealed interface ValidationResult {
    data class Success(
        val payload: CleanSchedulePayload,
        val activitiesCount: Int,
        val slotsCount: Int,
        val eventsCount: Int,
        val tasksCount: Int,
        val warnings: List<String> = emptyList()
    ) : ValidationResult

    data class Error(val message: String) : ValidationResult
}

object JsonImportExportManager {

    val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        explicitNulls = true
        prettyPrint = true
        isLenient = true
        coerceInputValues = true
    }

    private const val MAX_IMPORT_CHARS = 2_000_000
    private val timeRegex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    private val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val hexColorRegex = Regex("^#[0-9A-Fa-f]{6}$")

    private fun parseValidIsoDate(raw: String?): String? {
        val clean = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (!dateRegex.matches(clean)) return null
        return runCatching { LocalDate.parse(clean).toString() }.getOrNull()
    }

    /**
     * Извлекает чистый JSON-объект из сырого ответа нейросети или текстового файла:
     * отсекает Markdown-блоки ```json, пояснения до первой { и после последней }.
     */
    fun extractJsonPayload(rawInput: String): String {
        var text = rawInput.trim()
        val firstBrace = text.indexOf('{')
        val lastBrace = text.lastIndexOf('}')
        if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
            text = text.substring(firstBrace, lastBrace + 1)
        } else {
            if (text.startsWith("```")) {
                text = text.substringAfter("\n")
            }
            if (text.endsWith("```")) {
                text = text.substringBeforeLast("```").trim()
            }
        }
        return text.trim()
    }

    /**
     * Валидирует и санитизирует JSON строку перед записью в базу.
     */
    fun validateAndSanitize(rawInput: String): ValidationResult {
        if (rawInput.length > MAX_IMPORT_CHARS) {
            return ValidationResult.Error("Файл или текст слишком большой для импорта (максимум 2 МБ)")
        }
        val extractedJson = extractJsonPayload(rawInput)
        if (extractedJson.isBlank()) {
            return ValidationResult.Error("Введенный текст пуст или не содержит корректного JSON")
        }

        val decoded: CleanSchedulePayload = try {
            json.decodeFromString<CleanSchedulePayload>(extractedJson)
        } catch (e: Exception) {
            return ValidationResult.Error("Ошибка синтаксиса JSON: ${e.localizedMessage ?: e.message}")
        }

        if (decoded.activities.isEmpty() && decoded.slots.isEmpty() && decoded.events.isEmpty() && decoded.tasks.isEmpty()) {
            return ValidationResult.Error("JSON не содержит занятий, предметов, событий или задач")
        }

        val warnings = mutableListOf<String>()

        // 1. Санитизация activities
        val validActivities = mutableListOf<ActivityDto>()
        val existingActIds = mutableSetOf<String>()

        for (act in decoded.activities) {
            val actId = if (act.id.isBlank() || !existingActIds.add(act.id)) {
                "act_" + UUID.randomUUID().toString().take(8)
            } else {
                act.id
            }
            val validColor = normalizeColorHex(act.colorHex, act.category)
            validActivities.add(
                act.copy(
                    id = actId,
                    name = act.name.trim().ifBlank { "Предмет" },
                    shortName = act.shortName.trim(),
                    colorHex = validColor
                )
            )
        }

        // 2. Санитизация slots
        val validSlots = mutableListOf<SlotDto>()
        val existingSlotIds = mutableSetOf<String>()
        val createdFallbackActivities = mutableListOf<ActivityDto>()

        for (slot in decoded.slots) {
            // Валидация дня недели
            if (slot.dayOfWeek !in 1..7) {
                warnings.add("Слот '${slot.id}' пропущен: неверный день недели (${slot.dayOfWeek}, ожидается 1..7)")
                continue
            }

            // Валидация времени
            val normStartTime = normalizeTime(slot.startTime, fallback = "09:00")
            val normEndTime = normalizeTime(slot.endTime, fallback = "10:30")

            // Проверка существования предмета
            var targetActId = slot.activityTypeId.trim()
            if (targetActId.isBlank() || !existingActIds.contains(targetActId)) {
                val fallbackAct = ActivityDto(
                    id = "act_fallback_" + UUID.randomUUID().toString().take(6),
                    name = "Предмет без названия",
                    category = ActivityCategory.STUDY,
                    colorHex = ActivityCategory.STUDY.defaultColorHex
                )
                createdFallbackActivities.add(fallbackAct)
                existingActIds.add(fallbackAct.id)
                targetActId = fallbackAct.id
                warnings.add("Для слота '${slot.id}' создан предмет по умолчанию, так как указанный activityTypeId не найден")
            }

            val slotId = if (slot.id.isBlank() || !existingSlotIds.add(slot.id)) {
                ("slot_" + UUID.randomUUID().toString().take(8)).also { existingSlotIds.add(it) }
            } else {
                slot.id
            }
            val sanitizedGradesByDate = slot.gradesByDate.entries
                .mapNotNull { (k, v) ->
                    val cleanDate = parseValidIsoDate(k)
                    val cleanGrade = v.trim()
                    if (cleanDate != null && cleanGrade.isNotEmpty()) {
                        cleanDate to cleanGrade
                    } else {
                        null
                    }
                }
                .toMap()
                .ifEmpty {
                    val legacyGrade = slot.grade?.trim()?.takeIf { it.isNotEmpty() }
                    if (legacyGrade != null) {
                        val targetDate = LocalDate.now()
                            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                            .plusDays((slot.dayOfWeek - 1).toLong())
                            .toString()
                        mapOf(targetDate to legacyGrade)
                    } else {
                        emptyMap()
                    }
                }

            validSlots.add(
                slot.copy(
                    id = slotId,
                    activityTypeId = targetActId,
                    startTime = normStartTime,
                    endTime = normEndTime,
                    periodOrder = slot.periodOrder.coerceAtLeast(0),
                    gradesByDate = sanitizedGradesByDate,
                    grade = null
                )
            )
        }
        validActivities.addAll(createdFallbackActivities)

        // 3. Санитизация events
        val validEvents = mutableListOf<EventDto>()
        val existingEventIds = mutableSetOf<String>()
        for (evt in decoded.events) {
            val cleanDate = parseValidIsoDate(evt.dateIso)
            if (cleanDate == null) {
                warnings.add("Событие '${evt.title}' пропущено: неверный формат даты (${evt.dateIso})")
                continue
            }

            val cleanStart = evt.startTime?.let { normalizeTime(it, fallback = "10:00") }
            val cleanEnd = evt.endTime?.let { normalizeTime(it, fallback = "11:00") }
            val cleanRepeatDays = if (evt.repeatType == EventRepeatType.WEEKLY) {
                evt.repeatDays.filter { it in 1..7 }.distinct().sorted()
            } else {
                emptyList()
            }
            val cleanRepeatEndDate = if (evt.repeatType == EventRepeatType.NONE) {
                null
            } else {
                evt.repeatEndDateIso?.trim()?.takeIf { it.isNotEmpty() }?.let { rawEnd ->
                    val parsedEndStr = parseValidIsoDate(rawEnd)
                    val parsedEnd = parsedEndStr?.let { LocalDate.parse(it) }
                    val parsedStart = LocalDate.parse(cleanDate)
                    when {
                        parsedEnd == null -> {
                            warnings.add("Для события '${evt.title}' игнорирована некорректная дата окончания повтора ($rawEnd)")
                            null
                        }
                        parsedEnd.isBefore(parsedStart) -> {
                            warnings.add("Для события '${evt.title}' дата окончания повтора ($rawEnd) раньше начала ($cleanDate) и была сброшена")
                            null
                        }
                        else -> parsedEndStr
                    }
                }
            }

            val eventId = if (evt.id.isBlank() || !existingEventIds.add(evt.id)) {
                ("evt_" + UUID.randomUUID().toString().take(8)).also { existingEventIds.add(it) }
            } else {
                evt.id
            }

            validEvents.add(
                evt.copy(
                    id = eventId,
                    title = evt.title.trim().ifBlank { "Событие" },
                    dateIso = cleanDate,
                    startTime = cleanStart,
                    endTime = cleanEnd,
                    colorHex = normalizeColorHex(evt.colorHex, evt.category),
                    repeatDays = cleanRepeatDays,
                    repeatEndDateIso = cleanRepeatEndDate
                )
            )
        }

        // 4. Санитизация tasks
        val validTasks = mutableListOf<TaskDto>()
        val existingTaskIds = mutableSetOf<String>()
        var strippedAttachmentsCount = 0
        for (task in decoded.tasks) {
            val cleanDueDate = parseValidIsoDate(task.dueDateIso)
            if (!task.dueDateIso.isNullOrBlank() && cleanDueDate == null) {
                warnings.add("У задачи '${task.title}' сброшена некорректная дата (${task.dueDateIso})")
            }
            if (task.attachments.isNotEmpty()) {
                strippedAttachmentsCount += task.attachments.size
            }
            val taskId = if (task.id.isBlank() || !existingTaskIds.add(task.id)) {
                ("task_" + UUID.randomUUID().toString().take(8)).also { existingTaskIds.add(it) }
            } else {
                task.id
            }
            validTasks.add(
                task.copy(
                    id = taskId,
                    title = task.title.trim().ifBlank { "Задача" },
                    dueDateIso = cleanDueDate,
                    linkedActivityId = task.linkedActivityId?.takeIf { existingActIds.contains(it) },
                    linkedSlotId = task.linkedSlotId?.takeIf { existingSlotIds.contains(it) },
                    attachments = emptyList()
                )
            )
        }
        if (strippedAttachmentsCount > 0) {
            warnings.add("Локальные вложения ($strippedAttachmentsCount) не импортируются из JSON по соображениям безопасности")
        }

        val sanitizedPayload = CleanSchedulePayload(
            activities = validActivities,
            slots = validSlots,
            events = validEvents,
            tasks = validTasks
        )

        return ValidationResult.Success(
            payload = sanitizedPayload,
            activitiesCount = validActivities.size,
            slotsCount = validSlots.size,
            eventsCount = validEvents.size,
            tasksCount = validTasks.size,
            warnings = warnings
        )
    }

    fun exportToJson(payload: CleanSchedulePayload): String {
        return json.encodeToString(payload)
    }

    private fun normalizeTime(raw: String, fallback: String): String {
        val trimmed = raw.trim()
        val parts = trimmed.split(":")
        if (parts.size != 2) return fallback
        val h = parts[0].toIntOrNull() ?: return fallback
        val m = parts[1].toIntOrNull() ?: return fallback
        val clampedH = h.coerceIn(0, 23)
        val clampedM = m.coerceIn(0, 59)
        return String.format(Locale.US, "%02d:%02d", clampedH, clampedM)
    }

    private fun normalizeColorHex(raw: String?, category: ActivityCategory): String {
        if (raw.isNullOrBlank()) return category.defaultColorHex
        var clean = raw.trim()
        if (!clean.startsWith("#")) {
            clean = "#$clean"
        }
        return if (hexColorRegex.matches(clean)) {
            clean
        } else {
            category.defaultColorHex
        }
    }
}
