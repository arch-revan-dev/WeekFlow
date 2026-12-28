package com.weekflow.app.core.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.weekflow.app.BuildConfig
import com.weekflow.app.core.notifications.NotificationHelper
import com.weekflow.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

data class AppUpdateInfo(
    val versionName: String,
    val tagName: String,
    val releaseTitle: String,
    val publishedAtIso: String,
    val microChangelog: List<String>,
    val fullChangelog: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val releaseHtmlUrl: String
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val currentVersion: String, val checkedAtMillis: Long) : AppUpdateState
    data class Available(val info: AppUpdateInfo, val bannerDismissed: Boolean = false) : AppUpdateState
    data class Downloading(
        val info: AppUpdateInfo,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateState
    data class ReadyToInstall(val info: AppUpdateInfo, val apkPath: String) : AppUpdateState
    data class InstallPermissionRequired(val info: AppUpdateInfo, val apkPath: String) : AppUpdateState
    data class Error(val message: String, val info: AppUpdateInfo? = null) : AppUpdateState
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

class GitHubUpdateManager(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val notificationHelper: NotificationHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    val currentVersionName: String
        get() = BuildConfig.VERSION_NAME

    @Volatile
    private var lastNotifiedTag: String? = null
    private val downloadInFlight = AtomicBoolean(false)

    fun checkIfDue() {
        scope.launch {
            val prefs = preferencesRepository.userPreferences.first()
            if (!prefs.autoUpdateEnabled) return@launch
            val intervalMs = prefs.updateCheckIntervalHours * 60L * 60L * 1000L
            val elapsed = System.currentTimeMillis() - prefs.lastUpdateCheckMillis
            if (prefs.lastUpdateCheckMillis == 0L || intervalMs == 0L || elapsed >= intervalMs) {
                checkForUpdatesInternal(manual = false)
            }
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        scope.launch {
            checkForUpdatesInternal(manual = manual)
        }
    }

    private suspend fun checkForUpdatesInternal(manual: Boolean) {
        val currentState = _state.value
        if (currentState is AppUpdateState.Checking || currentState is AppUpdateState.Downloading) return
        if (manual) {
            _state.value = AppUpdateState.Checking
        }

        try {
            val dto = withContext(Dispatchers.IO) { fetchLatestRelease() }
            val now = System.currentTimeMillis()
            preferencesRepository.updateLastUpdateCheckMillis(now)

            if (dto == null || dto.draft || dto.tagName.isBlank()) {
                if (manual) {
                    _state.value = AppUpdateState.UpToDate(currentVersionName, now)
                }
                return
            }

            val normalizedRemote = normalizeVersion(dto.tagName)
            val prefs = preferencesRepository.userPreferences.first()

            if (!isNewerVersion(normalizedRemote, currentVersionName)) {
                if (manual) {
                    _state.value = AppUpdateState.UpToDate(currentVersionName, now)
                }
                return
            }

            if (!manual && prefs.skippedUpdateVersion == normalizedRemote) {
                return
            }

            val apkAsset = dto.assets.firstOrNull {
                it.name.endsWith("-release.apk", ignoreCase = true) && isTrustedDownloadUrl(it.browserDownloadUrl)
            } ?: dto.assets.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true) && isTrustedDownloadUrl(it.browserDownloadUrl)
            }

            val safeHtmlUrl = dto.htmlUrl.trim().takeIf { isTrustedDownloadUrl(it) } ?: REPO_RELEASES_URL
            val microLog = parseMicroChangelog(dto.body.orEmpty())
            val info = AppUpdateInfo(
                versionName = normalizedRemote,
                tagName = dto.tagName.trim(),
                releaseTitle = dto.name?.trim().takeUnless { it.isNullOrBlank() } ?: "WeekFlow ${dto.tagName.trim()}",
                publishedAtIso = dto.publishedAt?.take(10).orEmpty(),
                microChangelog = microLog,
                fullChangelog = dto.body?.trim().orEmpty(),
                apkDownloadUrl = apkAsset?.browserDownloadUrl,
                apkSizeBytes = apkAsset?.size ?: 0L,
                releaseHtmlUrl = safeHtmlUrl
            )

            // Check if already downloaded on device
            val cachedApk = getApkFileForVersion(info.versionName)
            if (cachedApk.exists() && cachedApk.length() > 100_000L &&
                (info.apkSizeBytes <= 0L || cachedApk.length() == info.apkSizeBytes) &&
                isValidAppApk(cachedApk)
            ) {
                _state.value = AppUpdateState.ReadyToInstall(info, cachedApk.absolutePath)
            } else {
                _state.value = AppUpdateState.Available(info = info, bannerDismissed = false)
            }

            if (prefs.notifyOnUpdateAvailable && lastNotifiedTag != info.tagName) {
                lastNotifiedTag = info.tagName
                notificationHelper.showUpdateAvailableNotification(
                    versionTag = info.tagName,
                    microChangelog = info.microChangelog
                )
            }
        } catch (e: Exception) {
            if (manual) {
                _state.value = AppUpdateState.Error(
                    message = "Не удалось проверить обновления. Проверьте подключение к интернету."
                )
            }
        }
    }

    fun downloadAndInstall(info: AppUpdateInfo) {
        val downloadUrl = info.apkDownloadUrl
        if (downloadUrl.isNullOrBlank() || !isTrustedDownloadUrl(downloadUrl)) {
            openReleaseInBrowser(info.releaseHtmlUrl)
            return
        }
        if (!downloadInFlight.compareAndSet(false, true)) return

        scope.launch {
            try {
                val targetFile = getApkFileForVersion(info.versionName)
                if (targetFile.exists() && targetFile.length() > 100_000L &&
                    (info.apkSizeBytes <= 0L || targetFile.length() == info.apkSizeBytes) &&
                    isValidAppApk(targetFile)
                ) {
                    launchInstallerOrRequestPermission(info, targetFile)
                    return@launch
                }

                if (info.apkSizeBytes > MAX_APK_BYTES) {
                    _state.value = AppUpdateState.Error("Размер APK превышает допустимый лимит", info)
                    return@launch
                }

                _state.value = AppUpdateState.Downloading(
                    info = info,
                    progressPercent = 0,
                    downloadedBytes = 0L,
                    totalBytes = info.apkSizeBytes
                )

                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                updatesDir.listFiles()?.forEach { file ->
                    if (file.name != targetFile.name) {
                        runCatching { file.delete() }
                    }
                }
                val tempFile = File(updatesDir, "${targetFile.name}.part")

                try {
                    var conn = openConnection(downloadUrl)
                    var redirects = 0
                    while (conn.responseCode in 300..399 && redirects < 5) {
                        val nextLoc = conn.getHeaderField("Location") ?: break
                        if (!isTrustedDownloadUrl(nextLoc)) {
                            conn.disconnect()
                            throw SecurityException("Untrusted redirect host")
                        }
                        conn.disconnect()
                        conn = openConnection(nextLoc)
                        redirects++
                    }

                    if (conn.responseCode !in 200..299) {
                        conn.disconnect()
                        _state.value = AppUpdateState.Error("Ошибка загрузки (HTTP ${conn.responseCode})", info)
                        return@launch
                    }

                    val totalBytes = conn.contentLengthLong.takeIf { it > 0 } ?: info.apkSizeBytes
                    if (totalBytes > MAX_APK_BYTES) {
                        conn.disconnect()
                        _state.value = AppUpdateState.Error("Размер APK превышает допустимый лимит", info)
                        return@launch
                    }

                    var downloaded = 0L
                    var lastReportedPct = -1

                    conn.inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                downloaded += read
                                if (downloaded > MAX_APK_BYTES) {
                                    throw SecurityException("APK download exceeded size cap")
                                }
                                output.write(buffer, 0, read)
                                val pct = if (totalBytes > 0) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    0
                                }
                                if (pct != lastReportedPct) {
                                    lastReportedPct = pct
                                    _state.value = AppUpdateState.Downloading(
                                        info = info,
                                        progressPercent = pct,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes
                                    )
                                }
                            }
                        }
                    }
                    conn.disconnect()

                    if (!isValidAppApk(tempFile)) {
                        runCatching { tempFile.delete() }
                        _state.value = AppUpdateState.Error(
                            message = "Скачанный файл не прошёл проверку пакета WeekFlow",
                            info = info
                        )
                        return@launch
                    }

                    if (targetFile.exists()) targetFile.delete()
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }

                    launchInstallerOrRequestPermission(info, targetFile)
                } catch (_: Exception) {
                    runCatching { tempFile.delete() }
                    _state.value = AppUpdateState.Error(
                        message = "Не удалось скачать APK. Попробуйте ещё раз или откройте GitHub Releases.",
                        info = info
                    )
                }
            } finally {
                downloadInFlight.set(false)
            }
        }
    }

    fun retryInstallIfReady() {
        val current = _state.value
        val (info, path) = when (current) {
            is AppUpdateState.ReadyToInstall -> current.info to current.apkPath
            is AppUpdateState.InstallPermissionRequired -> current.info to current.apkPath
            else -> return
        }
        val file = File(path)
        if (file.exists()) {
            launchInstallerOrRequestPermission(info, file)
        }
    }

    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {}
        }
    }

    fun openReleaseInBrowser(url: String = REPO_RELEASES_URL) {
        val safeUrl = url.trim().takeIf { isTrustedDownloadUrl(it) } ?: REPO_RELEASES_URL
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    fun dismissBanner() {
        val current = _state.value
        if (current is AppUpdateState.Available) {
            _state.value = current.copy(bannerDismissed = true)
        }
    }

    fun skipVersion(versionName: String) {
        scope.launch {
            preferencesRepository.updateSkippedUpdateVersion(normalizeVersion(versionName))
            _state.value = AppUpdateState.Idle
        }
    }

    private fun launchInstallerOrRequestPermission(info: AppUpdateInfo, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            _state.value = AppUpdateState.InstallPermissionRequired(info, apkFile.absolutePath)
            return
        }
        _state.value = AppUpdateState.ReadyToInstall(info, apkFile.absolutePath)
        try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        } catch (_: Exception) {
            _state.value = AppUpdateState.Error("Не удалось запустить установщик APK", info)
        }
    }

    private fun getApkFileForVersion(versionName: String): File {
        val safeVer = versionName.replace(Regex("[^0-9A-Za-z._-]"), "_")
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        return File(dir, "WeekFlow-$safeVer.apk")
    }

    private fun openConnection(url: String): HttpURLConnection {
        return (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 15_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "WeekFlow-Android/${BuildConfig.VERSION_NAME}")
        }
    }

    private fun isValidAppApk(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 100_000L) return false
        return runCatching {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageArchiveInfo(
                    file.absolutePath,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            }
            pkgInfo?.packageName == context.packageName
        }.getOrDefault(false)
    }

    private fun fetchLatestRelease(): GitHubReleaseDto? {
        val conn = openConnection(LATEST_RELEASE_API_URL).apply {
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val bodyBytes = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var totalRead = 0
            conn.inputStream.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    totalRead += read
                    if (totalRead > MAX_API_RESPONSE_BYTES) {
                        throw SecurityException("Release API payload exceeded size cap")
                    }
                    bodyBytes.write(buffer, 0, read)
                }
            }
            jsonParser.decodeFromString<GitHubReleaseDto>(bodyBytes.toString(Charsets.UTF_8.name()))
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/arch-revan-dev/WeekFlow/releases/latest"
        const val REPO_RELEASES_URL = "https://github.com/arch-revan-dev/WeekFlow/releases/latest"
        private const val MAX_API_RESPONSE_BYTES = 1_048_576
        private const val MAX_APK_BYTES = 120L * 1024 * 1024

        private val jsonParser = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        private val TRUSTED_HOSTS = setOf(
            "github.com",
            "api.github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com"
        )

        fun normalizeVersion(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V").substringBefore("-").substringBefore("+")

        fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
            val remoteParts = normalizeVersion(remoteVersion).split(".").map { it.toIntOrNull() ?: 0 }
            val currentParts = normalizeVersion(currentVersion).split(".").map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        fun isTrustedDownloadUrl(url: String): Boolean {
            if (!url.startsWith("https://", ignoreCase = true)) return false
            return try {
                val parsed = URL(url)
                val host = parsed.host.lowercase()
                host in TRUSTED_HOSTS || host.endsWith(".githubusercontent.com")
            } catch (_: Exception) {
                false
            }
        }

        fun parseMicroChangelog(markdownBody: String, maxItems: Int = 5): List<String> {
            if (markdownBody.isBlank()) return emptyList()
            val bullets = mutableListOf<String>()
            val fallbackLines = mutableListOf<String>()

            markdownBody.lines().forEach { rawLine ->
                val trimmed = rawLine.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("---") || trimmed.startsWith("```")) {
                    return@forEach
                }
                val isBullet = trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ")
                val cleaned = trimmed
                    .removePrefix("- ")
                    .removePrefix("* ")
                    .removePrefix("• ")
                    .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
                    .replace("**", "")
                    .replace("__", "")
                    .replace("`", "")
                    .trim()
                if (cleaned.length < 3) return@forEach
                if (cleaned.startsWith("Full Changelog", ignoreCase = true)) return@forEach

                if (isBullet) {
                    if (bullets.size < maxItems) bullets.add(cleaned)
                } else if (fallbackLines.size < maxItems) {
                    fallbackLines.add(cleaned)
                }
            }
            return if (bullets.isNotEmpty()) bullets else fallbackLines.take(maxItems)
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return ""
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f МБ", mb)
            else "${(bytes / 1024L).coerceAtLeast(1L)} КБ"
        }
    }
}
