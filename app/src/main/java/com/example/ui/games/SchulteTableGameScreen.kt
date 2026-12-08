package com.example.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterCenterFocus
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeuroAmber
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroRose
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class SchultePuzzle(
    val gridSize: Int,
    val numbers: List<Int>,
    val cellTints: List<Color?>,
    val targetTimeMs: Long
)

private fun generateSchultePuzzle(level: Int): SchultePuzzle {
    val gridSize = when (level) {
        in 1..8 -> 3
        in 9..22 -> 4
        in 23..40 -> 5
        else -> 6
    }
    val total = gridSize * gridSize
    val rng = Random(level * 5381 + gridSize * 29)
    val numbers = (1..total).shuffled(rng)
    val palette = listOf(
        Color(0xFF06B6D4),
        Color(0xFF8B5CF6),
        Color(0xFFF59E0B),
        Color(0xFF10B981),
        Color(0xFFF43F5E)
    )
    // On higher levels add distracting subtle color tints so the player relies on peripheral number scan
    val cellTints = if (level >= 16) {
        List(total) { palette[rng.nextInt(palette.size)] }
    } else {
        List(total) { null }
    }
    val parPerCellMs = (1350L - level * 11L).coerceAtLeast(750L)
    val targetTimeMs = (total * parPerCellMs).coerceAtLeast(9_000L)
    return SchultePuzzle(gridSize, numbers, cellTints, targetTimeMs)
}

@Composable
fun SchulteTableGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.SCHULTE_TABLE
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generateSchultePuzzle(level) }
    val totalCells = puzzle.gridSize * puzzle.gridSize

    var nextExpected by remember(puzzle) { mutableIntStateOf(1) }
    var mistakes by remember(puzzle) { mutableIntStateOf(0) }
    var wrongCellIdx by remember(puzzle) { mutableIntStateOf(-1) }
    var score by remember(puzzle) { mutableIntStateOf(0) }
    var elapsedMs by remember(puzzle) { mutableLongStateOf(0L) }
    var finished by remember(puzzle) { mutableStateOf(false) }
    var resultRecorded by remember(puzzle) { mutableStateOf(false) }

    LaunchedEffect(puzzle, finished) {
        while (!finished) {
            delay(100L)
            elapsedMs += 100L
        }
    }

    LaunchedEffect(wrongCellIdx) {
        if (wrongCellIdx >= 0) {
            delay(280L)
            wrongCellIdx = -1
        }
    }

    val stars = when {
        !finished -> 0
        mistakes == 0 && elapsedMs <= puzzle.targetTimeMs -> 3
        mistakes <= 2 && elapsedMs <= (puzzle.targetTimeMs * 1.45).toLong() -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Ищите: ${nextExpected.coerceAtMost(totalCells)}/$totalCells • Ошибки: $mistakes",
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { ((nextExpected - 1).toFloat() / totalCells).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.2f)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FilterCenterFocus,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                AutoResizeText(
                                    text = "Держите взгляд в центре • Следующее:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = accent.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${nextExpected.coerceAtMost(totalCells)}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = accent,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val boardDim = minOf(maxWidth, maxHeight, 390.dp)
                    val n = puzzle.gridSize
                    Box(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(2.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (r in 0 until n) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    for (c in 0 until n) {
                                        val idx = r * n + c
                                        val num = puzzle.numbers[idx]
                                        val isFound = num < nextExpected
                                        val isWrong = wrongCellIdx == idx
                                        val tint = puzzle.cellTints[idx]

                                        val bg by animateColorAsState(
                                            targetValue = when {
                                                isWrong -> NeuroRose.copy(alpha = 0.35f)
                                                isFound -> NeuroEmerald.copy(alpha = 0.16f)
                                                tint != null -> tint.copy(alpha = 0.14f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            },
                                            animationSpec = tween(180),
                                            label = "schulte_cell_bg"
                                        )

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(bg)
                                                .border(
                                                    width = if (isWrong) 2.dp else 1.dp,
                                                    color = when {
                                                        isWrong -> NeuroRose
                                                        isFound -> NeuroEmerald.copy(alpha = 0.4f)
                                                        tint != null -> tint.copy(alpha = 0.4f)
                                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable(enabled = !finished && !isFound) {
                                                    if (num == nextExpected) {
                                                        score += 30
                                                        if (nextExpected >= totalCells) {
                                                            nextExpected++
                                                            finished = true
                                                            if (!resultRecorded) {
                                                                resultRecorded = true
                                                                val speedBonus = ((puzzle.targetTimeMs - elapsedMs) / 25L).toInt().coerceAtLeast(0)
                                                                val finalScore = (score + speedBonus + level * 18 - mistakes * 60).coerceAtLeast(250)
                                                                score = finalScore
                                                                val s = when {
                                                                    mistakes == 0 && elapsedMs <= puzzle.targetTimeMs -> 3
                                                                    mistakes <= 2 && elapsedMs <= (puzzle.targetTimeMs * 1.45).toLong() -> 2
                                                                    else -> 1
                                                                }
                                                                onResult(s, finalScore, elapsedMs)
                                                            }
                                                        } else {
                                                            nextExpected++
                                                        }
                                                    } else {
                                                        mistakes++
                                                        wrongCellIdx = idx
                                                    }
                                                }
                                                .testTag("schulte_cell_$num"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$num",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = when (n) {
                                                        3 -> 26.sp
                                                        4 -> 22.sp
                                                        5 -> 19.sp
                                                        else -> 16.sp
                                                    }
                                                ),
                                                color = when {
                                                    isFound -> NeuroEmerald.copy(alpha = 0.5f)
                                                    tint != null -> tint
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Subtle center eye-fixation dot for peripheral vision practice
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(NeuroAmber.copy(alpha = 0.72f))
                                .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                        )
                    }
                }

                AutoResizeText(
                    text = "Таблица ${puzzle.gridSize}×${puzzle.gridSize} • Цель на 3 ★: ${puzzle.targetTimeMs / 1000} сек",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            if (finished) {
                LevelResultOverlay(
                    won = true,
                    stars = stars,
                    score = score,
                    durationMs = elapsedMs,
                    level = level,
                    accentColor = accent,
                    message = "Все числа 1–$totalCells найдены!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
