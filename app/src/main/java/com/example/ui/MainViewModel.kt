package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BrainSessionEntity
import com.example.data.repository.BrainRepository
import com.example.domain.model.CognitiveDomain
import com.example.domain.model.DomainStats
import com.example.domain.model.GameLevelStats
import com.example.domain.model.GameSummary
import com.example.domain.model.GameType
import com.example.domain.model.ProfileProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HubUiState(
    val domainStats: List<DomainStats> = emptyList(),
    val gameSummaries: List<GameSummary> = emptyList(),
    val recentSessions: List<BrainSessionEntity> = emptyList(),
    val profileProgress: ProfileProgress = ProfileProgress(
        profileLevel = 1,
        totalStars = 0,
        unlockedGamesCount = 2,
        totalGamesCount = GameType.entries.size,
        nextGameToUnlock = GameType.PAIR_MATCH,
        starsForNextUnlock = 3,
        levelProgressFraction = 0f
    ),
    val totalStars: Int = 0,
    val totalCompletedLevels: Int = 0,
    val overallBrainIndex: Int = 0
)

class MainViewModel(private val repository: BrainRepository) : ViewModel() {

    val hubState: StateFlow<HubUiState> = combine(
        repository.observeDomainStats(),
        repository.observeGameSummaries(),
        repository.recentSessions,
        repository.observeProfileProgress()
    ) { domains, games, sessions, profile ->
        val totalStars = profile.totalStars
        val totalCompleted = domains.sumOf { it.completedLevels }
        val avgIndex = if (domains.isNotEmpty()) domains.sumOf { it.indexScore } / domains.size else 0
        HubUiState(
            domainStats = domains,
            gameSummaries = games,
            recentSessions = sessions,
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
                    totalLevels = count * 50,
                    earnedStars = 0,
                    maxStars = count * 150,
                    unlockedGamesCount = GameType.forDomain(dom).count { it.requiredStarsToUnlock == 0 },
                    totalGamesCount = count
                )
            },
            gameSummaries = GameType.entries.sortedBy { it.unlockOrder }.map {
                GameSummary(it, it.requiredStarsToUnlock == 0, 1, 0, 0, 0)
            }
        )
    )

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
