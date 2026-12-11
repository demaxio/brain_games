package com.example.data.repository

import com.example.data.local.BlitzRecordEntity
import com.example.data.local.BrainSessionEntity
import com.example.data.local.DailyTrainingEntity
import com.example.data.local.LevelProgressEntity
import com.example.data.local.ProgressDao
import com.example.domain.model.BlitzDailyLeaderboardRow
import com.example.domain.model.CognitiveDomain
import com.example.domain.model.DailyTrainingStatus
import com.example.domain.model.DomainStats
import com.example.domain.model.GameLevelStats
import com.example.domain.model.GameSummary
import com.example.domain.model.GameType
import com.example.domain.model.ProfileProgress
import com.example.domain.model.WeeklyDomainChartData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.min
import kotlin.random.Random

data class MoscowWeekWindow(
    val weekStartMillis: Long,
    val nextMondayStartMillis: Long,
    val currentDayIndex: Int
)

class BrainRepository(private val dao: ProgressDao) {

    val allProgress: Flow<List<LevelProgressEntity>> = dao.observeAllLevelProgress()
    val recentSessions: Flow<List<BrainSessionEntity>> = dao.observeRecentSessions()
    val allSessions: Flow<List<BrainSessionEntity>> = dao.observeAllSessions()
    val allBlitzRecords: Flow<List<BlitzRecordEntity>> = dao.observeAllBlitzRecords()
    val allDailyTrainings: Flow<List<DailyTrainingEntity>> = dao.observeAllDailyTrainings()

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

