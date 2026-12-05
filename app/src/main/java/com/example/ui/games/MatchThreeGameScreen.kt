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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

private data class GemVisual(
    val color: Color,
    val icon: ImageVector
)

private val GEM_TYPES = listOf(
    GemVisual(Color(0xFFEF4444), Icons.Filled.Favorite),
    GemVisual(Color(0xFF06B6D4), Icons.Filled.Hexagon),
    GemVisual(Color(0xFFF59E0B), Icons.Filled.Star),
    GemVisual(Color(0xFF10B981), Icons.Filled.Circle),
    GemVisual(Color(0xFF8B5CF6), Icons.Filled.Bolt),
    GemVisual(Color(0xFFEC4899), Icons.Filled.ChangeHistory)
)

private fun findMatches(board: IntArray, size: Int): Set<Int> {
    val matched = mutableSetOf<Int>()
    // Horizontal runs
    for (r in 0 until size) {
        var c = 0
        while (c < size) {
            val v = board[r * size + c]
            if (v < 0) { c++; continue }
            var end = c + 1
            while (end < size && board[r * size + end] == v) end++
            if (end - c >= 3) {
                for (k in c until end) matched.add(r * size + k)
            }
            c = end
        }
    }
    // Vertical runs
    for (c in 0 until size) {
        var r = 0
        while (r < size) {
            val v = board[r * size + c]
            if (v < 0) { r++; continue }
            var end = r + 1
            while (end < size && board[end * size + c] == v) end++
            if (end - r >= 3) {
                for (k in r until end) matched.add(k * size + c)
            }
            r = end
        }
    }
    return matched
}

private fun hasAnyValidSwap(board: IntArray, size: Int): Boolean {
    for (r in 0 until size) {
        for (c in 0 until size) {
            val idx = r * size + c
            if (c + 1 < size) {
                val copy = board.copyOf()
                val tmp = copy[idx]; copy[idx] = copy[idx + 1]; copy[idx + 1] = tmp
                if (findMatches(copy, size).isNotEmpty()) return true
            }
            if (r + 1 < size) {
                val copy = board.copyOf()
                val tmp = copy[idx]; copy[idx] = copy[idx + size]; copy[idx + size] = tmp
                if (findMatches(copy, size).isNotEmpty()) return true
            }
        }
    }
    return false
}

private fun generateMatch3Board(size: Int, numColors: Int, rng: Random): IntArray {
    val board = IntArray(size * size)
    do {
        for (r in 0 until size) {
            for (c in 0 until size) {
                val forbidden = mutableSetOf<Int>()
                if (c >= 2 && board[r * size + c - 1] == board[r * size + c - 2]) {
                    forbidden.add(board[r * size + c - 1])
                }
                if (r >= 2 && board[(r - 1) * size + c] == board[(r - 2) * size + c]) {
                    forbidden.add(board[(r - 1) * size + c])
                }
                val allowed = (0 until numColors).filter { it !in forbidden }
                board[r * size + c] = allowed[rng.nextInt(allowed.size)]
            }
        }
    } while (!hasAnyValidSwap(board, size))
    return board
}

private fun resolveCascades(
    initial: IntArray,
    size: Int,
    numColors: Int,
    rng: Random
): Pair<IntArray, Int> {
    var cur = initial.copyOf()
    var totalGained = 0
    var combo = 1
    while (true) {
        val matches = findMatches(cur, size)
        if (matches.isEmpty()) break
        totalGained += matches.size * 25 * combo
        combo++
        matches.forEach { cur[it] = -1 }

        // Gravity drop per column
        for (c in 0 until size) {
            var writeR = size - 1
            for (r in size - 1 downTo 0) {
                val v = cur[r * size + c]
                if (v >= 0) {
                    cur[writeR * size + c] = v
                    if (writeR != r) cur[r * size + c] = -1
                    writeR--
                }
            }
            while (writeR >= 0) {
                cur[writeR * size + c] = rng.nextInt(numColors)
                writeR--
            }
        }
    }
    if (!hasAnyValidSwap(cur, size)) {
        cur = generateMatch3Board(size, numColors, rng)
    }
    return cur to totalGained
}

