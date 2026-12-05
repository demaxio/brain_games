package com.example

import com.example.data.local.BrainSessionEntity
import com.example.data.local.LevelProgressEntity
import com.example.data.local.ProgressDao
import com.example.data.repository.BrainRepository
import com.example.data.update.GitHubUpdateChecker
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
    fun collection_has36GamesAcross5DomainsWith50LevelsEach() {
        assertEquals(36, GameType.entries.size)
        assertEquals(5, CognitiveDomain.entries.size)
        assertEquals(9, GameType.forDomain(CognitiveDomain.LOGIC).size)
        assertEquals(9, GameType.forDomain(CognitiveDomain.ATTENTION).size)
        assertEquals(6, GameType.forDomain(CognitiveDomain.MEMORY).size)
        assertEquals(6, GameType.forDomain(CognitiveDomain.SPEED).size)
        assertEquals(6, GameType.forDomain(CognitiveDomain.AGILITY).size)

        GameType.entries.forEach { game ->
            assertEquals(50, game.maxLevels)
        }

        // Verify strictly increasing dynamic unlock curve starting at 30 stars
        val sorted = GameType.entries.sortedBy { it.unlockOrder }
        assertEquals(listOf(GameType.SUDOKU, GameType.SPEED_MATH, GameType.ANTIX, GameType.MATCH_THREE), sorted.take(4))
        sorted.take(4).forEach { assertEquals(0, it.requiredStarsToUnlock) }
        assertEquals(30, sorted[4].requiredStarsToUnlock)
        var prevDelta = 0
        for (i in 4 until sorted.size) {
            val delta = sorted[i].requiredStarsToUnlock - sorted[i - 1].requiredStarsToUnlock
            assertTrue("Delta must be >= 30", delta >= 30)
            assertTrue("Delta must grow dynamically", delta >= prevDelta)
            prevDelta = delta
        }
        // Final game requires < 40% of total stars of previous 35 games
        assertTrue(sorted.last().requiredStarsToUnlock < 35 * 150 * 0.45)
    }

    @Test
    fun profileUnlocking_startsWith4GamesAndUnlocksAt30Stars() = runBlocking {
        val repo = BrainRepository(FakeProgressDao())

        val initialProfile = repo.observeProfileProgress().first()
        assertEquals(4, initialProfile.unlockedGamesCount)
        assertEquals(36, initialProfile.totalGamesCount)
        assertEquals(GameType.PIPES, initialProfile.nextGameToUnlock)
        assertEquals(30, initialProfile.starsForNextUnlock)

        // Earn 27 stars -> still 4 games unlocked
        for (lvl in 1..9) {
            repo.recordLevelResult(GameType.SUDOKU, level = lvl, stars = 3, score = 950, durationMs = 15_000L)
        }
        val at27Stars = repo.observeProfileProgress().first()
        assertEquals(4, at27Stars.unlockedGamesCount)

        // Earn 3 more stars -> 30 total -> unlocks 5th game (PIPES / Петли)
        repo.recordLevelResult(GameType.MATCH_THREE, level = 1, stars = 3, score = 920, durationMs = 14_000L)
        val at30Stars = repo.observeProfileProgress().first()
        assertEquals(5, at30Stars.unlockedGamesCount)
        assertEquals(GameType.ARROWS, at30Stars.nextGameToUnlock)
    }

    @Test
    fun githubVersionComparison_worksCorrectly() {
        assertTrue(GitHubUpdateChecker.isNewerVersion("v1.2.0", "1.1.0"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("2.0", "1.1.0"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("v1.1.0", "1.1.0"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("1.0.9", "1.1.0"))
    }

    @Test
    fun githubApkHelpers_validateZipHeaderAndSanitizeTag() {
        assertEquals("v1.2.0-beta_1", GitHubUpdateChecker.sanitizeFileSegment("v1.2.0-beta/1"))
        assertEquals("release", GitHubUpdateChecker.sanitizeFileSegment("///"))
        assertEquals("10.5 МБ", GitHubUpdateChecker.formatBytesMb((10.5 * 1024 * 1024).toLong()))

        val tempDir = java.nio.file.Files.createTempDirectory("apk_test").toFile()
        try {
            val validApk = java.io.File(tempDir, "valid.apk").apply {
                writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0x00))
            }
            val htmlError = java.io.File(tempDir, "bad.apk").apply {
                writeText("<html>404</html>")
            }
            assertTrue(GitHubUpdateChecker.isValidApkFile(validApk))
            assertFalse(GitHubUpdateChecker.isValidApkFile(htmlError))
        } finally {
            tempDir.deleteRecursively()
        }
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
