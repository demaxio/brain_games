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
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeuroEmerald
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class NonogramPuzzle(
    val size: Int,
    val solution: BooleanArray,
    val rowClues: List<List<Int>>,
    val colClues: List<List<Int>>
)

private fun computeLineClues(flags: BooleanArray): List<Int> {
    val res = mutableListOf<Int>()
    var run = 0
    for (b in flags) {
        if (b) {
            run++
        } else if (run > 0) {
            res.add(run)
            run = 0
        }
    }
    if (run > 0) res.add(run)
    return if (res.isEmpty()) listOf(0) else res
}

private fun generateNonogramPuzzle(level: Int): NonogramPuzzle {
    val size = when (level) {
        in 1..12 -> 5
        in 13..28 -> 6
        in 29..40 -> 7
        else -> 8
    }
    val rng = Random(level * 4999 + size * 31)
    val solution = BooleanArray(size * size)
    // Ensure a balanced, interesting silhouette without empty rows/cols on almost all levels
    for (attempt in 0 until 20) {
        val fillProb = (0.62f - level * 0.002f).coerceIn(0.46f, 0.65f)
        for (i in solution.indices) {
            solution[i] = rng.nextFloat() < fillProb
        }
        // Avoid all-empty rows/cols
        for (r in 0 until size) {
            if ((0 until size).none { c -> solution[r * size + c] }) {
                solution[r * size + rng.nextInt(size)] = true
            }
        }
        for (c in 0 until size) {
            if ((0 until size).none { r -> solution[r * size + c] }) {
                solution[rng.nextInt(size) * size + c] = true
            }
        }
        val filledCount = solution.count { it }
        if (filledCount in (size * size / 3)..(size * size * 3 / 4)) break
    }

    val rowClues = (0 until size).map { r ->
        computeLineClues(BooleanArray(size) { c -> solution[r * size + c] })
    }
    val colClues = (0 until size).map { c ->
        computeLineClues(BooleanArray(size) { r -> solution[r * size + c] })
    }
    return NonogramPuzzle(size, solution, rowClues, colClues)
}

