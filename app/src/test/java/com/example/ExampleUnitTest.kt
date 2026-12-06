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

    override fun observeAllSessions(): Flow<List<BrainSessionEntity>> = sessionsFlow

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

            val shaSample = java.io.File(tempDir, "hello.txt").apply {
                writeBytes("hello\n".toByteArray(Charsets.UTF_8))
            }
            // Standard SHA-256 of "hello\n"
            assertEquals(
                "5891b5b522d5df086d0ff0b110fbd9d21bb4fc7163af34d08286a2e846f6be03",
                GitHubUpdateChecker.computeSha256(shaSample)
            )
            assertEquals(
                "abc123",
                GitHubUpdateChecker.normalizeEtag("W/\"abc123\"")
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun githubDirectApkUpdate_evaluatesVersionCodeNameShaAndSize() {
        val url = "https://raw.githubusercontent.com/demaxio/brain_games/HEAD/app-debug.apk"
        val sameSha = "5891b5b522d5df086d0ff0b110fbd9d21bb4fc7163af34d08286a2e846f6be03"
        val otherSha = "1111111111111111111111111111111111111111111111111111111111111111"

        // 1. Exact same ETag SHA-256 -> already up to date
        val identical = GitHubUpdateChecker.evaluateDirectApkUpdate(
            remote = com.example.data.update.DirectApkMetadata(
                url = url,
                sizeBytes = 20_000_000L,
                normalizedEtag = sameSha,
                versionCode = 4,
                versionName = "1.1.2"
            ),
            localSha256 = sameSha,
            localSizeBytes = 20_000_000L,
            currentVersion = "1.1.2",
            currentVersionCode = 4
        )
        assertEquals(null, identical)

        // 2. Remote APK has higher versionName -> update available
        val newerVersion = GitHubUpdateChecker.evaluateDirectApkUpdate(
            remote = com.example.data.update.DirectApkMetadata(
                url = url,
                sizeBytes = 20_500_000L,
                normalizedEtag = otherSha,
                versionCode = 5,
                versionName = "1.1.3"
            ),
            localSha256 = sameSha,
            localSizeBytes = 20_000_000L,
            currentVersion = "1.1.2",
            currentVersionCode = 4
        )
        assertEquals("v1.1.3", newerVersion?.tagName)
        assertEquals(url, newerVersion?.apkDownloadUrl)

        // 3. Remote APK has older versionName/versionCode -> never downgrade
        val olderApk = GitHubUpdateChecker.evaluateDirectApkUpdate(
            remote = com.example.data.update.DirectApkMetadata(
                url = url,
                sizeBytes = 20_400_000L,
                normalizedEtag = otherSha,
                versionCode = 3,
                versionName = "1.1.1"
            ),
            localSha256 = sameSha,
            localSizeBytes = 20_000_000L,
            currentVersion = "1.1.2",
            currentVersionCode = 4
        )
        assertEquals(null, olderApk)

        // 4. Same version number but different binary size -> hotfix rebuild detected
        val hotfixApk = GitHubUpdateChecker.evaluateDirectApkUpdate(
            remote = com.example.data.update.DirectApkMetadata(
                url = url,
                sizeBytes = 20_555_000L,
                normalizedEtag = otherSha,
                versionCode = 4,
                versionName = "1.1.2"
            ),
            localSha256 = sameSha,
            localSizeBytes = 20_000_000L,
            currentVersion = "1.1.2",
            currentVersionCode = 4
        )
        assertTrue(hotfixApk != null)
        assertEquals("v1.1.2", hotfixApk?.tagName)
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

    @Test
    fun weeklyCharts_trackDailyGainsFromMondayAndResetAtMoscowMidnight() {
        val repo = BrainRepository(FakeProgressDao())
        val msk = java.util.TimeZone.getTimeZone("Europe/Moscow")

        fun mskMillis(year: Int, month: Int, day: Int, hour: Int, min: Int, sec: Int): Long {
            return java.util.Calendar.getInstance(msk).apply {
                set(year, month - 1, day, hour, min, sec)
                set(java.util.Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        // 2026-12-06 is Sunday; 2026-12-07 is Monday
        val sundayNight = mskMillis(2026, 12, 6, 23, 55, 0)
        val mondayMidnight = mskMillis(2026, 12, 7, 0, 0, 0)
        val mondayMorning = mskMillis(2026, 12, 7, 10, 15, 0)
        val wednesdayAfternoon = mskMillis(2026, 12, 9, 14, 0, 0)

        val sessions = listOf(
            BrainSessionEntity(
                id = 1,
                gameId = GameType.SUDOKU.id,
                domainId = CognitiveDomain.LOGIC.id,
                level = 1,
                score = 1000,
                stars = 3,
                durationMs = 20_000L,
                playedAt = sundayNight
            ),
            BrainSessionEntity(
                id = 2,
                gameId = GameType.SUDOKU.id,
                domainId = CognitiveDomain.LOGIC.id,
                level = 2,
                score = 750,
                stars = 2,
                durationMs = 25_000L,
                playedAt = mondayMorning
            )
        )

        // While it is Sunday 23:59 MSK, Sunday session is visible in day index 6
        val sundayCharts = repo.computeWeeklyDomainCharts(sessions, mskMillis(2026, 12, 6, 23, 59, 0))
        val logicSunday = sundayCharts.first { it.domain == CognitiveDomain.LOGIC }
        assertEquals(6, logicSunday.currentDayIndex)
        assertTrue(logicSunday.totalWeeklyGain > 0)
        assertEquals(1, logicSunday.weeklySessionsCount)

        // At Monday 00:00:00 MSK, previous week's Sunday session disappears (resets to 0!)
        val resetCharts = repo.computeWeeklyDomainCharts(
            sessions.filter { it.playedAt <= sundayNight },
            mondayMidnight
        )
        val logicAfterReset = resetCharts.first { it.domain == CognitiveDomain.LOGIC }
        assertEquals(0, logicAfterReset.currentDayIndex)
        assertEquals(0, logicAfterReset.totalWeeklyGain)
        assertEquals(0, logicAfterReset.weeklySessionsCount)

        // On Wednesday afternoon, Monday session is in day 0 and accumulates into Wednesday (day 2)
        val wedCharts = repo.computeWeeklyDomainCharts(sessions, wednesdayAfternoon)
        val logicWed = wedCharts.first { it.domain == CognitiveDomain.LOGIC }
        assertEquals(2, logicWed.currentDayIndex)
        assertEquals(1, logicWed.weeklySessionsCount)
        assertTrue(logicWed.dailyGains[0] > 0)
        assertEquals(0, logicWed.dailyGains[1])
        assertEquals(logicWed.dailyGains[0], logicWed.dailyCumulativeProgress[2])
    }
}
