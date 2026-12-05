package com.example.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameType
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

// 10. Больше-меньше
@Composable
fun QuickCompareGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.QUICK_COMPARE
    val accent = game.domain.accentColor
    val totalRounds = (10 + level / 5).coerceAtMost(20)
    val timeLimitMs = (30_000L - level * 200L).coerceAtLeast(18_000L)

    var runKey by remember(level) { mutableIntStateOf(0) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val (leftText, rightText, rel) = remember(level, runKey, round) {
        val rng = Random(level * 2707 + round * 31 + runKey * 19)
        val a = rng.nextInt(10, 40 + level * 4)
        val b = if (rng.nextFloat() < 0.22f) a else (a + rng.nextInt(-12, 13)).coerceAtLeast(1)
        val lStr = if (level > 20 && rng.nextBoolean()) "${a / 2} + ${a - a / 2}" else "$a"
        val rStr = if (level > 30 && rng.nextBoolean()) "${b + 5} − 5" else "$b"
        val sign = when {
            a > b -> ">"
            a < b -> "<"
            else -> "="
        }
        Triple(lStr, rStr, sign)
    }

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
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LinearProgressIndicator(
                    progress = { ((timeLimitMs - elapsedMs).toFloat() / timeLimitMs).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.2f)
                )

                Text("Выберите правильный знак", style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 38.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = leftText,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 38.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = rightText,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("<", "=", ">").forEach { sign ->
                        Button(
                            onClick = {
                                if (finished) return@Button
                                if (sign == rel) {
                                    score += 80 + level * 3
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
                            modifier = Modifier.weight(1f).height(64.dp).testTag("compare_btn_$sign"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent)
                        ) {
                            Text(sign, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
                    message = if (won) "Молниеносное сравнение! Ошибок: $mistakes" else "Время вышло",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}

// 11. Сортировка на время
@Composable
fun FastSortGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.FAST_SORT
    val accent = game.domain.accentColor
    val gridSize = if (level <= 18) 3 else 4
    val totalCount = gridSize * gridSize
    val timeLimitMs = (24_000L + (if (gridSize == 4) 8_000L else 0L) - level * 150L).coerceAtLeast(16_000L)

    var runKey by remember(level) { mutableIntStateOf(0) }
    val sortedValues = remember(level, runKey) {
        val rng = Random(level * 3907 + runKey * 23)
        val base = if (level <= 15) 1 else rng.nextInt(10, 40)
        val step = if (level <= 25) 1 else rng.nextInt(2, 5)
        List(totalCount) { base + it * step }
    }
    val boardValues = remember(sortedValues) { sortedValues.shuffled(Random(level * 101 + runKey)) }
    var nextExpectedIdx by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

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
        statusBadge = "Нажато $nextExpectedIdx/$totalCount",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LinearProgressIndicator(
                    progress = { ((timeLimitMs - elapsedMs).toFloat() / timeLimitMs).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.2f)
                )

                Text(
                    text = "Нажимайте по возрастанию (след: ${sortedValues.getOrNull(nextExpectedIdx) ?: "-"})",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    softWrap = false
                )

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val dim = minOf(maxWidth, maxHeight, 370.dp)
                    Column(modifier = Modifier.size(dim), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (r in 0 until gridSize) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (c in 0 until gridSize) {
                                    val idx = r * gridSize + c
                                    val value = boardValues[idx]
                                    val alreadyDone = sortedValues.indexOf(value) < nextExpectedIdx

                                    Button(
                                        onClick = {
                                            if (finished || alreadyDone) return@Button
                                            if (value == sortedValues[nextExpectedIdx]) {
                                                score += 65 + level * 3
                                                nextExpectedIdx++
                                                if (nextExpectedIdx >= totalCount) {
                                                    finished = true
                                                    won = true
                                                    if (!resultRecorded) {
                                                        resultRecorded = true
                                                        val finalScore = (score + ((timeLimitMs - elapsedMs) / 30L).toInt().coerceAtLeast(0) - mistakes * 40).coerceAtLeast(200)
                                                        score = finalScore
                                                        val s = when {
                                                            mistakes == 0 && elapsedMs < timeLimitMs * 0.7 -> 3
                                                            mistakes <= 2 -> 2
                                                            else -> 1
                                                        }
                                                        onResult(s, finalScore, elapsedMs)
                                                    }
                                                }
                                            } else {
                                                mistakes++
                                                elapsedMs += 1200L
                                            }
                                        },
                                        enabled = !alreadyDone,
                                        modifier = Modifier.weight(1f).fillMaxSize().testTag("sort_cell_$idx"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (alreadyDone) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        contentPadding = PaddingValues(4.dp)
                                    ) {
                                        Text(
                                            text = "$value",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1,
                                            softWrap = false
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
                    message = if (won) "Сортировка завершена! Ошибок: $mistakes" else "Время вышло",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
