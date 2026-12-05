package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.repository.SimpleJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseTitle: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String? = null,
    val apkSizeBytes: Long? = null
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object GitHubUpdateChecker {
    const val REPO_OWNER = "demaxio"
    const val REPO_NAME = "brain_games"
    const val REPO_RELEASES_WEB_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val ALL_RELEASES_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=1"
    private const val TAGS_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/tags?per_page=1"
    private const val UPDATES_CACHE_DIR = "updates"

    fun isNewerVersion(remoteTag: String, currentVersion: String = BuildConfig.VERSION_NAME): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val localParts = parseVersionParts(currentVersion)
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    internal fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isBlank()) return listOf(0)
        return cleaned.split('.').mapNotNull { seg ->
            seg.filter { it.isDigit() }.toIntOrNull()
        }.ifEmpty { listOf(0) }
    }

    suspend fun checkForUpdate(currentVersion: String = BuildConfig.VERSION_NAME): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            try {
                val release = fetchLatestReleaseObject() ?: fetchLatestTagFallback()
                if (release == null) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersion)
                }
                if (isNewerVersion(release.tagName, currentVersion)) {
                    UpdateCheckResult.UpdateAvailable(release)
                } else {
                    UpdateCheckResult.UpToDate(currentVersion)
                }
            } catch (e: Exception) {
                UpdateCheckResult.Error(
                    e.localizedMessage ?: "Не удалось подключиться к GitHub"
                )
            }
        }

    @Suppress("UNCHECKED_CAST")
    private fun fetchLatestReleaseObject(): GitHubReleaseInfo? {
        val latestResp = httpGet(LATEST_RELEASE_API)
        val obj: Map<String, Any?>? = when (latestResp.first) {
            200 -> SimpleJson.parseObject(latestResp.second)
            404 -> {
                val listResp = httpGet(ALL_RELEASES_API)
                if (listResp.first == 200) {
                    val arr = SimpleJson.parseAny(listResp.second) as? List<*>
                    arr?.firstOrNull() as? Map<String, Any?>
                } else null
            }
            else -> throw IllegalStateException("Код ответа GitHub: ${latestResp.first}")
        }
        if (obj == null) return null

        val tagName = (obj["tag_name"] as? String)?.trim().orEmpty()
        if (tagName.isEmpty()) return null
        val name = (obj["name"] as? String)?.takeIf { it.isNotBlank() } ?: tagName
        val body = (obj["body"] as? String)?.trim().orEmpty()
        val htmlUrl = (obj["html_url"] as? String)?.takeIf { it.isNotBlank() } ?: REPO_RELEASES_WEB_URL
        val assets = obj["assets"] as? List<*> ?: emptyList<Any?>()
        val apkAssets = assets.mapNotNull { raw ->
            val asset = raw as? Map<String, Any?> ?: return@mapNotNull null
            val assetName = (asset["name"] as? String).orEmpty()
            val dl = asset["browser_download_url"] as? String
            val size = (asset["size"] as? Number)?.toLong()
            if (assetName.endsWith(".apk", ignoreCase = true) && !dl.isNullOrBlank()) {
                Triple(assetName, dl, size)
            } else {
                null
            }
        }
        val preferredApk = apkAssets.firstOrNull { (fileName, _, _) ->
            fileName.contains("debug", ignoreCase = true) || fileName.equals("app-debug.apk", ignoreCase = true)
        } ?: apkAssets.firstOrNull()

        return GitHubReleaseInfo(
            tagName = tagName,
            releaseTitle = name,
            notes = body,
            htmlUrl = htmlUrl,
            apkDownloadUrl = preferredApk?.second,
            apkFileName = preferredApk?.first,
            apkSizeBytes = preferredApk?.third
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun fetchLatestTagFallback(): GitHubReleaseInfo? {
        val resp = httpGet(TAGS_API)
        if (resp.first != 200) return null
        val arr = SimpleJson.parseAny(resp.second) as? List<*> ?: return null
        val first = arr.firstOrNull() as? Map<String, Any?> ?: return null
        val tagName = (first["name"] as? String)?.trim().orEmpty()
        if (tagName.isEmpty()) return null
        return GitHubReleaseInfo(
            tagName = tagName,
            releaseTitle = "Версия $tagName",
            notes = "Доступен новый тег в репозитории $REPO_OWNER/$REPO_NAME.",
            htmlUrl = "$REPO_RELEASES_WEB_URL/tag/$tagName",
            apkDownloadUrl = null
        )
    }

    private fun httpGet(urlString: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "NeuroChallenge-Android/${BuildConfig.VERSION_NAME}")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to body
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: GitHubReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val downloadUrl = release.apkDownloadUrl
            ?: return@withContext Result.failure(IllegalStateException("В релизе не найден APK-файл"))
        if (!downloadUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Разрешена загрузка только по HTTPS"))
        }

        val updatesDir = File(appContext.cacheDir, UPDATES_CACHE_DIR).apply { mkdirs() }
        updatesDir.listFiles()?.forEach { oldFile ->
            if (oldFile.isFile) oldFile.delete()
        }

        val safeTag = sanitizeFileSegment(release.tagName.ifBlank { "update" })
        val partFile = File(updatesDir, "neuro_update_$safeTag.apk.part")
        val finalFile = File(updatesDir, "neuro_update_$safeTag.apk")

        var connection: HttpURLConnection? = null
        try {
            connection = openConnectionFollowingRedirects(downloadUrl)
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("Ошибка загрузки APK (HTTP $responseCode)")
                )
            }

            val headerLen = connection.contentLengthLong
            val expectedTotal = when {
                headerLen > 0L -> headerLen
                (release.apkSizeBytes ?: 0L) > 0L -> release.apkSizeBytes!!
                else -> -1L
            }

            var downloaded = 0L
            var lastReported = 0L
            onProgress(0L, expectedTotal)

            connection.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastReported >= 64 * 1024 || (expectedTotal > 0 && downloaded >= expectedTotal)) {
                            lastReported = downloaded
                            onProgress(downloaded, expectedTotal)
                        }
                    }
                    output.flush()
                }
            }

            if (!isValidApkFile(partFile)) {
                partFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("Загруженный файл повреждён или не является APK")
                )
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            onProgress(finalFile.length(), expectedTotal.coerceAtLeast(finalFile.length()))
            Result.success(finalFile)
        } catch (e: Exception) {
            partFile.delete()
            if (e is kotlinx.coroutines.CancellationException) throw e
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "Не удалось скачать APK")
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun openConnectionFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects <= 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                setRequestProperty("User-Agent", "NeuroChallenge-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in listOf(
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    HttpURLConnection.HTTP_SEE_OTHER,
                    307,
                    308
                )
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Пустой редирект при загрузке APK")
                }
                val resolved = URL(URL(currentUrl), location).toString()
                if (!resolved.startsWith("https://", ignoreCase = true)) {
                    throw IllegalStateException("Небезопасный редирект при загрузке APK")
                }
                currentUrl = resolved
                redirects++
            } else {
                return conn
            }
        }
        throw IllegalStateException("Слишком много перенаправлений при загрузке APK")
    }

    internal fun sanitizeFileSegment(raw: String): String {
        val cleaned = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_')
        return cleaned.ifEmpty { "release" }
    }

    internal fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 4L) return false
        return file.inputStream().use { stream ->
            val header = ByteArray(4)
            val count = stream.read(header)
            count == 4 &&
                header[0] == 0x50.toByte() && // 'P'
                header[1] == 0x4B.toByte() && // 'K'
                header[2] == 0x03.toByte() &&
                header[3] == 0x04.toByte()
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings(context: Context): Result<Unit> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun installDownloadedApk(context: Context, apkFile: File): Result<Unit> {
        if (!apkFile.exists()) {
            return Result.failure(IllegalStateException("Файл обновления не найден"))
        }
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
        }
    }

    fun formatBytesMb(bytes: Long): String {
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f МБ", mb)
    }

    fun openReleaseInBrowser(context: Context, release: GitHubReleaseInfo) {
        val target = release.apkDownloadUrl ?: release.htmlUrl
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
