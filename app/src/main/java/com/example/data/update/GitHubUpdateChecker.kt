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
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseTitle: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String? = null,
    val apkSizeBytes: Long? = null
)

internal data class RepoApkEntry(
    val blobSha: String?,
    val sizeBytes: Long?,
    val downloadUrl: String?,
    val htmlUrl: String?
)

internal data class RepoApkCommit(
    val commitSha: String?,
    val message: String,
    val commitTimeMs: Long?,
    val htmlUrl: String?
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object GitHubUpdateChecker {
    const val REPO_OWNER = "demaxio"
    const val REPO_NAME = "brain_games"
    const val REPO_APK_FILE_NAME = "app-debug.apk"
    const val REPO_RELEASES_WEB_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
    private const val REPO_WEB_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val ALL_RELEASES_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=1"
    private const val TAGS_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/tags?per_page=1"
    private const val ROOT_CONTENTS_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/contents"
    private const val APK_COMMITS_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/commits?path=$REPO_APK_FILE_NAME&per_page=1"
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

    internal fun parseVersionFromCommitMessage(message: String): String? {
        val match = Regex("""\b[vV]?(\d+\.\d+(?:\.\d+)?)\b""").find(message)
        return match?.groupValues?.getOrNull(1)
    }

    internal fun parseIsoUtcMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }
                val parsed = sdf.parse(trimmed)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }

    internal fun computeGitBlobSha(file: File): String? {
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val length = file.length()
            val digest = MessageDigest.getInstance("SHA-1")
            digest.update("blob $length\u0000".toByteArray(Charsets.UTF_8))
            val buffer = ByteArray(16 * 1024)
            FileInputStream(file).use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().joinToString("") { b -> "%02x".format(b) }
        }.getOrNull()
    }

    fun getInstalledApkGitBlobSha(context: Context): String? {
        val sourcePath = context.applicationInfo?.sourceDir ?: return null
        return computeGitBlobSha(File(sourcePath))
    }

    internal fun evaluateRepoApkUpdate(
        apkEntry: RepoApkEntry?,
        commit: RepoApkCommit?,
        localBlobSha: String?,
        currentVersion: String = BuildConfig.VERSION_NAME,
        buildTimestampMs: Long = BuildConfig.BUILD_TIMESTAMP_MS
    ): GitHubReleaseInfo? {
        if (apkEntry == null || apkEntry.downloadUrl.isNullOrBlank()) return null

        val remoteSha = apkEntry.blobSha
        if (!remoteSha.isNullOrBlank() && !localBlobSha.isNullOrBlank() &&
            remoteSha.equals(localBlobSha, ignoreCase = true)
        ) {
            return null
        }

        val commitMsg = commit?.message?.trim().orEmpty()
        val commitVersion = parseVersionFromCommitMessage(commitMsg)
        val commitTimeMs = commit?.commitTimeMs

        val isUpdate = when {
            commitVersion != null && isNewerVersion(commitVersion, currentVersion) -> true
            commitVersion != null && isNewerVersion(currentVersion, commitVersion) -> false
            else -> commitTimeMs != null && commitTimeMs > buildTimestampMs + 5_000L
        }
        if (!isUpdate) return null

        val labelDate = commitTimeMs?.let { ms ->
            SimpleDateFormat("dd.MM HH:mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Europe/Moscow")
            }.format(Date(ms))
        }
        val tagName = when {
            commitVersion != null -> "v$commitVersion"
            labelDate != null -> "от $labelDate"
            else -> "новая сборка"
        }
        val notes = commitMsg
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.take(180)
            ?: "Доступна обновлённая версия игры."

        return GitHubReleaseInfo(
            tagName = tagName,
            releaseTitle = "Обновление $tagName",
            notes = notes,
            htmlUrl = commit?.htmlUrl ?: apkEntry.htmlUrl ?: REPO_WEB_URL,
            apkDownloadUrl = apkEntry.downloadUrl,
            apkFileName = REPO_APK_FILE_NAME,
            apkSizeBytes = apkEntry.sizeBytes
        )
    }

    suspend fun checkForUpdate(
        context: Context? = null,
        currentVersion: String = BuildConfig.VERSION_NAME,
        buildTimestampMs: Long = BuildConfig.BUILD_TIMESTAMP_MS
    ): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            try {
                val repoApkEntry = runCatching { fetchRepoRootApkEntry() }.getOrNull()
                val release = fetchLatestReleaseObject() ?: fetchLatestTagFallback()

                if (release != null && isNewerVersion(release.tagName, currentVersion)) {
                    val enriched = if (release.apkDownloadUrl.isNullOrBlank() && repoApkEntry?.downloadUrl != null) {
                        release.copy(
                            apkDownloadUrl = repoApkEntry.downloadUrl,
                            apkFileName = REPO_APK_FILE_NAME,
                            apkSizeBytes = repoApkEntry.sizeBytes
                        )
                    } else {
                        release
                    }
                    return@withContext UpdateCheckResult.UpdateAvailable(enriched)
                }

                if (repoApkEntry != null) {
                    val commit = runCatching { fetchRepoApkLatestCommit() }.getOrNull()
                    val localBlobSha = context?.let(::getInstalledApkGitBlobSha)
                    val repoUpdate = evaluateRepoApkUpdate(
                        apkEntry = repoApkEntry,
                        commit = commit,
                        localBlobSha = localBlobSha,
                        currentVersion = currentVersion,
                        buildTimestampMs = buildTimestampMs
                    )
                    if (repoUpdate != null) {
                        return@withContext UpdateCheckResult.UpdateAvailable(repoUpdate)
                    }
                }

                UpdateCheckResult.UpToDate(currentVersion)
            } catch (e: Exception) {
                UpdateCheckResult.Error(
                    e.localizedMessage ?: "Не удалось проверить обновления"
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
            else -> throw IllegalStateException("Код ответа сервера: ${latestResp.first}")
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
            fileName.contains("debug", ignoreCase = true) || fileName.equals(REPO_APK_FILE_NAME, ignoreCase = true)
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
            notes = "Доступна новая версия игры.",
            htmlUrl = "$REPO_RELEASES_WEB_URL/tag/$tagName",
            apkDownloadUrl = null
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun fetchRepoRootApkEntry(): RepoApkEntry? {
        val resp = httpGet(ROOT_CONTENTS_API)
        if (resp.first != 200) return null
        val arr = SimpleJson.parseAny(resp.second) as? List<*> ?: return null
        val entry = arr.mapNotNull { it as? Map<String, Any?> }.firstOrNull { item ->
            val name = (item["name"] as? String).orEmpty()
            val path = (item["path"] as? String).orEmpty()
            name.equals(REPO_APK_FILE_NAME, ignoreCase = true) ||
                path.equals(REPO_APK_FILE_NAME, ignoreCase = true)
        } ?: return null

        val sha = (entry["sha"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val size = (entry["size"] as? Number)?.toLong()
        val downloadUrl = (entry["download_url"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: "https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/HEAD/$REPO_APK_FILE_NAME"
        val htmlUrl = (entry["html_url"] as? String)?.trim()?.takeIf { it.isNotEmpty() }

        return RepoApkEntry(
            blobSha = sha,
            sizeBytes = size,
            downloadUrl = downloadUrl,
            htmlUrl = htmlUrl
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun fetchRepoApkLatestCommit(): RepoApkCommit? {
        val resp = httpGet(APK_COMMITS_API)
        if (resp.first != 200) return null
        val arr = SimpleJson.parseAny(resp.second) as? List<*> ?: return null
        val first = arr.firstOrNull() as? Map<String, Any?> ?: return null
        val commitObj = first["commit"] as? Map<String, Any?>
        val message = (commitObj?.get("message") as? String).orEmpty()
        val committer = commitObj?.get("committer") as? Map<String, Any?>
        val author = commitObj?.get("author") as? Map<String, Any?>
        val dateStr = (committer?.get("date") as? String) ?: (author?.get("date") as? String)
        val commitTimeMs = parseIsoUtcMillis(dateStr)
        val sha = (first["sha"] as? String)?.trim()
        val htmlUrl = (first["html_url"] as? String)?.trim()
        return RepoApkCommit(
            commitSha = sha,
            message = message,
            commitTimeMs = commitTimeMs,
            htmlUrl = htmlUrl
        )
    }

    private fun httpGet(urlString: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            useCaches = false
            defaultUseCaches = false
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("Cache-Control", "no-cache, no-store")
            setRequestProperty("Pragma", "no-cache")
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
