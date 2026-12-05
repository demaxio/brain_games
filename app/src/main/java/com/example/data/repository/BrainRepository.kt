package com.example.data.repository

import com.example.data.local.BrainSessionEntity
import com.example.data.local.LevelProgressEntity
import com.example.data.local.ProgressDao
import com.example.domain.model.CognitiveDomain
import com.example.domain.model.DomainStats
import com.example.domain.model.GameLevelStats
import com.example.domain.model.GameSummary
import com.example.domain.model.GameType
import com.example.domain.model.ProfileProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.min

class BrainRepository(private val dao: ProgressDao) {

    val allProgress: Flow<List<LevelProgressEntity>> = dao.observeAllLevelProgress()
    val recentSessions: Flow<List<BrainSessionEntity>> = dao.observeRecentSessions()

    fun computeProfileProgress(totalStars: Int): ProfileProgress {
        val sortedByReq = GameType.entries.sortedBy { it.unlockOrder }
        val unlockedCount = sortedByReq.count { totalStars >= it.requiredStarsToUnlock }
        val nextLocked = sortedByReq.firstOrNull { totalStars < it.requiredStarsToUnlock }
        val profileLevel = (unlockedCount - 1).coerceAtLeast(1) + if (unlockedCount == GameType.entries.size) {
            (totalStars - sortedByReq.last().requiredStarsToUnlock) / 25
        } else 0

        val prevStars = sortedByReq.lastOrNull { totalStars >= it.requiredStarsToUnlock }?.requiredStarsToUnlock ?: 0
        val nextStars = nextLocked?.requiredStarsToUnlock
        val fraction = if (nextStars != null && nextStars > prevStars) {
            ((totalStars - prevStars).toFloat() / (nextStars - prevStars)).coerceIn(0f, 1f)
        } else {
            1f
        }

        return ProfileProgress(
            profileLevel = profileLevel,
            totalStars = totalStars,
            unlockedGamesCount = unlockedCount,
            totalGamesCount = GameType.entries.size,
            nextGameToUnlock = nextLocked,
            starsForNextUnlock = nextStars ?: totalStars,
            levelProgressFraction = fraction
        )
    }

    fun observeProfileProgress(): Flow<ProfileProgress> {
        return allProgress.map { all ->
            val totalStars = all.sumOf { it.stars }
            computeProfileProgress(totalStars)
        }
    }

    fun observeGameLevels(game: GameType): Flow<List<GameLevelStats>> {
        return dao.observeGameProgress(game.id).map { records ->
            val byLevel = records.associateBy { it.level }
            val maxCompleted = records.filter { it.stars > 0 }.maxOfOrNull { it.level } ?: 0
            val highestUnlocked = min(game.maxLevels, maxCompleted + 1)
            (1..game.maxLevels).map { lvl ->
                val rec = byLevel[lvl]
                GameLevelStats(
                    level = lvl,
                    isUnlocked = lvl <= highestUnlocked,
                    stars = rec?.stars ?: 0,
                    bestScore = rec?.bestScore ?: 0,
                    bestTimeMs = rec?.bestTimeMs ?: 0L
                )
            }
        }
    }

    fun observeGameSummaries(): Flow<List<GameSummary>> {
        return allProgress.map { all ->
            val totalStars = all.sumOf { it.stars }
            val grouped = all.groupBy { it.gameId }
            GameType.entries.sortedBy { it.unlockOrder }.map { game ->
                val records = grouped[game.id].orEmpty()
                val completed = records.count { it.stars > 0 }
                val maxCompleted = records.filter { it.stars > 0 }.maxOfOrNull { it.level } ?: 0
                GameSummary(
                    game = game,
                    isGameUnlocked = totalStars >= game.requiredStarsToUnlock,
                    highestUnlockedLevel = min(game.maxLevels, maxCompleted + 1),
                    completedLevels = completed,
                    earnedStars = records.sumOf { it.stars },
                    totalScore = records.sumOf { it.bestScore }
                )
            }
        }
    }

    fun observeDomainStats(): Flow<List<DomainStats>> {
        return allProgress.map { all ->
            val totalStars = all.sumOf { it.stars }
            val grouped = all.groupBy { it.gameId }
            CognitiveDomain.entries.map { domain ->
                val games = GameType.forDomain(domain)
                val unlockedInDomain = games.count { totalStars >= it.requiredStarsToUnlock }
                val records = games.flatMap { grouped[it.id].orEmpty() }
                val completed = records.count { it.stars > 0 }
                val earnedStars = records.sumOf { it.stars }
                val totalLevels = games.sumOf { it.maxLevels }
                val maxStars = totalLevels * 3
                val ratio = if (maxStars > 0) earnedStars.toFloat() / maxStars else 0f
                val bonus = min(250, records.sumOf { it.bestScore } / 350)
                val indexScore = (ratio * 750f).toInt() + if (completed > 0) (100 + bonus).coerceAtMost(250) else 0
                DomainStats(
                    domain = domain,
                    indexScore = indexScore.coerceIn(0, 1000),
                    completedLevels = completed,
                    totalLevels = totalLevels,
                    earnedStars = earnedStars,
                    maxStars = maxStars,
                    unlockedGamesCount = unlockedInDomain,
                    totalGamesCount = games.size
                )
            }
        }
    }

