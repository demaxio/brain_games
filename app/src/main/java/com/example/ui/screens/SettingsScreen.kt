package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.GitHubUpdateChecker
import com.example.data.update.UpdateCheckResult
import com.example.ui.ApkDownloadState
import com.example.ui.AppUpdateUiState
import com.example.ui.HubUiState
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.StarGold

@Composable
fun SettingsScreen(
    hubState: HubUiState,
    updateState: AppUpdateUiState,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstall: (GitHubReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallReadyApk: () -> Unit,
    onExportJson: (onReady: (String) -> Unit) -> Unit,
    onImportJson: (json: String, onDone: (Result<Int>) -> Unit) -> Unit,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri != null && json != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Не удалось открыть файл для записи")
            }.onSuccess {
                isErrorStatus = false
                statusMessage = "Прогресс сохранён в файл .json"
            }.onFailure { err ->
                isErrorStatus = true
                statusMessage = "Ошибка экспорта: ${err.localizedMessage ?: "неизвестно"}"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Не удалось прочитать файл")
            }.onSuccess { content ->
                onImportJson(content) { res ->
                    res.onSuccess { count ->
                        isErrorStatus = false
                        statusMessage = "Загружено уровней из файла: $count"
                    }.onFailure { err ->
                        isErrorStatus = true
                        statusMessage = err.message ?: "Некорректный .json файл"
                    }
                }
            }.onFailure { err ->
                isErrorStatus = true
                statusMessage = "Ошибка чтения: ${err.localizedMessage ?: "неизвестно"}"
            }
        }
    }

    val profile = hubState.profileProgress

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Настройки и профиль",
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                softWrap = false
            )
        }

        // Profile Level Progress Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MilitaryTech,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Column {
                                Text(
                                    text = "Уровень профиля ${profile.profileLevel}",
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "Открыто игр: ${profile.unlockedGamesCount} из ${profile.totalGamesCount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Surface(
                            color = StarGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = StarGold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${profile.totalStars}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { profile.levelProgressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    )

                    val nextText = if (profile.nextGameToUnlock != null) {
                        val remaining = (profile.starsForNextUnlock - profile.totalStars).coerceAtLeast(1)
                        "До следующей новой игры: ещё $remaining ★"
                    } else {
                        "Все ${profile.totalGamesCount} игр открыты!"
                    }
                    AutoResizeText(
                        text = nextText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // GitHub App Updates Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AutoResizeText(
                            text = "Обновления игры",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Text(
                        text = "Проверка новых версий в публичном репозитории GitHub: ${GitHubUpdateChecker.REPO_OWNER}/${GitHubUpdateChecker.REPO_NAME}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    when (val res = updateState.lastCheckResult) {
                        is UpdateCheckResult.UpdateAvailable -> {
                            Surface(
                                color = NeuroEmerald.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AutoResizeText(
                                        text = "Доступна новая версия ${res.release.tagName}!",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeuroEmerald
                                    )
                                    if (res.release.notes.isNotBlank()) {
                                        Text(
                                            text = res.release.notes.take(180),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    when (val dl = updateState.downloadState) {
                                        is ApkDownloadState.Downloading -> {
                                            val pctText = dl.progress?.let { "${(it * 100).toInt()}%" } ?: ""
                                            val sizeText = buildString {
                                                append(GitHubUpdateChecker.formatBytesMb(dl.downloadedBytes))
                                                if (dl.totalBytes > 0L) {
                                                    append(" / ")
                                                    append(GitHubUpdateChecker.formatBytesMb(dl.totalBytes))
                                                }
                                                if (pctText.isNotEmpty()) {
                                                    append(" ($pctText)")
                                                }
                                            }
                                            AutoResizeText(
                                                text = "Загрузка APK: $sizeText",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (dl.progress != null) {
                                                LinearProgressIndicator(
                                                    progress = { dl.progress!! },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                )
                                            } else {
                                                LinearProgressIndicator(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = onCancelDownload,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("cancel_update_download_button"),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = CompactButtonPadding
                                            ) {
                                                AutoResizeText("Отменить загрузку")
                                            }
                                        }

                                        is ApkDownloadState.ReadyToInstall -> {
                                            if (dl.needsUnknownSourcesPermission) {
                                                Text(
                                                    text = "APK загружен. Разрешите установку из этого источника в настройках Android — после возврата установка продолжится.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Button(
                                                    onClick = onInstallReadyApk,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("grant_install_permission_button"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = CompactButtonPadding
                                                ) {
                                                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    AutoResizeText("Разрешить и установить")
                                                }
                                            } else {
                                                AutoResizeText(
                                                    text = "APK загружен и готов к установке",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = NeuroEmerald
                                                )
                                                Button(
                                                    onClick = onInstallReadyApk,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("install_ready_apk_button"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = CompactButtonPadding
                                                ) {
                                                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    AutoResizeText("Установить ${dl.release.tagName}")
                                                }
                                            }
                                        }

                                        is ApkDownloadState.Error -> {
                                            Text(
                                                text = "Ошибка загрузки: ${dl.message}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { onDownloadAndInstall(res.release) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("retry_update_download_button"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = CompactButtonPadding
                                                ) {
                                                    AutoResizeText("Повторить")
                                                }
                                                OutlinedButton(
                                                    onClick = { GitHubUpdateChecker.openReleaseInBrowser(context, res.release) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("open_update_release_button"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = CompactButtonPadding
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    AutoResizeText("GitHub")
                                                }
                                            }
                                        }

                                        ApkDownloadState.Idle -> {
                                            if (res.release.apkDownloadUrl != null) {
                                                val sizeSuffix = res.release.apkSizeBytes?.takeIf { it > 0L }?.let {
                                                    " (${GitHubUpdateChecker.formatBytesMb(it)})"
                                                }.orEmpty()
                                                Button(
                                                    onClick = { onDownloadAndInstall(res.release) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("download_install_update_button"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = CompactButtonPadding
                                                ) {
                                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    AutoResizeText("Скачать и установить$sizeSuffix")
                                                }
                                            } else {
                                                Button(
                                                    onClick = { GitHubUpdateChecker.openReleaseInBrowser(context, res.release) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("open_update_release_button"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = CompactButtonPadding
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    AutoResizeText("Открыть релиз на GitHub")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        is UpdateCheckResult.UpToDate -> {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AutoResizeText(
                                    text = "Установлена актуальная версия (v${res.currentVersion})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        is UpdateCheckResult.Error -> {
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Не удалось проверить обновления: ${res.message}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        null -> Unit
                    }

                    Button(
                        onClick = onCheckUpdates,
                        enabled = !updateState.isChecking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_updates_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        if (updateState.isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            AutoResizeText("Проверка...")
                        } else {
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            AutoResizeText("Проверить обновления")
                        }
                    }
                }
            }
        }

        // JSON Backup Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Резервная копия (.json)",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "Выгрузите весь прогресс, звёзды и историю тренировок в .json файл или загрузите сохранённую копию.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (statusMessage != null) {
                        Surface(
                            color = (if (isErrorStatus) MaterialTheme.colorScheme.error else NeuroEmerald).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusMessage!!,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isErrorStatus) MaterialTheme.colorScheme.error else NeuroEmerald,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                onExportJson { json ->
                                    pendingExportJson = json
                                    exportLauncher.launch("neuro_challenge_save.json")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("export_json_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = CompactButtonPadding
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            AutoResizeText("Выгрузить")
                        }

                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(arrayOf("application/json", "text/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("import_json_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = CompactButtonPadding
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            AutoResizeText("Загрузить")
                        }
                    }
                }
            }
        }

        // Reset Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AutoResizeText(
                        text = "Управление данными",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_reset_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        AutoResizeText("Сбросить весь прогресс")
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Сбросить прогресс?") },
            text = { Text("Все пройденные уровни, звёзды, открытые игры и обучение будут сброшены до начального состояния.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetProgress()
                        statusMessage = "Прогресс сброшен"
                        isErrorStatus = false
                        showResetConfirm = false
                    }
                ) {
                    Text("Сбросить", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Отмена", maxLines = 1, softWrap = false)
                }
            }
        )
    }
}
