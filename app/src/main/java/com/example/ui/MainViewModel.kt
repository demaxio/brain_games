package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BrainSessionEntity
import com.example.data.repository.BrainRepository
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.GitHubUpdateChecker
import com.example.data.update.UpdateCheckResult
import com.example.domain.model.BlitzDailyLeaderboardRow
import com.example.domain.model.CognitiveDomain
import com.example.domain.model.DailyTrainingStatus
import com.example.domain.model.DomainStats
import com.example.domain.model.GameLevelStats
import com.example.domain.model.GameSummary
import com.example.domain.model.GameType
import com.example.domain.model.ProfileProgress
import com.example.domain.model.WeeklyDomainChartData
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class HubUiState(
    val domainStats: List<DomainStats> = emptyList(),
    val gameSummaries: List<GameSummary> = emptyList(),
    val recentSessions: List<BrainSessionEntity> = emptyList(),
    val weeklyDomainCharts: List<WeeklyDomainChartData> = emptyList(),
    val blitzLeaderboard: List<BlitzDailyLeaderboardRow> = emptyList(),
    val dailyTrainingStatus: DailyTrainingStatus = DailyTrainingStatus(
        todayDateKey = "",
        completedToday = false,
        currentStreak = 0,
        totalCompletedDays = 0,
        todayScore = 0,
        todayStageGames = listOf(GameType.SUDOKU, GameType.MATCH_THREE, GameType.SPEED_MATH, GameType.ANTIX)
    ),
    val profileProgress: ProfileProgress = ProfileProgress(
        profileLevel = 1,
        totalStars = 0,
        unlockedGamesCount = 4,
        totalGamesCount = GameType.entries.size,
        nextGameToUnlock = GameType.PIPES,
        starsForNextUnlock = 30,
        levelProgressFraction = 0f
    ),
    val totalStars: Int = 0,
    val totalCompletedLevels: Int = 0,
    val overallBrainIndex: Int = 0
)

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val release: GitHubReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkDownloadState {
        val progress: Float?
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else null
    }

    data class ReadyToInstall(
        val release: GitHubReleaseInfo,
        val apkPath: String,
        val needsUnknownSourcesPermission: Boolean
    ) : ApkDownloadState

    data class Error(
        val release: GitHubReleaseInfo,
        val message: String
    ) : ApkDownloadState
}

data class AppUpdateUiState(
    val isChecking: Boolean = false,
    val startupDialogRelease: GitHubReleaseInfo? = null,
    val lastCheckResult: UpdateCheckResult? = null,
    val downloadState: ApkDownloadState = ApkDownloadState.Idle
)

class MainViewModel(private val repository: BrainRepository) : ViewModel() {

    private val _updateState = MutableStateFlow(AppUpdateUiState())
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()
    private val moscowClockMillis = MutableStateFlow(System.currentTimeMillis())
    private var downloadJob: Job? = null
    private var hasCheckedOnLaunch = false

    init {
        watchMoscowMondayReset()
    }