    suspend fun recordLevelResult(
        game: GameType,
        level: Int,
        stars: Int,
        score: Int,
        durationMs: Long
    ) {
        val clampedStars = stars.coerceIn(0, 3)
        val id = "${game.id}_$level"
        val now = System.currentTimeMillis()
        dao.insertSession(
            BrainSessionEntity(
                gameId = game.id,
                domainId = game.domain.id,
                level = level,
                score = score,
                stars = clampedStars,
                durationMs = durationMs,
                playedAt = now
            )
        )
        if (clampedStars > 0) {
            val existing = dao.getLevelProgress(id)
            val updated = LevelProgressEntity(
                id = id,
                gameId = game.id,
                level = level,
                stars = maxOf(existing?.stars ?: 0, clampedStars),
                bestScore = maxOf(existing?.bestScore ?: 0, score),
                bestTimeMs = when {
                    existing == null || existing.bestTimeMs == 0L -> durationMs
                    durationMs in 1 until existing.bestTimeMs -> durationMs
                    else -> existing.bestTimeMs
                },
                completedAt = now
            )
            dao.upsertLevelProgress(updated)
        }
    }

    suspend fun exportProgressJson(): String {
        val levels = dao.getAllLevelProgressOnce()
        val sessions = dao.getAllSessionsOnce()
        val now = System.currentTimeMillis()
        val totalStars = levels.sumOf { it.stars }
        return buildString {
            append("{\n")
            append("  \"app\": \"NeuroChallenge\",\n")
            append("  \"version\": 1,\n")
            append("  \"exportedAt\": ").append(now).append(",\n")
            append("  \"totalStars\": ").append(totalStars).append(",\n")
            append("  \"levelProgress\": [\n")
            levels.forEachIndexed { idx, item ->
                append("    {")
                append("\"id\": ").append(SimpleJson.escape(item.id)).append(", ")
                append("\"gameId\": ").append(SimpleJson.escape(item.gameId)).append(", ")
                append("\"level\": ").append(item.level).append(", ")
                append("\"stars\": ").append(item.stars).append(", ")
                append("\"bestScore\": ").append(item.bestScore).append(", ")
                append("\"bestTimeMs\": ").append(item.bestTimeMs).append(", ")
                append("\"completedAt\": ").append(item.completedAt)
                append("}")
                if (idx < levels.lastIndex) append(",")
                append("\n")
            }
            append("  ],\n")
            append("  \"sessions\": [\n")
            sessions.forEachIndexed { idx, s ->
                append("    {")
                append("\"gameId\": ").append(SimpleJson.escape(s.gameId)).append(", ")
                append("\"domainId\": ").append(SimpleJson.escape(s.domainId)).append(", ")
                append("\"level\": ").append(s.level).append(", ")
                append("\"score\": ").append(s.score).append(", ")
                append("\"stars\": ").append(s.stars).append(", ")
                append("\"durationMs\": ").append(s.durationMs).append(", ")
                append("\"playedAt\": ").append(s.playedAt)
                append("}")
                if (idx < sessions.lastIndex) append(",")
                append("\n")
            }
            append("  ]\n")
            append("}")
        }
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun importProgressJson(jsonString: String): Result<Int> {
        return runCatching {
            val root = SimpleJson.parseObject(jsonString)
            if (root["app"] as? String != "NeuroChallenge") {
                throw IllegalArgumentException("Неверный формат файла сохранения")
            }
            val levelArr = root["levelProgress"] as? List<*> ?: emptyList<Any?>()
            val importedLevels = mutableListOf<LevelProgressEntity>()
            for (raw in levelArr) {
                val obj = raw as? Map<String, Any?> ?: continue
                val gameId = obj["gameId"] as? String ?: continue
                val level = ((obj["level"] as? Number)?.toInt() ?: 1).coerceIn(1, 50)
                val stars = ((obj["stars"] as? Number)?.toInt() ?: 0).coerceIn(0, 3)
                importedLevels.add(
                    LevelProgressEntity(
                        id = "${gameId}_$level",
                        gameId = gameId,
                        level = level,
                        stars = stars,
                        bestScore = (obj["bestScore"] as? Number)?.toInt() ?: 0,
                        bestTimeMs = (obj["bestTimeMs"] as? Number)?.toLong() ?: 0L,
                        completedAt = (obj["completedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                    )
                )
            }

            val sessionArr = root["sessions"] as? List<*> ?: emptyList<Any?>()
            val importedSessions = mutableListOf<BrainSessionEntity>()
            for (raw in sessionArr) {
                val obj = raw as? Map<String, Any?> ?: continue
                val gameId = obj["gameId"] as? String ?: continue
                importedSessions.add(
                    BrainSessionEntity(
                        gameId = gameId,
                        domainId = obj["domainId"] as? String ?: "logic",
                        level = (obj["level"] as? Number)?.toInt() ?: 1,
                        score = (obj["score"] as? Number)?.toInt() ?: 0,
                        stars = ((obj["stars"] as? Number)?.toInt() ?: 0).coerceIn(0, 3),
                        durationMs = (obj["durationMs"] as? Number)?.toLong() ?: 0L,
                        playedAt = (obj["playedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                    )
                )
            }

            dao.clearAllLevelProgress()
            dao.clearAllSessions()
            if (importedLevels.isNotEmpty()) dao.insertAllLevelProgress(importedLevels)
            if (importedSessions.isNotEmpty()) dao.insertAllSessions(importedSessions)
            importedLevels.size
        }
    }

    suspend fun resetAllProgress() {
        dao.clearAllLevelProgress()
        dao.clearAllSessions()
    }
}
