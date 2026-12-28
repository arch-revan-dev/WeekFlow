package com.weekflow.app.data

import com.weekflow.app.data.serialization.DemoScheduleProvider
import com.weekflow.app.data.serialization.JsonImportExportManager
import com.weekflow.app.data.serialization.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonImportExportManagerTest {

    @Test
    fun `extractJsonPayload correctly extracts json from markdown codeblocks and surrounding text`() {
        val markdownInput = """
            Конечно, вот ваше расписание в формате JSON:
            ```json
            {
               "activities": [],
               "slots": [],
               "events": [],
               "tasks": []
            }
            ```
            Надеюсь, это поможет!
        """.trimIndent()

        val extracted = JsonImportExportManager.extractJsonPayload(markdownInput)
        assertTrue(extracted.startsWith("{"))
        assertTrue(extracted.endsWith("}"))
    }

    @Test
    fun `validateAndSanitize succeeds on DemoScheduleProvider payload`() {
        val demoPayload = DemoScheduleProvider.getDemoPayload()
        val jsonString = JsonImportExportManager.exportToJson(demoPayload)

        val result = JsonImportExportManager.validateAndSanitize(jsonString)
        assertTrue("Expected ValidationResult.Success", result is ValidationResult.Success)

        val success = result as ValidationResult.Success
        assertEquals(demoPayload.activities.size, success.activitiesCount)
        assertEquals(demoPayload.slots.size, success.slotsCount)
        assertEquals(demoPayload.events.size, success.eventsCount)
        assertEquals(demoPayload.tasks.size, success.tasksCount)
    }

    @Test
    fun `validateAndSanitize returns error on invalid json syntax`() {
        val invalidJson = "{ this is not a json }"
        val result = JsonImportExportManager.validateAndSanitize(invalidJson)
        assertTrue(result is ValidationResult.Error)
    }

    @Test
    fun `validateAndSanitize creates fallback activity if slot references unknown activity`() {
        val rawJson = """
            {
              "activities": [],
              "slots": [
                {
                  "id": "slot_1",
                  "activityTypeId": "unknown_act",
                  "dayOfWeek": 1,
                  "startTime": "09:00",
                  "endTime": "10:35"
                }
              ],
              "events": [],
              "tasks": []
            }
        """.trimIndent()

        val result = JsonImportExportManager.validateAndSanitize(rawJson)
        assertTrue(result is ValidationResult.Success)

        val success = result as ValidationResult.Success
        assertEquals(1, success.slotsCount)
        assertEquals(1, success.activitiesCount) // Created fallback
        assertTrue(success.warnings.isNotEmpty())
    }

    @Test
    fun `validateAndSanitize rejects invalid calendar dates, deduplicates ids, and strips external attachment paths`() {
        val rawJson = """
            {
              "activities": [
                { "id": "act_1", "name": "Математика" }
              ],
              "slots": [
                { "id": "dup_slot", "activityTypeId": "act_1", "dayOfWeek": 1, "startTime": "9:5", "endTime": "10:35" },
                { "id": "dup_slot", "activityTypeId": "act_1", "dayOfWeek": 2, "startTime": "11:00", "endTime": "12:30" }
              ],
              "events": [
                { "id": "e1", "title": "Impossible date", "dateIso": "2026-02-31" },
                { "id": "e2", "title": "Valid date", "dateIso": "2026-03-01" }
              ],
              "tasks": [
                {
                  "id": "t1",
                  "title": "Evil attachment task",
                  "dueDateIso": "2026-04-31",
                  "attachments": [
                    {
                      "id": "att1",
                      "displayName": "db",
                      "localPath": "/data/data/com.weekflow.app/databases/weekflow_database.db",
                      "mimeType": "application/octet-stream"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = JsonImportExportManager.validateAndSanitize(rawJson)
        assertTrue(result is ValidationResult.Success)
        val success = result as ValidationResult.Success

        assertEquals(2, success.slotsCount)
        assertEquals(2, success.payload.slots.map { it.id }.toSet().size)
        assertEquals("09:05", success.payload.slots.first().startTime)
        assertEquals(1, success.eventsCount)
        assertEquals("2026-03-01", success.payload.events.first().dateIso)
        assertEquals(1, success.tasksCount)
        assertEquals(null, success.payload.tasks.first().dueDateIso)
        assertTrue(success.payload.tasks.first().attachments.isEmpty())
        assertTrue(success.warnings.size >= 3)
    }

    @Test
    fun `validateAndSanitize rejects oversized payload`() {
        val hugeInput = "a".repeat(2_000_001)
        val result = JsonImportExportManager.validateAndSanitize(hugeInput)
        assertTrue(result is ValidationResult.Error)
    }
}