    private fun watchMoscowMondayReset() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                moscowClockMillis.value = now
                val nextMonday = repository.moscowWeekWindow(now).nextMondayStartMillis
                // Check at least once a minute or right after Monday 00:00 MSK boundary
                val waitMs = (nextMonday - now + 150L).coerceIn(1_000L, 60_000L)
                delay(waitMs)
            }
        }
    }

    private val coreStatsFlow = combine(
        repository.observeDomainStats(),
        repository.observeGameSummaries(),
        repository.recentSessions,
        repository.observeWeeklyDomainCharts(moscowClockMillis),
        repository.observeProfileProgress()
    ) { domains, games, sessions, weeklyCharts, profile ->
        listOf(domains, games, sessions, weeklyCharts, profile)
    }

    @Suppress("UNCHECKED_CAST")
    val hubState: StateFlow<HubUiState> = combine(
        coreStatsFlow,
        repository.observeBlitzDailyLeaderboard(moscowClockMillis),
        repository.observeDailyTrainingStatus(moscowClockMillis)
    ) { core, blitzRows, dailyStatus ->
        val domains = core[0] as List<DomainStats>
        val games = core[1] as List<GameSummary>
        val sessions = core[2] as List<BrainSessionEntity>
        val weeklyCharts = core[3] as List<WeeklyDomainChartData>
        val profile = core[4] as ProfileProgress
        val totalStars = profile.totalStars
        val totalCompleted = domains.sumOf { it.completedLevels }
        val avgIndex = if (domains.isNotEmpty()) domains.sumOf { it.indexScore } / domains.size else 0
        HubUiState(
            domainStats = domains,
            gameSummaries = games,
            recentSessions = sessions,
            weeklyDomainCharts = weeklyCharts,
            blitzLeaderboard = blitzRows,
            dailyTrainingStatus = dailyStatus,
            profileProgress = profile,
            totalStars = totalStars,
            totalCompletedLevels = totalCompleted,
            overallBrainIndex = avgIndex
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HubUiState(
            domainStats = CognitiveDomain.entries.map { dom ->
                val count = GameType.forDomain(dom).size
                DomainStats(
                    domain = dom,
                    indexScore = 0,
                    completedLevels = 0,
                    totalLevels = count * 80,
                    earnedStars = 0,
                    maxStars = count * 240,
                    unlockedGamesCount = GameType.forDomain(dom).count { it.requiredStarsToUnlock == 0 },
                    totalGamesCount = count
                )
            },
            gameSummaries = GameType.entries.sortedBy { it.unlockOrder }.map {
                GameSummary(it, it.requiredStarsToUnlock == 0, 1, 0, 0, 0)
            },
            weeklyDomainCharts = repository.computeWeeklyDomainCharts(emptyList()),
            dailyTrainingStatus = repository.computeDailyTrainingStatus(emptyList(), 0)
        )
    )

    fun checkForUpdatesSilentlyOnLaunch(context: Context) {
        if (hasCheckedOnLaunch) return
        hasCheckedOnLaunch = true
        val appContext = context.applicationContext
        viewModelScope.launch {
            val result = GitHubUpdateChecker.checkForUpdate(context = appContext)
            if (result is UpdateCheckResult.UpdateAvailable) {
                _updateState.update {
                    it.copy(
                        startupDialogRelease = result.release,
                        lastCheckResult = result
                    )
                }
            }
        }
    }

    fun checkForUpdatesManually(context: Context) {
        if (_updateState.value.isChecking) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            _updateState.update { it.copy(isChecking = true) }
            val result = GitHubUpdateChecker.checkForUpdate(context = appContext)
            _updateState.update {
                it.copy(
                    isChecking = false,
                    lastCheckResult = result
                )
            }
        }
    }

    fun downloadAndInstallUpdate(context: Context, release: GitHubReleaseInfo) {
        val appContext = context.applicationContext
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _updateState.update {
                it.copy(
                    downloadState = ApkDownloadState.Downloading(
                        release = release,
                        downloadedBytes = 0L,
                        totalBytes = release.apkSizeBytes ?: -1L
                    )
                )
            }

            val result = GitHubUpdateChecker.downloadApk(
                context = appContext,
                release = release
            ) { downloaded, total ->
                _updateState.update { state ->
                    if (state.downloadState is ApkDownloadState.Downloading) {
                        state.copy(
                            downloadState = ApkDownloadState.Downloading(
                                release = release,
                                downloadedBytes = downloaded,
                                totalBytes = total
                            )
                        )
                    } else {
                        state
                    }
                }
            }

            result.onSuccess { apkFile ->
                val canInstall = GitHubUpdateChecker.canInstallPackages(appContext)
                if (canInstall) {
                    val installRes = GitHubUpdateChecker.installDownloadedApk(appContext, apkFile)
                    installRes.onSuccess {
                        _updateState.update {
                            it.copy(
                                startupDialogRelease = null,
                                downloadState = ApkDownloadState.ReadyToInstall(
                                    release = release,
                                    apkPath = apkFile.absolutePath,
                                    needsUnknownSourcesPermission = false
                                )
                            )
                        }
                    }.onFailure { err ->
                        _updateState.update {
                            it.copy(
                                downloadState = ApkDownloadState.Error(
                                    release = release,
                                    message = err.localizedMessage ?: "Не удалось открыть установщик APK"
                                )
                            )
                        }
                    }
                } else {
                    _updateState.update {
                        it.copy(
                            downloadState = ApkDownloadState.ReadyToInstall(
                                release = release,
                                apkPath = apkFile.absolutePath,
                                needsUnknownSourcesPermission = true
                            )
                        )
                    }
                }
            }.onFailure { err ->
                _updateState.update {
                    it.copy(
                        downloadState = ApkDownloadState.Error(
                            release = release,
                            message = err.localizedMessage ?: "Ошибка загрузки APK"
                        )
                    )
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _updateState.update { it.copy(downloadState = ApkDownloadState.Idle) }
    }

    fun installReadyApk(context: Context) {
        val appContext = context.applicationContext
        val ready = _updateState.value.downloadState as? ApkDownloadState.ReadyToInstall ?: return
        val apkFile = File(ready.apkPath)
        if (!apkFile.exists()) {
            downloadAndInstallUpdate(appContext, ready.release)
            return
        }
        if (!GitHubUpdateChecker.canInstallPackages(appContext)) {
            _updateState.update {
                it.copy(downloadState = ready.copy(needsUnknownSourcesPermission = true))
            }
            GitHubUpdateChecker.openUnknownSourcesSettings(appContext)
            return
        }
        val installRes = GitHubUpdateChecker.installDownloadedApk(appContext, apkFile)
        installRes.onSuccess {
            _updateState.update {
                it.copy(
                    startupDialogRelease = null,
                    downloadState = ready.copy(needsUnknownSourcesPermission = false)
                )
            }
        }.onFailure { err ->
            _updateState.update {
                it.copy(
                    downloadState = ApkDownloadState.Error(
                        release = ready.release,
                        message = err.localizedMessage ?: "Не удалось запустить установку"
                    )
                )
            }
        }
    }

    fun onAppResumed(context: Context) {
        moscowClockMillis.value = System.currentTimeMillis()
        val appContext = context.applicationContext
        val ready = _updateState.value.downloadState as? ApkDownloadState.ReadyToInstall ?: return
        if (ready.needsUnknownSourcesPermission && GitHubUpdateChecker.canInstallPackages(appContext)) {
            installReadyApk(appContext)
        }
    }

    fun dismissStartupUpdateDialog() {
        if (_updateState.value.downloadState is ApkDownloadState.Downloading) {
            cancelUpdateDownload()
        }
        _updateState.update { it.copy(startupDialogRelease = null) }
    }

    fun observeLevelsForGame(game: GameType): Flow<List<GameLevelStats>> =
        repository.observeGameLevels(game)

    fun saveGameResult(
        game: GameType,
        level: Int,
        stars: Int,
        score: Int,
        durationMs: Long
    ) {
        viewModelScope.launch {
            repository.recordLevelResult(
                game = game,
                level = level,
                stars = stars,
                score = score,
                durationMs = durationMs
            )
        }
    }

    fun saveBlitzResult(
        score: Int,
        roundsSurvived: Int,
        bestCombo: Int,
        durationMs: Long
    ) {
        viewModelScope.launch {
            repository.recordBlitzRun(
                score = score,
                roundsSurvived = roundsSurvived,
                bestCombo = bestCombo,
                durationMs = durationMs
            )
        }
    }

    fun saveDailyTrainingResult(
        stagesCompleted: Int,
        totalScore: Int,
        starsEarned: Int,
        durationMs: Long
    ) {
        viewModelScope.launch {
            repository.recordDailyTrainingCompletion(
                stagesCompleted = stagesCompleted,
                totalScore = totalScore,
                starsEarned = starsEarned,
                durationMs = durationMs
            )
        }
    }

    fun exportProgressJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportProgressJson()
            onReady(json)
        }
    }

    fun importProgressJson(json: String, onDone: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val res = repository.importProgressJson(json)
            onDone(res)
        }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            repository.resetAllProgress()
        }
    }

    class Factory(private val repository: BrainRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
