package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class ReleaseInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Failed(val reason: String) : UpdateCheckResult
}

class AppUpdateService(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val updatesDir: File
        get() = File(context.cacheDir, UPDATES_SUBDIR).apply { if (!exists()) mkdirs() }

    val currentVersionName: String
        get() = BuildConfig.VERSION_NAME

    fun isDailyCheckDue(nowMs: Long = System.currentTimeMillis()): Boolean {
        val lastCheck = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        return (nowMs - lastCheck) >= CHECK_INTERVAL_MS
    }

    fun cleanupStaleApks(nowMs: Long = System.currentTimeMillis()) {
        val dir = File(context.cacheDir, UPDATES_SUBDIR)
        if (!dir.exists() || !dir.isDirectory) return

        dir.listFiles()?.forEach { file ->
            val name = file.name
            val isTemp = name.endsWith(".tmp", ignoreCase = true)
            val isTooOld = (nowMs - file.lastModified()) > STALE_APK_MAX_AGE_MS
            val versionInName = extractVersionFromFileName(name)
            val isAlreadyInstalledOrOlder = versionInName != null &&
                !isVersionNewer(remoteVersion = versionInName, currentVersion = currentVersionName)

            if (isTemp || isTooOld || isAlreadyInstalledOrOlder || !name.endsWith(".apk", ignoreCase = true)) {
                runCatching { file.delete() }
            }
        }
    }

    fun clearAllCachedApks() {
        val dir = File(context.cacheDir, UPDATES_SUBDIR)
        if (!dir.exists() || !dir.isDirectory) return
        dir.listFiles()?.forEach { file ->
            runCatching { file.delete() }
        }
    }

    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = openTrustedHttpsConnection(LATEST_RELEASE_API_URL, acceptHeader = "application/vnd.github+json")
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                recordCheckTimestamp()
                return@withContext UpdateCheckResult.UpToDate(currentVersionName)
            }
            if (responseCode == HttpURLConnection.HTTP_FORBIDDEN) {
                return@withContext UpdateCheckResult.Failed("GitHub-Limit erreicht – bitte später erneut versuchen.")
            }
            if (responseCode !in 200..299) {
                return@withContext UpdateCheckResult.Failed("Update-Server antwortete mit Code $responseCode.")
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)

            if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
                recordCheckTimestamp()
                return@withContext UpdateCheckResult.UpToDate(currentVersionName)
            }

            val tagName = json.optString("tag_name", "").trim()
            val remoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
            if (remoteVersion.isBlank()) {
                return@withContext UpdateCheckResult.Failed("Ungültige Release-Antwort von GitHub.")
            }

            val assets = json.optJSONArray("assets")
            var chosenUrl: String? = null
            var chosenSize = -1L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "")
                    if (assetName.endsWith(".apk", ignoreCase = true) && isTrustedGitHubHttpsUrl(downloadUrl)) {
                        val isPreferred = assetName.startsWith("kacka", ignoreCase = true)
                        if (chosenUrl == null || isPreferred) {
                            chosenUrl = downloadUrl
                            chosenSize = asset.optLong("size", -1L)
                            if (isPreferred) break
                        }
                    }
                }
            }

            recordCheckTimestamp()

            if (!isVersionNewer(remoteVersion, currentVersionName) || chosenUrl == null) {
                return@withContext UpdateCheckResult.UpToDate(currentVersionName)
            }

            val rawNotes = json.optString("body", "").trim()
            val cleanNotes = summarizeReleaseNotes(rawNotes)
            val htmlUrl = json.optString("html_url", RELEASES_WEB_URL)
                .takeIf { isTrustedGitHubHttpsUrl(it) }
                ?: RELEASES_WEB_URL

            UpdateCheckResult.UpdateAvailable(
                ReleaseInfo(
                    versionName = remoteVersion,
                    tagName = tagName,
                    releaseNotes = cleanNotes,
                    apkDownloadUrl = chosenUrl,
                    apkSizeBytes = chosenSize,
                    htmlUrl = htmlUrl
                )
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (ex: Exception) {
            UpdateCheckResult.Failed(
                ex.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Keine Verbindung zu GitHub möglich."
            )
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadApk(
        release: ReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!isTrustedGitHubHttpsUrl(release.apkDownloadUrl)) {
            throw IllegalArgumentException("Nicht vertrauenswürdige Download-URL.")
        }

        // Remove any previous APK so at most one installer ever sits in cache
        clearAllCachedApks()

        val tempFile = File(updatesDir, "update.apk.tmp")
        val targetFile = File(updatesDir, "kacka-v${sanitizeFileVersion(release.versionName)}.apk")
        var connection: HttpURLConnection? = null
        var succeeded = false

        try {
            connection = openTrustedHttpsConnection(
                urlString = release.apkDownloadUrl,
                acceptHeader = "application/octet-stream"
            )
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IllegalStateException("APK-Download fehlgeschlagen (HTTP $responseCode).")
            }

            val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloadedBytes = 0L
            var lastReportedBytes = 0L

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (downloadedBytes - lastReportedBytes >= 64 * 1024 || downloadedBytes == totalBytes) {
                            lastReportedBytes = downloadedBytes
                            onProgress(downloadedBytes, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            onProgress(downloadedBytes, totalBytes)

            if (!isValidApkZipHeader(tempFile)) {
                throw IllegalStateException("Heruntergeladene Datei ist keine gültige APK.")
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            succeeded = true
            targetFile
        } finally {
            connection?.disconnect()
            if (!succeeded) {
                runCatching { tempFile.delete() }
                runCatching { targetFile.delete() }
            }
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun openUnknownSourcesSettings(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openReleaseInBrowser(url: String): Boolean {
        val safeUrl = url.takeIf { isTrustedGitHubHttpsUrl(it) } ?: RELEASES_WEB_URL
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun openTrustedHttpsConnection(
        urlString: String,
        acceptHeader: String
    ): HttpURLConnection {
        var currentUrl = urlString
        var redirects = 0

        while (redirects <= MAX_REDIRECTS) {
            if (!isTrustedGitHubHttpsUrl(currentUrl)) {
                throw SecurityException("Unerwarteter Download-Host blockiert.")
            }

            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("User-Agent", "kacka-android/$currentVersionName")
            }

            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 ||
                code == 308
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Leere Weiterleitung bei GitHub-Download.")
                }
                currentUrl = URI(currentUrl).resolve(location).toString()
                redirects++
                continue
            }

            return conn
        }

        throw IllegalStateException("Zu viele Weiterleitungen beim Download.")
    }

    private fun recordCheckTimestamp() {
        prefs.edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply()
    }

    private fun isValidApkZipHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4) return false
        return runCatching {
            val header = ByteArray(4)
            FileInputStream(file).use { stream ->
                val read = stream.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    private fun summarizeReleaseNotes(raw: String): String {
        if (raw.isBlank()) return ""
        return raw.lineSequence()
            .map { it.trim() }
            .filter { line ->
                line.isNotBlank() &&
                    !line.startsWith("Automatischer Release-Build", ignoreCase = true) &&
                    !line.startsWith("- **Zertifikat", ignoreCase = true) &&
                    !line.startsWith("- **Build-Typ", ignoreCase = true) &&
                    !line.startsWith("- **Installation", ignoreCase = true)
            }
            .take(3)
            .joinToString("\n")
            .take(220)
    }

    companion object {
        private const val PREFS_NAME = "kacka_update_prefs"
        private const val KEY_LAST_CHECK_MS = "last_check_ms"
        private const val UPDATES_SUBDIR = "updates"
        private const val CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
        private const val STALE_APK_MAX_AGE_MS = 6L * 60 * 60 * 1000
        private const val MAX_REDIRECTS = 5

        const val LATEST_RELEASE_API_URL =
            "https://api.github.com/repos/raphuchur/kacka/releases/latest"
        const val RELEASES_WEB_URL =
            "https://github.com/raphuchur/kacka/releases/latest"

        fun isTrustedGitHubHttpsUrl(rawUrl: String): Boolean {
            return runCatching {
                val uri = URI(rawUrl)
                val scheme = uri.scheme?.lowercase()
                val host = uri.host?.lowercase().orEmpty()
                scheme == "https" && (
                    host == "github.com" ||
                        host == "api.github.com" ||
                        host.endsWith(".github.com") ||
                        host.endsWith(".githubusercontent.com")
                    )
            }.getOrDefault(false)
        }

        fun isVersionNewer(remoteVersion: String, currentVersion: String): Boolean {
            val remoteParts = parseNumericParts(remoteVersion)
            val currentParts = parseNumericParts(currentVersion)
            if (remoteParts.isEmpty()) return false
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        private fun parseNumericParts(version: String): List<Int> {
            val cleaned = version.trim().removePrefix("v").removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
            return cleaned.split('.').mapNotNull { it.toIntOrNull() }
        }

        private fun sanitizeFileVersion(version: String): String {
            return version.replace(Regex("[^0-9A-Za-z._-]"), "_")
        }

        private fun extractVersionFromFileName(fileName: String): String? {
            if (!fileName.startsWith("kacka-v") || !fileName.endsWith(".apk")) return null
            return fileName.removePrefix("kacka-v").removeSuffix(".apk")
        }
    }
}