@Composable
fun NonogramGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.NONOGRAM
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generateNonogramPuzzle(level) }
    // Cell states: 0 = empty, 1 = filled, 2 = crossed (X)
    var board by remember(puzzle) { mutableStateOf(List(puzzle.size * puzzle.size) { 0 }) }
    var crossMode by remember(puzzle) { mutableStateOf(false) }
    var hintsUsed by remember(puzzle) { mutableIntStateOf(0) }
    var score by remember(puzzle) { mutableIntStateOf(0) }
    var elapsedMs by remember(puzzle) { mutableLongStateOf(0L) }
    var finished by remember(puzzle) { mutableStateOf(false) }
    var resultRecorded by remember(puzzle) { mutableStateOf(false) }

    LaunchedEffect(puzzle, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val n = puzzle.size
    val rowSatisfied = remember(board, puzzle) {
        (0 until n).map { r ->
            val current = computeLineClues(BooleanArray(n) { c -> board[r * n + c] == 1 })
            current == puzzle.rowClues[r]
        }
    }
    val colSatisfied = remember(board, puzzle) {
        (0 until n).map { c ->
            val current = computeLineClues(BooleanArray(n) { r -> board[r * n + c] == 1 })
            current == puzzle.colClues[c]
        }
    }
    val solvedRowsCount = rowSatisfied.count { it }
    val solvedColsCount = colSatisfied.count { it }
    val isSolved = solvedRowsCount == n && solvedColsCount == n

    fun checkCompletion(nextBoard: List<Int>) {
        val allRowsOk = (0 until n).all { r ->
            computeLineClues(BooleanArray(n) { c -> nextBoard[r * n + c] == 1 }) == puzzle.rowClues[r]
        }
        val allColsOk = (0 until n).all { c ->
            computeLineClues(BooleanArray(n) { r -> nextBoard[r * n + c] == 1 }) == puzzle.colClues[c]
        }
        if (allRowsOk && allColsOk) {
            finished = true
            if (!resultRecorded) {
                resultRecorded = true
                val timePenalty = (elapsedMs / 1000L).toInt() * 3
                val finalScore = (980 + level * 22 - hintsUsed * 120 - timePenalty).coerceAtLeast(300)
                score = finalScore
                val s = when {
                    hintsUsed == 0 && elapsedMs < 95_000L -> 3
                    hintsUsed <= 1 -> 2
                    else -> 1
                }
                onResult(s, finalScore, elapsedMs)
            }
        }
    }

    val stars = when {
        !finished -> 0
        hintsUsed == 0 && elapsedMs < 95_000L -> 3
        hintsUsed <= 1 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Строк: $solvedRowsCount/$n • Столб.: $solvedColsCount/$n",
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
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AutoResizeText(
                        text = "Закрасьте клетки по числам • ${if (crossMode) "Режим: Пометка ✕" else "Режим: Закраска"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val boardDim = minOf(maxWidth, maxHeight, 390.dp)
                    val clueWeight = if (n >= 7) 1.5f else 1.35f
                    val colClueH = (boardDim * 0.23f).coerceIn(58.dp, 88.dp)
                    val gridArea = boardDim - colClueH
                    val rowClueW = (boardDim * 0.23f).coerceIn(58.dp, 88.dp)
                    val cellDim = ((boardDim - rowClueW - 12.dp) / n).coerceAtMost((gridArea - 12.dp) / n)
                    val actualGridSide = cellDim * n

                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top row: corner + column clues
                        Row(
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(rowClueW)
                                    .height(colClueH)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                AutoResizeText(
                                    text = "${n}×$n",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = accent
                                )
                            }

                            Row(modifier = Modifier.width(actualGridSide)) {
                                for (c in 0 until n) {
                                    val satisfied = colSatisfied[c]
                                    Column(
                                        modifier = Modifier
                                            .width(cellDim)
                                            .height(colClueH)
                                            .padding(horizontal = 1.dp, vertical = 2.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (satisfied) NeuroEmerald.copy(alpha = 0.16f)
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                            ),
                                        verticalArrangement = Arrangement.Bottom,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        puzzle.colClues[c].forEach { num ->
                                            AutoResizeText(
                                                text = "$num",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = if (n >= 7) 10.sp else 11.sp
                                                ),
                                                color = if (satisfied) NeuroEmerald else MaterialTheme.colorScheme.onSurface,
                                                minFontSize = 7.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Rows: row clue + grid cells
                        for (r in 0 until n) {
                            val satisfied = rowSatisfied[r]
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    modifier = Modifier
                                        .width(rowClueW)
                                        .height(cellDim)
                                        .padding(horizontal = 2.dp, vertical = 1.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (satisfied) NeuroEmerald.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        )
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AutoResizeText(
                                        text = puzzle.rowClues[r].joinToString(" "),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (n >= 7) 10.sp else 11.sp
                                        ),
                                        color = if (satisfied) NeuroEmerald else MaterialTheme.colorScheme.onSurface,
                                        minFontSize = 7.sp
                                    )
                                }

                                Row(modifier = Modifier.width(actualGridSide)) {
                                    for (c in 0 until n) {
                                        val idx = r * n + c
                                        val state = board[idx]
                                        val cellBg = when (state) {
                                            1 -> accent
                                            2 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                        }
                                        val cellBorder = when {
                                            state == 1 -> accent
                                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(cellDim)
                                                .padding(1.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(cellBg)
                                                .border(1.dp, cellBorder, RoundedCornerShape(5.dp))
                                                .clickable(enabled = !finished) {
                                                    val nextVal = if (crossMode) {
                                                        if (state == 2) 0 else 2
                                                    } else {
                                                        if (state == 1) 0 else 1
                                                    }
                                                    val nextBoard = board.toMutableList().apply {
                                                        this[idx] = nextVal
                                                    }.toList()
                                                    board = nextBoard
                                                    checkCompletion(nextBoard)
                                                }
                                                .testTag("nonogram_cell_${r}_$c"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (state == 2) {
                                                Text(
                                                    text = "✕",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                }

                // Bottom tool bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { crossMode = !crossMode },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("nonogram_mode_toggle"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (crossMode) MaterialTheme.colorScheme.secondary else accent
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(
                            imageVector = if (crossMode) Icons.Filled.Close else Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(if (crossMode) "Пометка ✕" else "Закрасить")
                    }

                    OutlinedButton(
                        onClick = {
                            if (finished) return@OutlinedButton
                            val candidates = board.indices.filter { idx ->
                                val want = if (puzzle.solution[idx]) 1 else 2
                                (puzzle.solution[idx] && board[idx] != 1) || (!puzzle.solution[idx] && board[idx] == 1)
                            }
                            if (candidates.isNotEmpty()) {
                                val pick = candidates.first()
                                hintsUsed++
                                val nextBoard = board.toMutableList().apply {
                                    this[pick] = if (puzzle.solution[pick]) 1 else 2
                                }.toList()
                                board = nextBoard
                                checkCompletion(nextBoard)
                            }
                        },
                        enabled = !finished,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("nonogram_hint"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        AutoResizeText("Подсказка")
                    }

                    OutlinedButton(
                        onClick = { board = List(n * n) { 0 } },
                        enabled = !finished,
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("nonogram_clear"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        AutoResizeText("Сброс")
                    }
                }
            }

            if (finished && isSolved) {
                LevelResultOverlay(
                    won = true,
                    stars = stars,
                    score = score,
                    durationMs = elapsedMs,
                    level = level,
                    accentColor = accent,
                    message = "Рисунок ${n}×$n открыт!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