@Composable
fun MatchThreeGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.MATCH_THREE
    val accent = game.domain.accentColor
    val gridSize = when (level) {
        in 1..15 -> 6
        in 16..35 -> 7
        else -> 8
    }
    val numColors = if (level <= 20) 5 else 6
    val maxMoves = (18 + level / 4).coerceAtMost(28)
    val targetScore = 360 + level * 42

    var runKey by remember(level) { mutableIntStateOf(0) }
    val rng = remember(level, runKey) { Random(level * 2749 + runKey * 61) }
    var board by remember(level, runKey) { mutableStateOf(generateMatch3Board(gridSize, numColors, rng)) }
    var selectedCell by remember(level, runKey) { mutableStateOf<Int?>(null) }
    var movesLeft by remember(level, runKey) { mutableIntStateOf(maxMoves) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }
    var feedback by remember(level, runKey) { mutableStateOf("Выберите два соседних кристалла для обмена") }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val stars = when {
        !won -> 0
        movesLeft >= maxMoves / 3 -> 3
        movesLeft >= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Цель: $score/$targetScore • Ходы: $movesLeft",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { (score.toFloat() / targetScore).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.2f)
                    )
                    AutoResizeText(
                        text = feedback,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val boardDim = minOf(maxWidth, maxHeight, 390.dp)
                    Column(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (r in 0 until gridSize) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (c in 0 until gridSize) {
                                    val idx = r * gridSize + c
                                    val gemIdx = board[idx].coerceIn(0, GEM_TYPES.lastIndex)
                                    val gem = GEM_TYPES[gemIdx]
                                    val isSelected = selectedCell == idx

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(gem.color.copy(alpha = if (isSelected) 0.36f else 0.16f))
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) Color.White else gem.color.copy(alpha = 0.45f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable(enabled = !finished) {
                                                val prev = selectedCell
                                                if (prev == null) {
                                                    selectedCell = idx
                                                } else if (prev == idx) {
                                                    selectedCell = null
                                                } else {
                                                    val pr = prev / gridSize
                                                    val pc = prev % gridSize
                                                    if (abs(pr - r) + abs(pc - c) == 1) {
                                                        val swapped = board.copyOf()
                                                        val tmp = swapped[prev]
                                                        swapped[prev] = swapped[idx]
                                                        swapped[idx] = tmp
                                                        selectedCell = null

                                                        if (findMatches(swapped, gridSize).isNotEmpty()) {
                                                            val (resolved, gained) = resolveCascades(swapped, gridSize, numColors, rng)
                                                            board = resolved
                                                            val nextScore = score + gained
                                                            val nextMoves = movesLeft - 1
                                                            score = nextScore
                                                            movesLeft = nextMoves
                                                            feedback = "Комбинация! +$gained очков"

                                                            if (nextScore >= targetScore) {
                                                                finished = true
                                                                won = true
                                                                if (!resultRecorded) {
                                                                    resultRecorded = true
                                                                    val finalScore = nextScore + nextMoves * 45
                                                                    score = finalScore
                                                                    val s = when {
                                                                        nextMoves >= maxMoves / 3 -> 3
                                                                        nextMoves >= 2 -> 2
                                                                        else -> 1
                                                                    }
                                                                    onResult(s, finalScore, elapsedMs)
                                                                }
                                                            } else if (nextMoves <= 0) {
                                                                finished = true
                                                                won = false
                                                                if (!resultRecorded) {
                                                                    resultRecorded = true
                                                                    onResult(0, nextScore, elapsedMs)
                                                                }
                                                            }
                                                        } else {
                                                            feedback = "Нет линии из 3 одинаковых — выберите другой ход"
                                                        }
                                                    } else {
                                                        selectedCell = idx
                                                    }
                                                }
                                            }
                                            .testTag("match3_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = gem.icon,
                                            contentDescription = null,
                                            tint = gem.color,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AutoResizeText(
                    text = "Осталось ходов: $movesLeft • Цель: $targetScore",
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
                    message = if (won) "Набрано $score очков!" else "Закончились ходы — попробуйте снова",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
