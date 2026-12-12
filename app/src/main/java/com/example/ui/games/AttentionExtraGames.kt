package com.example.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pentagon
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.components.LocalGameRestartCount
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

private val ATT_ICONS: List<Pair<ImageVector, Color>> = listOf(
    Icons.Filled.Star to Color(0xFFFBBF24),
    Icons.Filled.Hexagon to Color(0xFF06B6D4),
    Icons.Filled.Bolt to Color(0xFFF59E0B),
    Icons.Filled.Diamond to Color(0xFFA855F7),
    Icons.Filled.Eco to Color(0xFF10B981),
    Icons.Filled.Favorite to Color(0xFFF43F5E),
    Icons.Filled.AcUnit to Color(0xFF38BDF8),
    Icons.Filled.ChangeHistory to Color(0xFF818CF8),
    Icons.Filled.Pentagon to Color(0xFFEC4899),
    Icons.Filled.WbSunny to Color(0xFFFB923C),
    Icons.Filled.NightsStay to Color(0xFF6366F1),
    Icons.Filled.Circle to Color(0xFF14B8A6)
)

// 4. Точный подсчёт
@Composable
fun CountTargetsGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.COUNT_TARGETS
    val accent = game.domain.accentColor
    val totalRounds = when {
        level <= 26 -> 5 + level / 12
        level <= 54 -> 7 + (level - 26) / 9
        else -> 9 + (level - 54) / 12
    }
    val timeLimitMs = when {
        level <= 26 -> 36_000L - level * 140L
        level <= 54 -> 30_000L - (level - 26) * 140L
        else -> (24_000L - (level - 54) * 140L).coerceAtLeast(19_000L)
    }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val gridSize = when {
        level <= 26 -> 4
        level <= 54 -> 5
        else -> 6
    }
    val (targetIdx, cells, exactCount, options) = remember(level, runKey, round) {
        val rng = Random(level * 3001 + round * 59 + runKey * 19)
        val poolCount = when {
            level <= 26 -> 3
            level <= 54 -> 5
            else -> 7
        }
        val pool = ATT_ICONS.indices.shuffled(rng).take(poolCount)
        val tgt = pool[0]
        val total = gridSize * gridSize
        val ans = rng.nextInt(3, (total / 2).coerceAtLeast(4))
        val list = MutableList(total) { i ->
            if (i < ans) tgt else pool[rng.nextInt(1, pool.size)]
        }.shuffled(rng)
        val opts = mutableSetOf(ans)
        while (opts.size < 4) {
            val cand = (ans + rng.nextInt(-3, 4)).coerceAtLeast(1)
            opts.add(cand)
        }
        listOf(tgt, list, ans, opts.toList().shuffled(rng))
    }

    @Suppress("UNCHECKED_CAST")
    val tgtId = targetIdx as Int
    @Suppress("UNCHECKED_CAST")
    val gridCells = cells as List<Int>
    @Suppress("UNCHECKED_CAST")
    val ansCount = exactCount as Int
    @Suppress("UNCHECKED_CAST")
    val optList = options as List<Int>

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(100L)
            elapsedMs += 100L
            if (elapsedMs >= timeLimitMs) {
                finished = true
                won = false
                if (!resultRecorded) {
                    resultRecorded = true
                    onResult(0, score, elapsedMs)
                }
            }
        }
    }

    val stars = when {
        !won -> 0
        mistakes == 0 && elapsedMs < timeLimitMs * 0.7 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = (timeLimitMs - elapsedMs).coerceAtLeast(0L),
        score = score,
        statusBadge = "Раунд ${round + 1}/$totalRounds",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LinearProgressIndicator(
                    progress = { ((timeLimitMs - elapsedMs).toFloat() / timeLimitMs).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.2f)
                )

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AutoResizeText("Сколько таких фигур:", style = MaterialTheme.typography.titleMedium)
                        Icon(ATT_ICONS[tgtId].first, contentDescription = null, tint = ATT_ICONS[tgtId].second, modifier = Modifier.size(28.dp))
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val dim = minOf(maxWidth, maxHeight, 360.dp)
                    Column(modifier = Modifier.size(dim), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (r in 0 until gridSize) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (c in 0 until gridSize) {
                                    val iconIdx = gridCells[r * gridSize + c]
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = ATT_ICONS[iconIdx].first,
                                            contentDescription = null,
                                            tint = ATT_ICONS[iconIdx].second,
                                            modifier = Modifier.size(if (gridSize == 4) 30.dp else 22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    optList.forEach { opt ->
                        Button(
                            onClick = {
                                if (finished) return@Button
                                if (opt == ansCount) {
                                    score += 120 + level * 4
                                    if (round + 1 >= totalRounds) {
                                        finished = true
                                        won = true
                                        if (!resultRecorded) {
                                            resultRecorded = true
                                            val finalScore = (score + ((timeLimitMs - elapsedMs) / 40L).toInt().coerceAtLeast(0) - mistakes * 40).coerceAtLeast(200)
                                            score = finalScore
                                            val s = when {
                                                mistakes == 0 && elapsedMs < timeLimitMs * 0.7 -> 3
                                                mistakes <= 2 -> 2
                                                else -> 1
                                            }
                                            onResult(s, finalScore, elapsedMs)
                                        }
                                    } else round++
                                } else {
                                    mistakes++
                                    elapsedMs += 1500L
                                }
                            },
                            modifier = Modifier.weight(1f).height(56.dp).testTag("count_opt_$opt"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = CompactButtonPadding,
                            colors = ButtonDefaults.buttonColors(containerColor = accent)
                        ) {
                            AutoResizeText(
                                text = "$opt",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                            )
                        }
                    }
                }
            }

            if (finished) {
                LevelResultOverlay(
                    won = won,
                    stars = stars,
                    score = score,
                    durationMs = elapsedMs,
                    level = level,
                    accentColor = accent,
                    message = if (won) "Все подсчёты верны! Ошибок: $mistakes" else "Время вышло",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}

// 5. Фильтр целей
@Composable
fun SymbolHunterGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.SYMBOL_HUNTER
    val accent = game.domain.accentColor
    val gridSize = when {
        level <= 26 -> 4
        level <= 54 -> 5
        else -> 6
    }
    val timeLimitMs = (28_000L - level * 110L).coerceAtLeast(16_000L)

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    val (targetIdx, gridItems) = remember(level, runKey) {
        val rng = Random(level * 4129 + runKey * 31)
        val pool = ATT_ICONS.indices.shuffled(rng).take((4 + level / 16).coerceAtMost(8))
        val tgt = pool[0]
        val total = gridSize * gridSize
        val targetCount = (4 + level / 14).coerceAtMost(total / 2)
        val items = MutableList(total) { i ->
            if (i < targetCount) tgt else pool[rng.nextInt(1, pool.size)]
        }.shuffled(rng)
        tgt to items
    }

    var foundIndices by remember(level, runKey) { mutableStateOf(emptySet<Int>()) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val totalTargets = remember(gridItems, targetIdx) { gridItems.count { it == targetIdx } }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(100L)
            elapsedMs += 100L
            if (elapsedMs >= timeLimitMs) {
                finished = true
                won = false
                if (!resultRecorded) {
                    resultRecorded = true
                    onResult(0, score, elapsedMs)
                }
            }
        }
    }

    val stars = when {
        !won -> 0
        mistakes == 0 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = (timeLimitMs - elapsedMs).coerceAtLeast(0L),
        score = score,
        statusBadge = "Найдено ${foundIndices.size}/$totalTargets",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LinearProgressIndicator(
                    progress = { ((timeLimitMs - elapsedMs).toFloat() / timeLimitMs).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.2f)
                )

                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AutoResizeText("Нажмите на все:", style = MaterialTheme.typography.titleMedium)
                        Icon(ATT_ICONS[targetIdx].first, contentDescription = null, tint = ATT_ICONS[targetIdx].second, modifier = Modifier.size(28.dp))
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val dim = minOf(maxWidth, maxHeight, 380.dp)
                    Column(modifier = Modifier.size(dim), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (r in 0 until gridSize) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (c in 0 until gridSize) {
                                    val idx = r * gridSize + c
                                    val iconId = gridItems[idx]
                                    val isFound = idx in foundIndices
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isFound) accent.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface)
                                            .border(
                                                if (isFound) 2.dp else 1.dp,
                                                if (isFound) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable(enabled = !finished && !isFound) {
                                                if (iconId == targetIdx) {
                                                    val next = foundIndices + idx
                                                    foundIndices = next
                                                    score += 80 + level * 4
                                                    if (next.size == totalTargets) {
                                                        finished = true
                                                        won = true
                                                        if (!resultRecorded) {
                                                            resultRecorded = true
                                                            val finalScore = (score + ((timeLimitMs - elapsedMs) / 30L).toInt().coerceAtLeast(0) - mistakes * 40).coerceAtLeast(200)
                                                            score = finalScore
                                                            val s = when {
                                                                mistakes == 0 -> 3
                                                                mistakes <= 2 -> 2
                                                                else -> 1
                                                            }
                                                            onResult(s, finalScore, elapsedMs)
                                                        }
                                                    }
                                                } else {
                                                    mistakes++
                                                    elapsedMs += 1500L
                                                }
                                            }
                                            .testTag("hunter_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = ATT_ICONS[iconId].first,
                                            contentDescription = null,
                                            tint = ATT_ICONS[iconId].second,
                                            modifier = Modifier.size(if (gridSize == 4) 32.dp else 26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (finished) {
                LevelResultOverlay(
                    won = won,
                    stars = stars,
                    score = score,
                    durationMs = elapsedMs,
                    level = level,
                    accentColor = accent,
                    message = if (won) "Все $totalTargets целей найдены! Ошибок: $mistakes" else "Время вышло",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}

// 6. Тень фигуры
@Composable
fun ShadowMatchGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.SHADOW_MATCH
    val accent = game.domain.accentColor
    val totalRounds = (6 + level / 14).coerceAtMost(12)

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val (targetPair, options) = remember(level, runKey, round) {
        val rng = Random(level * 5011 + round * 71 + runKey * 19)
        val picked = ATT_ICONS.shuffled(rng).take(4)
        val rot = if (level >= 27) listOf(0f, 90f, 180f, 270f)[rng.nextInt(4)] else 0f
        (picked[0] to rot) to picked.shuffled(rng)
    }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(200L)
            elapsedMs += 200L
        }
    }

    val won = finished
    val stars = when {
        !won -> 0
        mistakes == 0 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Раунд ${round + 1}/$totalRounds",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AutoResizeText("Найдите точную тень фигуры", style = MaterialTheme.typography.titleMedium)

                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = targetPair.first.first,
                        contentDescription = null,
                        tint = targetPair.first.second,
                        modifier = Modifier.size(86.dp).rotate(targetPair.second)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    options.chunked(2).forEach { rowOpts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowOpts.forEachIndexed { idx, opt ->
                                Surface(
                                    onClick = {
                                        if (finished) return@Surface
                                        if (opt.first == targetPair.first.first) {
                                            score += 110 + level * 4
                                            if (round + 1 >= totalRounds) {
                                                finished = true
                                                if (!resultRecorded) {
                                                    resultRecorded = true
                                                    val finalScore = (score - mistakes * 40).coerceAtLeast(200)
                                                    score = finalScore
                                                    val s = when {
                                                        mistakes == 0 -> 3
                                                        mistakes <= 2 -> 2
                                                        else -> 1
                                                    }
                                                    onResult(s, finalScore, elapsedMs)
                                                }
                                            } else round++
                                        } else {
                                            mistakes++
                                        }
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(86.dp)
                                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                        .testTag("shadow_opt_${opt.first.name}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = opt.first,
                                            contentDescription = null,
                                            tint = Color(0xFF1E293B),
                                            modifier = Modifier.size(48.dp).rotate(targetPair.second)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (finished) {
                LevelResultOverlay(
                    won = won,
                    stars = stars,
                    score = score,
                    durationMs = elapsedMs,
                    level = level,
                    accentColor = accent,
                    message = "Все тени найдены! Ошибок: $mistakes",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
