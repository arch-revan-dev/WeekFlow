package com.weekflow.app.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateManagerTest {

    @Test
    fun `normalizeVersion strips prefix, spaces, and prerelease suffixes`() {
        assertEquals("4.8.0", GitHubUpdateManager.normalizeVersion("v4.8.0"))
        assertEquals("4.8.1", GitHubUpdateManager.normalizeVersion("  V4.8.1-beta.1  "))
        assertEquals("5.0.0", GitHubUpdateManager.normalizeVersion("5.0.0+20261213"))
    }

    @Test
    fun `isNewerVersion compares semantic versions accurately`() {
        assertTrue(GitHubUpdateManager.isNewerVersion("v4.8.0", "4.7.0"))
        assertTrue(GitHubUpdateManager.isNewerVersion("v4.7.1", "4.7.0"))
        assertTrue(GitHubUpdateManager.isNewerVersion("4.10.0", "4.7.9"))
        assertTrue(GitHubUpdateManager.isNewerVersion("5.0", "4.9.9"))
        assertTrue(GitHubUpdateManager.isNewerVersion("4.8", "4.7.0"))

        assertFalse(GitHubUpdateManager.isNewerVersion("v4.7.0", "4.7.0"))
        assertFalse(GitHubUpdateManager.isNewerVersion("4.6.9", "4.7.0"))
        assertFalse(GitHubUpdateManager.isNewerVersion("v3.9.9", "4.7.0"))
    }

    @Test
    fun `parseMicroChangelog extracts clean bullets and skips noise`() {
        val body = """
            ## Что нового в v4.8.0
            ---
            - **Автообновление** с [GitHub Releases](https://github.com/arch-revan-dev/WeekFlow/releases)
            * Гибкий `журнал уведомлений` и изменений
            • Обновлённые плашки `Сегодня` и отмены действий
            - Улучшенная стабильность виджетов
            - Исправлен баг переключения недель
            - Шестой пункт сверх лимита
            **Full Changelog**: https://github.com/arch-revan-dev/WeekFlow/compare/v4.7.0...v4.8.0
        """.trimIndent()

        val result = GitHubUpdateManager.parseMicroChangelog(body, maxItems = 5)
        assertEquals(
            listOf(
                "Автообновление с GitHub Releases",
                "Гибкий журнал уведомлений и изменений",
                "Обновлённые плашки Сегодня и отмены действий",
                "Улучшенная стабильность виджетов",
                "Исправлен баг переключения недель"
            ),
            result
        )
    }

    @Test
    fun `parseMicroChangelog falls back to non-bullet lines and handles blank input`() {
        assertEquals(emptyList<String>(), GitHubUpdateManager.parseMicroChangelog("   \n\n  "))

        val plainBody = """
            ### Release 4.8.0
            Добавлен центр уведомлений.
            Ускорена загрузка расписания.
        """.trimIndent()
        assertEquals(
            listOf("Добавлен центр уведомлений.", "Ускорена загрузка расписания."),
            GitHubUpdateManager.parseMicroChangelog(plainBody)
        )
    }

    @Test
    fun `isTrustedDownloadUrl enforces HTTPS and GitHub host allowlist`() {
        assertTrue(
            GitHubUpdateManager.isTrustedDownloadUrl(
                "https://github.com/arch-revan-dev/WeekFlow/releases/download/v4.8.0/WeekFlow-v4.8.0-release.apk"
            )
        )
        assertTrue(
            GitHubUpdateManager.isTrustedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset-123/app.apk"
            )
        )
        assertTrue(
            GitHubUpdateManager.isTrustedDownloadUrl(
                "https://release-assets.githubusercontent.com/download/WeekFlow.apk"
            )
        )

        // Reject HTTP, untrusted hosts, and spoofed suffixes
        assertFalse(
            GitHubUpdateManager.isTrustedDownloadUrl(
                "http://github.com/arch-revan-dev/WeekFlow/releases/download/v4.8.0/WeekFlow.apk"
            )
        )
        assertFalse(
            GitHubUpdateManager.isTrustedDownloadUrl(
                "https://evil-githubusercontent.com/WeekFlow.apk"
            )
        )
        assertFalse(
            GitHubUpdateManager.isTrustedDownloadUrl(
                "https://example.com/WeekFlow.apk"
            )
        )
        assertFalse(
            GitHubUpdateManager.isTrustedDownloadUrl(
                "https://github.com.evil.com/WeekFlow.apk"
            )
        )
        assertFalse(GitHubUpdateManager.isTrustedDownloadUrl("javascript:alert(1)"))
        assertFalse(GitHubUpdateManager.isTrustedDownloadUrl("not a url"))
    }

    @Test
    fun `formatBytes formats KB and MB cleanly`() {
        assertEquals("", GitHubUpdateManager.formatBytes(0L))
        assertEquals("", GitHubUpdateManager.formatBytes(-50L))
        assertEquals("512 КБ", GitHubUpdateManager.formatBytes(512L * 1024L))
        assertEquals("14.5 МБ", GitHubUpdateManager.formatBytes((14.5 * 1024 * 1024).toLong()))
    }
}
