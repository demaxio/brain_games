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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.components.LocalGameRestartCount
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

private fun generateTrail(gridSize: Int, length: Int, seed: Int): List<Int> {
    val rng = Random(seed)
    val start = rng.nextInt(gridSize * gridSize)
    val path = mutableListOf(start)
    val visited = mutableSetOf(start)

    var guard = 0
    while (path.size < length && guard < 120) {
        guard++
        val cur = path.last()
        val r = cur / gridSize
        val c = cur % gridSize
        val neighbors = listOf(
            (r - 1) to c,
            (r + 1) to c,
            r to (c - 1),
            r to (c + 1)
        ).filter { (nr, nc) ->
            nr in 0 until gridSize && nc in 0 until gridSize && (nr * gridSize + nc) !in visited
        }.map { (nr, nc) -> nr * gridSize + nc }

        if (neighbors.isEmpty()) break
        val nxt = neighbors[rng.nextInt(neighbors.size)]
        visited.add(nxt)
        path.add(nxt)
    }
    return path
}

@Composable
fun MemoryTrailGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.MEMORY_TRAIL
    val accent = game.domain.accentColor
    val totalRounds = if (level <= 26) 2 else 3
    val gridSize = when (level) {
        in 1..26 -> 4
        in 27..54 -> 5
        else -> 6
    }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(1) }
    var showingTrail by remember(level, runKey) { mutableStateOf(true) }
    var visibleStepCount by remember(level, runKey) { mutableIntStateOf(0) }
    var userProgress by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var wrongCell by remember(level, runKey) { mutableStateOf<Int?>(null) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val trailLength = remember(level, round) {
        (4 + level / 10 + (round - 1)).coerceAtMost(gridSize * gridSize - 2)
    }
    val trail = remember(level, runKey, round) {
        generateTrail(gridSize, trailLength, level * 709 + runKey * 37 + round * 97)
    }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    // Animated step-by-step footprint reveal
    LaunchedEffect(trail, round, runKey) {
        showingTrail = true
        visibleStepCount = 0
        userProgress = 0
        delay(300L)
        val stepDelay = (440L - level * 3L).coerceAtLeast(210L)
        for (k in 1..trail.size) {
            visibleStepCount = k
            delay(stepDelay)
        }
        delay(750L)
        showingTrail = false
    }

    LaunchedEffect(wrongCell) {
        if (wrongCell != null) {
            delay(320L)
            wrongCell = null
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
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Этап: $round/$totalRounds • Шаг: $userProgress/${trail.size}",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = if (showingTrail) {
                                "Запоминайте маршрут следа (${visibleStepCount}/${trail.size})"
                            } else {
                                "Повторите маршрут от 1 до ${trail.size}!"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (showingTrail) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val boardDim = minOf(maxWidth, maxHeight, 390.dp)
                    Column(
                        modifier = Modifier.size(boardDim),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (r in 0 until gridSize) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (c in 0 until gridSize) {
                                    val idx = r * gridSize + c
                                    val stepOrder = trail.indexOf(idx) // 0-based if in trail
                                    val isShownStep = showingTrail && stepOrder in 0 until visibleStepCount
                                    val isCompletedStep = !showingTrail && stepOrder in 0 until userProgress
                                    val isStartHint = !showingTrail && userProgress == 0 && stepOrder == 0
                                    val isWrong = wrongCell == idx

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    isWrong -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                                    isShownStep -> accent
                                                    isCompletedStep -> accent.copy(alpha = 0.85f)
                                                    isStartHint -> accent.copy(alpha = 0.25f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            )
                                            .border(
                                                width = if (isStartHint || isShownStep) 2.dp else 1.dp,
                                                color = when {
                                                    isWrong -> MaterialTheme.colorScheme.error
                                                    isShownStep || isCompletedStep || isStartHint -> accent
                                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable(enabled = !showingTrail && !finished) {
                                                val expectedIdx = trail[userProgress]
                                                if (idx == expectedIdx) {
                                                    val nextProg = userProgress + 1
                                                    userProgress = nextProg
                                                    score += 35 + level
                                                    if (nextProg == trail.size) {
                                                        if (round < totalRounds) {
                                                            round++
                                                        } else {
                                                            finished = true
                                                            won = true
                                                            if (!resultRecorded) {
                                                                resultRecorded = true
                                                                val finalScore = (score + (3 - mistakes).coerceAtLeast(0) * 120).coerceAtLeast(250)
                                                                score = finalScore
                                                                val s = when {
                                                                    mistakes == 0 -> 3
                                                                    mistakes <= 2 -> 2
                                                                    else -> 1
                                                                }
                                                                onResult(s, finalScore, elapsedMs)
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    wrongCell = idx
                                                    mistakes++
                                                }
                                            }
                                            .testTag("trail_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val labelNum = when {
                                            isShownStep -> "${stepOrder + 1}"
                                            isCompletedStep -> "${stepOrder + 1}"
                                            isStartHint -> "1"
                                            else -> ""
                                        }
                                        if (labelNum.isNotEmpty()) {
                                            Text(
                                                text = labelNum,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isStartHint) accent else Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AutoResizeText(
                    text = "Ошибок: $mistakes • Нажимайте клетки строго по порядку следа",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            if (finished) {
                LevelResultOverlay(
                    won = won,
                    stars = stars,
                    score = score,
                    durationMs = elapsedMs,
                    level = level,
                    accentColor = accent,
                    message = "Все $totalRounds маршрутов воспроизведены!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
