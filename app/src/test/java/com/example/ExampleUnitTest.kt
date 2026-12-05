package com.example

import com.example.data.local.BrainSessionEntity
import com.example.data.local.LevelProgressEntity
import com.example.data.local.ProgressDao
import com.example.data.repository.BrainRepository
import com.example.domain.model.CognitiveDomain
import com.example.domain.model.GameType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeProgressDao : ProgressDao {
    private val progressFlow = MutableStateFlow<List<LevelProgressEntity>>(emptyList())
    private val sessionsFlow = MutableStateFlow<List<BrainSessionEntity>>(emptyList())

    override fun observeAllLevelProgress(): Flow<List<LevelProgressEntity>> = progressFlow

    override suspend fun getAllLevelProgressOnce(): List<LevelProgressEntity> = progressFlow.value

    override fun observeGameProgress(gameId: String): Flow<List<LevelProgressEntity>> =
        progressFlow.map { list -> list.filter { it.gameId == gameId }.sortedBy { it.level } }

    override suspend fun getLevelProgress(id: String): LevelProgressEntity? =
        progressFlow.value.firstOrNull { it.id == id }

    override suspend fun upsertLevelProgress(entity: LevelProgressEntity) {
        progressFlow.value = progressFlow.value.filterNot { it.id == entity.id } + entity
    }

    override suspend fun insertAllLevelProgress(entities: List<LevelProgressEntity>) {
        progressFlow.value = entities
    }

    override suspend fun insertSession(session: BrainSessionEntity) {
        sessionsFlow.value = listOf(session.copy(id = sessionsFlow.value.size + 1L)) + sessionsFlow.value
    }

    override suspend fun insertAllSessions(sessions: List<BrainSessionEntity>) {
        sessionsFlow.value = sessions
    }

    override fun observeRecentSessions(): Flow<List<BrainSessionEntity>> = sessionsFlow

    override suspend fun getAllSessionsOnce(): List<BrainSessionEntity> = sessionsFlow.value

    override suspend fun clearAllLevelProgress() {
        progressFlow.value = emptyList()
    }

    override suspend fun clearAllSessions() {
        sessionsFlow.value = emptyList()
    }
}

class ExampleUnitTest {
    @Test
    fun collection_has27GamesAcross5DomainsWith50LevelsEach() {
        assertEquals(27, GameType.entries.size)
        assertEquals(5, CognitiveDomain.entries.size)
        assertEquals(6, GameType.forDomain(CognitiveDomain.LOGIC).size)
        assertEquals(6, GameType.forDomain(CognitiveDomain.ATTENTION).size)
        assertEquals(5, GameType.forDomain(CognitiveDomain.MEMORY).size)
        assertEquals(5, GameType.forDomain(CognitiveDomain.SPEED).size)
        assertEquals(5, GameType.forDomain(CognitiveDomain.AGILITY).size)
        GameType.entries.forEach { game ->
            assertEquals(50, game.maxLevels)
        }
        assertEquals(3, GameType.PIPES.unlockOrder)
        assertEquals(8, GameType.PIPES.requiredStarsToUnlock)
        assertEquals(14, GameType.SHIKAKU.unlockOrder)
        assertEquals(125, GameType.SHIKAKU.requiredStarsToUnlock)
    }

    @Test
    fun profileUnlocking_startsWith2GamesAndUnlocksMoreGradually() = runBlocking {
        val repo = BrainRepository(FakeProgressDao())

        val initialProfile = repo.observeProfileProgress().first()
        assertEquals(1, initialProfile.profileLevel)
        assertEquals(2, initialProfile.unlockedGamesCount)
        assertEquals(27, initialProfile.totalGamesCount)
        assertEquals(GameType.PIPES, initialProfile.nextGameToUnlock)

        // Earn 3 stars -> still 2 games unlocked (slower pacing)
        repo.recordLevelResult(GameType.SUDOKU, level = 1, stars = 3, score = 950, durationMs = 15_000L)
        val afterOneLevel = repo.observeProfileProgress().first()
        assertEquals(2, afterOneLevel.unlockedGamesCount)

        // Reach 9 stars (>= 8 required for PIPES) -> unlocks 3rd game (PIPES) and raises Profile Level to 2
        repo.recordLevelResult(GameType.SUDOKU, level = 2, stars = 3, score = 940, durationMs = 16_000L)
        repo.recordLevelResult(GameType.SPEED_MATH, level = 1, stars = 3, score = 920, durationMs = 14_000L)
        val updatedProfile = repo.observeProfileProgress().first()
        assertEquals(2, updatedProfile.profileLevel)
        assertEquals(3, updatedProfile.unlockedGamesCount)
        assertEquals(GameType.PAIR_MATCH, updatedProfile.nextGameToUnlock)
    }

    @Test
    fun jsonExportAndImport_preservesProgress() = runBlocking {
        val repo1 = BrainRepository(FakeProgressDao())
        repo1.recordLevelResult(GameType.SPEED_MATH, level = 1, stars = 3, score = 880, durationMs = 12_000L)
        repo1.recordLevelResult(GameType.SPEED_MATH, level = 2, stars = 2, score = 720, durationMs = 18_000L)

        val exportedJson = repo1.exportProgressJson()
        assertTrue(exportedJson.contains("NeuroChallenge"))

        val repo2 = BrainRepository(FakeProgressDao())
        val importRes = repo2.importProgressJson(exportedJson)
        assertTrue(importRes.isSuccess)
        assertEquals(2, importRes.getOrNull())

        val levels = repo2.observeGameLevels(GameType.SPEED_MATH).first()
        assertEquals(3, levels[0].stars)
        assertEquals(2, levels[1].stars)
        assertTrue(levels[2].isUnlocked)
        assertFalse(levels[3].isUnlocked)
    }
}
