package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.Inflater
import java.util.zip.ZipInputStream

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseTitle: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String? = null,
    val apkSizeBytes: Long? = null
)

internal data class DirectApkMetadata(
    val url: String,
    val sizeBytes: Long?,
    val normalizedEtag: String?,
    val versionCode: Int?,
    val versionName: String?
)

internal data class ParsedManifestVersion(
    val versionCode: Int?,
    val versionName: String?
)

internal data class ZipCentralEntry(
    val method: Int,
    val compressedSize: Int,
    val uncompressedSize: Int,
    val localHeaderOffset: Long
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
    const val DIRECT_APK_URL = "https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/HEAD/$REPO_APK_FILE_NAME"
    private val DIRECT_APK_CANDIDATES = listOf(
        "https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/HEAD/$REPO_APK_FILE_NAME",
        "https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/main/$REPO_APK_FILE_NAME",
        "https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/master/$REPO_APK_FILE_NAME"
    )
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

    internal fun normalizeEtag(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return raw.trim()
            .removePrefix("W/")
            .trim()
            .trim('"')
            .takeIf { it.isNotEmpty() }
    }

    internal fun computeSha256(file: File): String? {
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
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

    internal fun evaluateDirectApkUpdate(
        remote: DirectApkMetadata?,
        localSha256: String?,
        localSizeBytes: Long?,
        currentVersion: String = BuildConfig.VERSION_NAME,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): GitHubReleaseInfo? {
        if (remote == null) return null

        val remoteEtag = remote.normalizedEtag
        if (!remoteEtag.isNullOrBlank() && !localSha256.isNullOrBlank() &&
            remoteEtag.equals(localSha256, ignoreCase = true)
        ) {
            return null
        }

        val rVer = remote.versionName?.trim()?.takeIf { it.isNotEmpty() }
        val rCode = remote.versionCode

        val isUpdate = when {
            rVer != null && isNewerVersion(rVer, currentVersion) -> true
            rVer != null && isNewerVersion(currentVersion, rVer) -> false
            rCode != null && rCode > currentVersionCode -> true
            rCode != null && rCode < currentVersionCode -> false
            remote.sizeBytes != null && remote.sizeBytes > 0L &&
                localSizeBytes != null && localSizeBytes > 0L &&
                remote.sizeBytes != localSizeBytes -> true
            else -> false
        }
        if (!isUpdate) return null

        val tagLabel = rVer?.let { "v$it" } ?: "новая сборка"
        val sizeLine = remote.sizeBytes?.takeIf { it > 0L }?.let {
            "Размер файла: ${formatBytesMb(it)}."
        } ?: "Готова к загрузке и установке."

        return GitHubReleaseInfo(
            tagName = tagLabel,
            releaseTitle = "Обновление $tagLabel",
            notes = sizeLine,
            htmlUrl = remote.url,
            apkDownloadUrl = remote.url,
            apkFileName = REPO_APK_FILE_NAME,
            apkSizeBytes = remote.sizeBytes
        )
    }

    suspend fun checkForUpdate(
        context: Context? = null,
        currentVersion: String = BuildConfig.VERSION_NAME,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val localFile = context?.applicationInfo?.sourceDir?.let(::File)?.takeIf { it.exists() && it.isFile }
            val localSha256 = localFile?.let(::computeSha256)
            val localSize = localFile?.length()

            var lastError: Exception? = null
            for (candidateUrl in DIRECT_APK_CANDIDATES) {
                try {
                    val head = headDirectApk(candidateUrl) ?: continue
                    val (resolvedUrl, headSize, headEtag) = head

                    // Fast path: if ETag matches installed APK SHA-256 and size matches, already up to date
                    if (headEtag != null && localSha256 != null &&
                        headEtag.equals(localSha256, ignoreCase = true) &&
                        (headSize == null || localSize == null || headSize == localSize)
                    ) {
                        return@withContext UpdateCheckResult.UpToDate(currentVersion)
                    }

                    val manifestVersion = fetchRemoteManifestVersion(resolvedUrl, headSize)
                    val metadata = DirectApkMetadata(
                        url = resolvedUrl,
                        sizeBytes = headSize,
                        normalizedEtag = headEtag,
                        versionCode = manifestVersion?.versionCode,
                        versionName = manifestVersion?.versionName
                    )

                    val update = evaluateDirectApkUpdate(
                        remote = metadata,
                        localSha256 = localSha256,
                        localSizeBytes = localSize,
                        currentVersion = currentVersion,
                        currentVersionCode = currentVersionCode
                    )
                    return@withContext if (update != null) {
                        UpdateCheckResult.UpdateAvailable(update)
                    } else {
                        UpdateCheckResult.UpToDate(currentVersion)
                    }
                } catch (e: Exception) {
                    lastError = e
                }
            }

            if (lastError != null) {
                UpdateCheckResult.Error(lastError.localizedMessage ?: "Не удалось проверить обновления")
            } else {
                UpdateCheckResult.Error("Файл обновления не найден по прямой ссылке")
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Не удалось проверить обновления")
        }
    }

    private fun headDirectApk(initialUrl: String): Triple<String, Long?, String?>? {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects <= 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = false
                useCaches = false
                defaultUseCaches = false
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("Cache-Control", "no-cache, no-store")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", "NeuroChallenge-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Пустой редирект")
                val resolved = URL(URL(currentUrl), loc).toString()
                if (!resolved.startsWith("https://", ignoreCase = true)) {
                    throw IllegalStateException("Небезопасный редирект")
                }
                currentUrl = resolved
                redirects++
                continue
            }
            try {
                if (code == HttpURLConnection.HTTP_NOT_FOUND) return null
                if (code !in 200..299) {
                    throw IllegalStateException("Код ответа сервера: $code")
                }
                val contentLen = conn.contentLengthLong.takeIf { it > 0L }
                val etag = normalizeEtag(conn.getHeaderField("ETag"))
                return Triple(currentUrl, contentLen, etag)
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Слишком много перенаправлений")
    }

    private fun fetchRemoteManifestVersion(url: String, knownTotalSize: Long?): ParsedManifestVersion? {
        val tailBytesToRead = 65_536L
        val tailResp = rangeGet(url, "bytes=-$tailBytesToRead")
        try {
            val code = tailResp.responseCode
            if (code == 206) {
                val tailData = tailResp.inputStream.use { it.readBytes() }
                val totalSize = parseContentRangeTotal(tailResp.getHeaderField("Content-Range"))
                    ?: knownTotalSize
                    ?: tailData.size.toLong()
                tailResp.disconnect()

                val tailStart = (totalSize - tailData.size.toLong()).coerceAtLeast(0L)
                val eocd = findZipEocd(tailData, tailStart) ?: return null
                val (cdOffset, cdSize) = eocd

                val cdData: ByteArray = if (cdOffset >= tailStart && cdOffset + cdSize <= tailStart + tailData.size) {
                    val relStart = (cdOffset - tailStart).toInt()
                    tailData.copyOfRange(relStart, relStart + cdSize)
                } else {
                    val cdResp = rangeGet(url, "bytes=$cdOffset-${cdOffset + cdSize - 1}")
                    try {
                        if (cdResp.responseCode !in listOf(200, 206)) return null
                        cdResp.inputStream.use { it.readBytes() }
                    } finally {
                        cdResp.disconnect()
                    }
                }

                val entry = findZipCentralEntry(cdData, "AndroidManifest.xml") ?: return null
                val fetchEnd = entry.localHeaderOffset + 30L + 512L + entry.compressedSize.toLong() - 1L
                val entryResp = rangeGet(url, "bytes=${entry.localHeaderOffset}-$fetchEnd")
                val entryBytes = try {
                    if (entryResp.responseCode !in listOf(200, 206)) return null
                    entryResp.inputStream.use { it.readBytes() }
                } finally {
                    entryResp.disconnect()
                }
                val manifestXml = extractManifestFromLocalHeaderBytes(entryBytes, entry) ?: return null
                return parseBinaryAndroidManifestVersion(manifestXml)
            } else if (code == 200) {
                // Fallback when server does not support Range requests
                ZipInputStream(tailResp.inputStream).use { zis ->
                    while (true) {
                        val ze = zis.nextEntry ?: break
                        if (ze.name == "AndroidManifest.xml") {
                            val bytes = zis.readBytes()
                            return parseBinaryAndroidManifestVersion(bytes)
                        }
                    }
                }
            }
        } finally {
            tailResp.disconnect()
        }
        return null
    }

    private fun rangeGet(initialUrl: String, rangeHeader: String): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects <= 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                useCaches = false
                defaultUseCaches = false
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Range", rangeHeader)
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("Cache-Control", "no-cache, no-store")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", "NeuroChallenge-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Пустой редирект")
                val resolved = URL(URL(currentUrl), loc).toString()
                if (!resolved.startsWith("https://", ignoreCase = true)) {
                    throw IllegalStateException("Небезопасный редирект")
                }
                currentUrl = resolved
                redirects++
            } else {
                return conn
            }
        }
        throw IllegalStateException("Слишком много перенаправлений")
    }

    private fun parseContentRangeTotal(header: String?): Long? {
        if (header.isNullOrBlank()) return null
        val slash = header.substringAfterLast('/', "").trim()
        return slash.toLongOrNull()?.takeIf { it > 0L }
    }

    private fun le16(data: ByteArray, offset: Int): Int {
        return (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8)
    }

    private fun le32(data: ByteArray, offset: Int): Long {
        return (data[offset].toLong() and 0xFFL) or
            ((data[offset + 1].toLong() and 0xFFL) shl 8) or
            ((data[offset + 2].toLong() and 0xFFL) shl 16) or
            ((data[offset + 3].toLong() and 0xFFL) shl 24)
    }

    internal fun findZipEocd(tail: ByteArray, tailStartOffset: Long): Pair<Long, Int>? {
        val minPos = (tail.size - 22).coerceAtLeast(0)
        for (i in minPos downTo 0) {
            if (tail[i] == 0x50.toByte() &&
                tail[i + 1] == 0x4B.toByte() &&
                tail[i + 2] == 0x05.toByte() &&
                tail[i + 3] == 0x06.toByte()
            ) {
                val cdSize = le32(tail, i + 12).toInt()
                val cdOffset = le32(tail, i + 16)
                if (cdSize > 0 && cdOffset >= 0 && cdOffset < tailStartOffset + i) {
                    return cdOffset to cdSize
                }
            }
        }
        return null
    }

    internal fun findZipCentralEntry(cd: ByteArray, targetName: String): ZipCentralEntry? {
        var pos = 0
        while (pos + 46 <= cd.size) {
            if (le32(cd, pos) != 0x02014B50L) break
            val method = le16(cd, pos + 10)
            val compSize = le32(cd, pos + 20).toInt()
            val uncompSize = le32(cd, pos + 24).toInt()
            val nameLen = le16(cd, pos + 28)
            val extraLen = le16(cd, pos + 30)
            val commentLen = le16(cd, pos + 32)
            val localOffset = le32(cd, pos + 42)
            if (pos + 46 + nameLen <= cd.size) {
                val name = String(cd, pos + 46, nameLen, Charsets.UTF_8)
                if (name == targetName) {
                    return ZipCentralEntry(
                        method = method,
                        compressedSize = compSize,
                        uncompressedSize = uncompSize,
                        localHeaderOffset = localOffset
                    )
                }
            }
            pos += 46 + nameLen + extraLen + commentLen
        }
        return null
    }

    private fun extractManifestFromLocalHeaderBytes(bytes: ByteArray, entry: ZipCentralEntry): ByteArray? {
        if (bytes.size < 30 || le32(bytes, 0) != 0x04034B50L) return null
        val nameLen = le16(bytes, 26)
        val extraLen = le16(bytes, 28)
        val dataStart = 30 + nameLen + extraLen
        val dataEnd = dataStart + entry.compressedSize
        if (dataStart < 30 || dataEnd > bytes.size) return null

        return when (entry.method) {
            0 -> bytes.copyOfRange(dataStart, dataEnd)
            8 -> {
                val inflater = Inflater(true)
                try {
                    inflater.setInput(bytes, dataStart, entry.compressedSize)
                    val out = ByteArrayOutputStream(entry.uncompressedSize.coerceAtLeast(1024))
                    val buf = ByteArray(4096)
                    while (!inflater.finished()) {
                        val n = inflater.inflate(buf)
                        if (n == 0) {
                            if (inflater.needsInput() || inflater.needsDictionary()) break
                        } else {
                            out.write(buf, 0, n)
                        }
                    }
                    out.toByteArray()
                } finally {
                    inflater.end()
                }
            }
            else -> null
        }
    }

    internal fun parseBinaryAndroidManifestVersion(data: ByteArray): ParsedManifestVersion? {
        if (data.size < 16) return null
        val magic = le16(data, 0)
        if (magic != 0x0003) return null
        val spOff = le16(data, 2)
        if (spOff + 28 > data.size || le16(data, spOff) != 0x0001) return null

        val spHdr = le16(data, spOff + 2)
        val spSize = le32(data, spOff + 4).toInt()
        val strCount = le32(data, spOff + 8).toInt()
        val flags = le32(data, spOff + 16).toInt()
        val stringsStart = spOff + le32(data, spOff + 20).toInt()
        val isUtf8 = (flags and (1 shl 8)) != 0
        val offsetsBase = spOff + spHdr

        if (strCount <= 0 || offsetsBase + strCount * 4 > data.size) return null

        val strings = ArrayList<String>(strCount)
        for (i in 0 until strCount) {
            var off = stringsStart + le32(data, offsetsBase + i * 4).toInt()
            if (off < 0 || off >= data.size) {
                strings.add("")
                continue
            }
            if (isUtf8) {
                val c0 = data[off].toInt() and 0xFF
                off += if ((c0 and 0x80) != 0) 2 else 1
                if (off >= data.size) {
                    strings.add("")
                    continue
                }
                val b0 = data[off].toInt() and 0xFF
                val byteLen = if ((b0 and 0x80) != 0 && off + 1 < data.size) {
                    val b1 = data[off + 1].toInt() and 0xFF
                    off += 2
                    ((b0 and 0x7F) shl 8) or b1
                } else {
                    off += 1
                    b0
                }
                val safeLen = byteLen.coerceAtMost((data.size - off).coerceAtLeast(0))
                strings.add(String(data, off, safeLen, Charsets.UTF_8))
            } else {
                if (off + 2 > data.size) {
                    strings.add("")
                    continue
                }
                var charLen = le16(data, off)
                off += 2
                if ((charLen and 0x8000) != 0 && off + 2 <= data.size) {
                    charLen = ((charLen and 0x7FFF) shl 16) or le16(data, off)
                    off += 2
                }
                val byteLen = (charLen * 2).coerceAtMost((data.size - off).coerceAtLeast(0))
                strings.add(String(data, off, byteLen, Charsets.UTF_16LE))
            }
        }

        var pos = spOff + spSize
        while (pos + 8 <= data.size) {
            val ctype = le16(data, pos)
            val csize = le32(data, pos + 4).toInt()
            if (csize < 8 || pos + csize > data.size) break
            if (ctype == 0x0102 && pos + 30 <= data.size) {
                val nameIdx = le32(data, pos + 20).toInt()
                val attrStart = le16(data, pos + 24)
                val attrSize = le16(data, pos + 26)
                val attrCount = le16(data, pos + 28)
                val elemName = strings.getOrNull(nameIdx)
                if (elemName == "manifest") {
                    var versionCode: Int? = null
                    var versionName: String? = null
                    for (a in 0 until attrCount) {
                        val ao = pos + 16 + attrStart + a * attrSize
                        if (ao + 20 > data.size) break
                        val attrNameIdx = le32(data, ao + 4).toInt()
                        val rawValIdx = le32(data, ao + 8).toInt()
                        val vtype = data[ao + 15].toInt() and 0xFF
                        val vdata = le32(data, ao + 16).toInt()
                        when (strings.getOrNull(attrNameIdx)) {
                            "versionCode" -> {
                                if (vtype == 0x10 || vtype == 0x11) {
                                    versionCode = vdata
                                }
                            }
                            "versionName" -> {
                                versionName = when {
                                    vtype == 0x03 && vdata in strings.indices -> strings[vdata]
                                    rawValIdx in strings.indices -> strings[rawValIdx]
                                    else -> null
                                }
                            }
                        }
                    }
                    return ParsedManifestVersion(versionCode, versionName)
                }
            }
            pos += csize
        }
        return null
    }

    suspend fun downloadApk(
        context: Context,
        release: GitHubReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val downloadUrl = release.apkDownloadUrl
            ?: return@withContext Result.failure(IllegalStateException("Не найдена прямая ссылка на APK"))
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
                useCaches = false
                defaultUseCaches = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                setRequestProperty("Cache-Control", "no-cache, no-store")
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