    fun moscowDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        val mskTz = TimeZone.getTimeZone("Europe/Moscow")
        val cal = Calendar.getInstance(mskTz).apply { timeInMillis = nowMillis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    private fun previousDateKey(dateKey: String): String {
        val parts = dateKey.split('-')
        if (parts.size != 3) return dateKey
        val y = parts[0].toIntOrNull() ?: return dateKey
        val m = (parts[1].toIntOrNull() ?: return dateKey) - 1
        val d = parts[2].toIntOrNull() ?: return dateKey
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Moscow")).apply {
            set(y, m, d, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, -1)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    internal fun formatDisplayDate(dateKey: String): String {
        val parts = dateKey.split('-')
        return if (parts.size == 3) "${parts[2]}.${parts[1]}.${parts[0]}" else dateKey
    }

    fun moscowWeekWindow(nowMillis: Long = System.currentTimeMillis()): MoscowWeekWindow {
        val mskTz = TimeZone.getTimeZone("Europe/Moscow")
        val cal = Calendar.getInstance(mskTz).apply {
            timeInMillis = nowMillis
            firstDayOfWeek = Calendar.MONDAY
        }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val dayIndex = if (dow == Calendar.SUNDAY) 6 else (dow - Calendar.MONDAY).coerceIn(0, 6)
        cal.add(Calendar.DAY_OF_MONTH, -dayIndex)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val weekStart = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 7)
        val nextMonday = cal.timeInMillis
        return MoscowWeekWindow(
            weekStartMillis = weekStart,
            nextMondayStartMillis = nextMonday,
            currentDayIndex = dayIndex
        )
    }

    fun computeWeeklyDomainCharts(
        sessions: List<BrainSessionEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<WeeklyDomainChartData> {
        val window = moscowWeekWindow(nowMillis)
        val mskTz = TimeZone.getTimeZone("Europe/Moscow")
        val dayCal = Calendar.getInstance(mskTz).apply { firstDayOfWeek = Calendar.MONDAY }

        val weekSessions = sessions.filter {
            it.playedAt in window.weekStartMillis until window.nextMondayStartMillis
        }

        return CognitiveDomain.entries.map { domain ->
            val dailyGains = IntArray(7)
            var count = 0
            weekSessions.forEach { s ->
                if (s.domainId == domain.id) {
                    dayCal.timeInMillis = s.playedAt
                    val dow = dayCal.get(Calendar.DAY_OF_WEEK)
                    val idx = if (dow == Calendar.SUNDAY) 6 else (dow - Calendar.MONDAY).coerceIn(0, 6)
                    val gain = if (s.stars > 0) {
                        (s.score / 25).coerceAtLeast(10) + s.stars * 12
                    } else {
                        (s.score / 60).coerceAtLeast(2)
                    }
                    dailyGains[idx] += gain
                    count++
                }
            }
            val cumulative = IntArray(7)
            var running = 0
            for (d in 0..6) {
                running += dailyGains[d]
                cumulative[d] = running
            }
            WeeklyDomainChartData(
                domain = domain,
                dailyCumulativeProgress = cumulative.toList(),
                dailyGains = dailyGains.toList(),
                totalWeeklyGain = running,
                weeklySessionsCount = count,
                currentDayIndex = window.currentDayIndex
            )
        }
    }

    fun observeWeeklyDomainCharts(clockMillisFlow: Flow<Long>): Flow<List<WeeklyDomainChartData>> {
        return combine(allSessions, clockMillisFlow) { sessions, nowMillis ->
            computeWeeklyDomainCharts(sessions, nowMillis)
        }
    }

    fun computeBlitzDailyLeaderboard(
        records: List<BlitzRecordEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<BlitzDailyLeaderboardRow> {
        if (records.isEmpty()) return emptyList()
        val todayKey = moscowDateKey(nowMillis)
        val grouped = records.groupBy { it.dateKey }
        val overallBest = records.maxOfOrNull { it.score } ?: 0
        return grouped.entries.map { (dateKey, dayRuns) ->
            val bestRun = dayRuns.maxWithOrNull(
                compareBy<BlitzRecordEntity> { it.score }.thenBy { it.roundsSurvived }
            )
            val bestScore = bestRun?.score ?: 0
            BlitzDailyLeaderboardRow(
                dateKey = dateKey,
                displayDate = formatDisplayDate(dateKey),
                attemptsCount = dayRuns.size,
                bestScore = bestScore,
                bestRounds = dayRuns.maxOfOrNull { it.roundsSurvived } ?: 0,
                bestCombo = dayRuns.maxOfOrNull { it.bestCombo } ?: 0,
                isToday = dateKey == todayKey,
                isOverallRecord = bestScore == overallBest && overallBest > 0
            )
        }.sortedWith(
            compareByDescending<BlitzDailyLeaderboardRow> { it.bestScore }
                .thenByDescending { it.bestRounds }
                .thenByDescending { it.dateKey }
        )
    }

    fun observeBlitzDailyLeaderboard(clockMillisFlow: Flow<Long>): Flow<List<BlitzDailyLeaderboardRow>> {
        return combine(allBlitzRecords, clockMillisFlow) { records, nowMillis ->
            computeBlitzDailyLeaderboard(records, nowMillis)
        }
    }

    fun computeDailyTrainingStatus(
        records: List<DailyTrainingEntity>,
        totalStars: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): DailyTrainingStatus {
        val todayKey = moscowDateKey(nowMillis)
        val byDate = records.associateBy { it.dateKey }
        val todayRec = byDate[todayKey]

        // Compute consecutive streak in Moscow dates up to today (or yesterday if today isn't done yet)
        var streak = 0
        var cursor = if (todayRec != null) todayKey else previousDateKey(todayKey)
        while (byDate.containsKey(cursor)) {
            streak++
            cursor = previousDateKey(cursor)
        }

        val unlocked = GameType.entries
            .filter { totalStars >= it.requiredStarsToUnlock }
            .sortedBy { it.unlockOrder }
            .ifEmpty { listOf(GameType.SUDOKU, GameType.SPEED_MATH, GameType.ANTIX, GameType.MATCH_THREE) }

        val seed = todayKey.replace("-", "").toLongOrNull() ?: 20261207L
        val rng = Random(seed * 9173L)

        // Pick up to 4 diverse games across distinct domains first
        val picked = mutableListOf<GameType>()
        val byDomain = CognitiveDomain.entries.shuffled(rng)
        for (dom in byDomain) {
            if (picked.size >= 4) break
            val candidates = unlocked.filter { it.domain == dom && it !in picked }
            if (candidates.isNotEmpty()) {
                picked.add(candidates[rng.nextInt(candidates.size)])
            }
        }
        val remaining = unlocked.filter { it !in picked }.shuffled(rng)
        for (g in remaining) {
            if (picked.size >= 4) break
            picked.add(g)
        }

        return DailyTrainingStatus(
            todayDateKey = todayKey,
            completedToday = todayRec != null,
            currentStreak = streak,
            totalCompletedDays = records.size,
            todayScore = todayRec?.totalScore ?: 0,
            todayStageGames = picked
        )
    }

    fun observeDailyTrainingStatus(clockMillisFlow: Flow<Long>): Flow<DailyTrainingStatus> {
        return combine(allDailyTrainings, allProgress, clockMillisFlow) { records, progress, nowMillis ->
            val totalStars = progress.sumOf { it.stars }
            computeDailyTrainingStatus(records, totalStars, nowMillis)
        }
    }

    suspend fun recordBlitzRun(
        score: Int,
        roundsSurvived: Int,
        bestCombo: Int,
        durationMs: Long,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val dateKey = moscowDateKey(nowMillis)
        dao.insertBlitzRecord(
            BlitzRecordEntity(
                dateKey = dateKey,
                score = score,
                roundsSurvived = roundsSurvived,
                bestCombo = bestCombo,
                durationMs = durationMs,
                playedAt = nowMillis
            )
        )
        dao.insertSession(
            BrainSessionEntity(
                gameId = "blitz_survival",
                domainId = CognitiveDomain.SPEED.id,
                level = roundsSurvived.coerceAtLeast(1),
                score = score,
                stars = when {
                    roundsSurvived >= 15 -> 3
                    roundsSurvived >= 8 -> 2
                    roundsSurvived >= 3 -> 1
                    else -> 0
                },
                durationMs = durationMs,
                playedAt = nowMillis
            )
        )
    }

    suspend fun recordDailyTrainingCompletion(
        stagesCompleted: Int,
        totalScore: Int,
        starsEarned: Int,
        durationMs: Long,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val dateKey = moscowDateKey(nowMillis)
        dao.upsertDailyTraining(
            DailyTrainingEntity(
                dateKey = dateKey,
                stagesCompleted = stagesCompleted,
                totalScore = totalScore,
                starsEarned = starsEarned,
                durationMs = durationMs,
                completedAt = nowMillis
            )
        )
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
        val blitz = dao.getAllBlitzRecordsOnce()
        val dailies = dao.getAllDailyTrainingsOnce()
        val now = System.currentTimeMillis()
        val totalStars = levels.sumOf { it.stars }
        return buildString {
            append("{\n")
            append("  \"app\": \"NeuroChallenge\",\n")
            append("  \"version\": 2,\n")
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
            append("  ],\n")
            append("  \"blitzRecords\": [\n")
            blitz.forEachIndexed { idx, b ->
                append("    {")
                append("\"dateKey\": ").append(SimpleJson.escape(b.dateKey)).append(", ")
                append("\"score\": ").append(b.score).append(", ")
                append("\"roundsSurvived\": ").append(b.roundsSurvived).append(", ")
                append("\"bestCombo\": ").append(b.bestCombo).append(", ")
                append("\"durationMs\": ").append(b.durationMs).append(", ")
                append("\"playedAt\": ").append(b.playedAt)
                append("}")
                if (idx < blitz.lastIndex) append(",")
                append("\n")
            }
            append("  ],\n")
            append("  \"dailyTrainings\": [\n")
            dailies.forEachIndexed { idx, d ->
                append("    {")
                append("\"dateKey\": ").append(SimpleJson.escape(d.dateKey)).append(", ")
                append("\"stagesCompleted\": ").append(d.stagesCompleted).append(", ")
                append("\"totalScore\": ").append(d.totalScore).append(", ")
                append("\"starsEarned\": ").append(d.starsEarned).append(", ")
                append("\"durationMs\": ").append(d.durationMs).append(", ")
                append("\"completedAt\": ").append(d.completedAt)
                append("}")
                if (idx < dailies.lastIndex) append(",")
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
                val level = ((obj["level"] as? Number)?.toInt() ?: 1).coerceIn(1, GameType.fromId(gameId).maxLevels)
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

            val blitzArr = root["blitzRecords"] as? List<*> ?: emptyList<Any?>()
            val importedBlitz = mutableListOf<BlitzRecordEntity>()
            for (raw in blitzArr) {
                val obj = raw as? Map<String, Any?> ?: continue
                val dateKey = obj["dateKey"] as? String ?: continue
                importedBlitz.add(
                    BlitzRecordEntity(
                        dateKey = dateKey,
                        score = (obj["score"] as? Number)?.toInt() ?: 0,
                        roundsSurvived = (obj["roundsSurvived"] as? Number)?.toInt() ?: 0,
                        bestCombo = (obj["bestCombo"] as? Number)?.toInt() ?: 0,
                        durationMs = (obj["durationMs"] as? Number)?.toLong() ?: 0L,
                        playedAt = (obj["playedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                    )
                )
            }

            val dailyArr = root["dailyTrainings"] as? List<*> ?: emptyList<Any?>()
            val importedDaily = mutableListOf<DailyTrainingEntity>()
            for (raw in dailyArr) {
                val obj = raw as? Map<String, Any?> ?: continue
                val dateKey = obj["dateKey"] as? String ?: continue
                importedDaily.add(
                    DailyTrainingEntity(
                        dateKey = dateKey,
                        stagesCompleted = (obj["stagesCompleted"] as? Number)?.toInt() ?: 4,
                        totalScore = (obj["totalScore"] as? Number)?.toInt() ?: 0,
                        starsEarned = (obj["starsEarned"] as? Number)?.toInt() ?: 0,
                        durationMs = (obj["durationMs"] as? Number)?.toLong() ?: 0L,
                        completedAt = (obj["completedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                    )
                )
            }

            dao.clearAllLevelProgress()
            dao.clearAllSessions()
            dao.clearAllBlitzRecords()
            dao.clearAllDailyTrainings()
            if (importedLevels.isNotEmpty()) dao.insertAllLevelProgress(importedLevels)
            if (importedSessions.isNotEmpty()) dao.insertAllSessions(importedSessions)
            if (importedBlitz.isNotEmpty()) dao.insertAllBlitzRecords(importedBlitz)
            if (importedDaily.isNotEmpty()) dao.insertAllDailyTraining(importedDaily)
            importedLevels.size
        }
    }

    suspend fun resetAllProgress() {
        dao.clearAllLevelProgress()
        dao.clearAllSessions()
        dao.clearAllBlitzRecords()
        dao.clearAllDailyTrainings()
    }
}
