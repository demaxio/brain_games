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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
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
import com.example.ui.components.LocalGameRestartCount
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class SudokuPuzzle(
    val size: Int,
    val boxRows: Int,
    val boxCols: Int,
    val givens: IntArray,
    val solution: IntArray
)

private fun generateSudokuPuzzle(level: Int, runKey: Int = 0): SudokuPuzzle {
    val (size, boxRows, boxCols, clues) = when (level) {
        in 1..26 -> listOf(4, 2, 2, (12 - (level - 1) / 4).coerceAtLeast(6))
        in 27..54 -> listOf(6, 2, 3, (24 - (level - 27) * 9 / 27).coerceAtLeast(15))
        else -> listOf(9, 3, 3, (50 - (level - 55) * 24 / 25).coerceAtLeast(25))
    }

    val rng = Random(level * 7919 + size * 131 + runKey * 997)
    // Base valid Latin pattern with box shifts: ((r * boxCols + r / boxRows + c) % size) + 1
    val grid = Array(size) { r ->
        IntArray(size) { c ->
            ((r * boxCols + r / boxRows + c) % size) + 1
        }
    }

    // Permute digits 1..size
    val digits = (1..size).shuffled(rng)
    for (r in 0 until size) {
        for (c in 0 until size) {
            grid[r][c] = digits[grid[r][c] - 1]
        }
    }

    // Permute rows within bands and bands themselves
    val rowOrder = mutableListOf<Int>()
    val bandIndices = (0 until (size / boxRows)).shuffled(rng)
    for (b in bandIndices) {
        val inner = (0 until boxRows).shuffled(rng)
        for (i in inner) rowOrder.add(b * boxRows + i)
    }

    val colOrder = mutableListOf<Int>()
    val stackIndices = (0 until (size / boxCols)).shuffled(rng)
    for (s in stackIndices) {
        val inner = (0 until boxCols).shuffled(rng)
        for (i in inner) colOrder.add(s * boxCols + i)
    }

    val solution = IntArray(size * size)
    for (r in 0 until size) {
        for (c in 0 until size) {
            solution[r * size + c] = grid[rowOrder[r]][colOrder[c]]
        }
    }

    val givens = solution.copyOf()
    val indicesToClear = (0 until size * size).shuffled(rng).take((size * size - clues).coerceAtLeast(2))
    for (idx in indicesToClear) {
        givens[idx] = 0
    }

    return SudokuPuzzle(size, boxRows, boxCols, givens, solution)
}

@Composable
fun SudokuGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.SUDOKU
    val accent = game.domain.accentColor

    val initialRunKey = LocalGameRestartCount.current
    var runKey by remember(level) { mutableIntStateOf(initialRunKey) }
    val puzzle = remember(level, runKey) { generateSudokuPuzzle(level, runKey) }

    var board by remember(level, runKey) { mutableStateOf(puzzle.givens.copyOf()) }
    var notes by remember(level, runKey) { mutableStateOf(Array(puzzle.size * puzzle.size) { emptySet<Int>() }) }
    var selectedCell by remember(level, runKey) { mutableIntStateOf(-1) }
    var notesMode by remember(level, runKey) { mutableStateOf(false) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var hintsUsed by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val won = remember(board, finished, level, runKey) {
        finished && board.indices.all { board[it] == puzzle.solution[it] }
    }

    val score = remember(elapsedMs, mistakes, hintsUsed, won) {
        if (!won) 0 else {
            val base = 1000 + level * 40
            val penalty = mistakes * 90 + hintsUsed * 120 + (elapsedMs / 1000L).toInt() * 3
            (base - penalty).coerceAtLeast(200)
        }
    }
    val stars = remember(mistakes, hintsUsed, elapsedMs, won) {
        when {
            !won -> 0
            mistakes == 0 && hintsUsed == 0 && elapsedMs < 180_000L -> 3
            mistakes <= 2 && hintsUsed <= 1 -> 2
            else -> 1
        }
    }

    fun checkCompletion(newBoard: IntArray) {
        if (newBoard.indices.all { newBoard[it] == puzzle.solution[it] }) {
            finished = true
            if (!resultRecorded) {
                resultRecorded = true
                val s = when {
                    mistakes == 0 && hintsUsed == 0 && elapsedMs < 180_000L -> 3
                    mistakes <= 2 && hintsUsed <= 1 -> 2
                    else -> 1
                }
                val finalScore = (1000 + level * 40 - mistakes * 90 - hintsUsed * 120 - (elapsedMs / 1000L).toInt() * 3)
                    .coerceAtLeast(200)
                onResult(s, finalScore, elapsedMs)
            }
        }
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Сетка ${puzzle.size}×${puzzle.size} • Ошибки: $mistakes",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Sudoku Grid
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val gridSizeDp = minOf(maxWidth, maxHeight, 440.dp)
                    val size = puzzle.size
                    Column(
                        modifier = Modifier
                            .size(gridSizeDp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(2.dp, accent, RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        for (r in 0 until size) {
                            Row(modifier = Modifier.weight(1f)) {
                                for (c in 0 until size) {
                                    val idx = r * size + c
                                    val isGiven = puzzle.givens[idx] != 0
                                    val value = board[idx]
                                    val isSelected = idx == selectedCell
                                    val selR = if (selectedCell >= 0) selectedCell / size else -1
                                    val selC = if (selectedCell >= 0) selectedCell % size else -1
                                    val sameBox = selectedCell >= 0 &&
                                        (r / puzzle.boxRows == selR / puzzle.boxRows) &&
                                        (c / puzzle.boxCols == selC / puzzle.boxCols)
                                    val sameGroup = selectedCell >= 0 && (r == selR || c == selC || sameBox)
                                    val sameDigit = selectedCell >= 0 && value != 0 && value == board[selectedCell]
                                    val isConflict = value != 0 && value != puzzle.solution[idx]

                                    val cellBg = when {
                                        isSelected -> accent.copy(alpha = 0.36f)
                                        isConflict -> MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                                        sameDigit -> accent.copy(alpha = 0.20f)
                                        sameGroup -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                        else -> Color.Transparent
                                    }

                                    val rightThick = (c + 1) % puzzle.boxCols == 0 && c < size - 1
                                    val bottomThick = (r + 1) % puzzle.boxRows == 0 && r < size - 1

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(cellBg)
                                            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                                            .clickable(enabled = !finished) { selectedCell = idx }
                                            .testTag("sudoku_cell_${r}_$c"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (rightThick) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.CenterEnd)
                                                    .width(2.dp)
                                                    .fillMaxSize()
                                                    .background(accent.copy(alpha = 0.7f))
                                            )
                                        }
                                        if (bottomThick) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .height(2.dp)
                                                    .fillMaxSize()
                                                    .background(accent.copy(alpha = 0.7f))
                                            )
                                        }

                                        if (value != 0) {
                                            Text(
                                                text = "$value",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = when (size) {
                                                        4 -> 24.sp
                                                        6 -> 19.sp
                                                        else -> 16.sp
                                                    },
                                                    fontWeight = if (isGiven) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = when {
                                                    isConflict -> MaterialTheme.colorScheme.error
                                                    isGiven -> MaterialTheme.colorScheme.onSurface
                                                    else -> accent
                                                }
                                            )
                                        } else if (notes[idx].isNotEmpty()) {
                                            // Structured mini-grid for pencil marks
                                            val noteCols = if (size == 4) 2 else 3
                                            val noteRows = (size + noteCols - 1) / noteCols
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(2.dp),
                                                verticalArrangement = Arrangement.SpaceEvenly
                                            ) {
                                                for (nr in 0 until noteRows) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .weight(1f),
                                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        for (nc in 0 until noteCols) {
                                                            val cand = nr * noteCols + nc + 1
                                                            Box(
                                                                modifier = Modifier.weight(1f),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                if (cand <= size && cand in notes[idx]) {
                                                                    Text(
                                                                        text = "$cand",
                                                                        fontSize = when (size) {
                                                                            4 -> 11.sp
                                                                            6 -> 9.sp
                                                                            else -> 7.sp
                                                                        },
                                                                        lineHeight = 9.sp,
                                                                        fontFamily = JetBrainsMonoFontFamily,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = accent,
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
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (notesMode) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AutoResizeText(
                            text = "Режим карандаша: нажмите на цифры, чтобы добавить пометки",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                } else {
                    Spacer(Modifier.height(4.dp))
                }

                // Tools Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { notesMode = !notesMode },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sudoku_notes_toggle"),
                        contentPadding = CompactButtonPadding,
                        colors = if (notesMode) ButtonDefaults.outlinedButtonColors(
                            containerColor = accent,
                            contentColor = Color.White
                        ) else ButtonDefaults.outlinedButtonColors()
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        AutoResizeText(
                            text = if (notesMode) "Карандаш ✓" else "Карандаш",
                            fontWeight = if (notesMode) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (selectedCell >= 0 && puzzle.givens[selectedCell] == 0) {
                                val next = board.copyOf()
                                next[selectedCell] = 0
                                board = next
                                val nextNotes = notes.copyOf()
                                nextNotes[selectedCell] = emptySet()
                                notes = nextNotes
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sudoku_erase_button"),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        AutoResizeText("Стереть")
                    }
                    OutlinedButton(
                        onClick = {
                            val targetIdx = if (selectedCell >= 0 && board[selectedCell] != puzzle.solution[selectedCell]) {
                                selectedCell
                            } else {
                                board.indices.firstOrNull { board[it] != puzzle.solution[it] } ?: -1
                            }
                            if (targetIdx >= 0) {
                                hintsUsed++
                                val next = board.copyOf()
                                next[targetIdx] = puzzle.solution[targetIdx]
                                board = next
                                val nextNotes = notes.copyOf()
                                nextNotes[targetIdx] = emptySet()
                                notes = nextNotes
                                selectedCell = targetIdx
                                checkCompletion(next)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sudoku_hint_button"),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        AutoResizeText("Подсказка")
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Number Pad
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val activeCellNotes = if (selectedCell >= 0) notes[selectedCell] else emptySet()
                    for (num in 1..puzzle.size) {
                        val remaining = puzzle.size - board.count { it == num }
                        val isMarkedInNote = notesMode && num in activeCellNotes
                        Surface(
                            onClick = {
                                if (selectedCell >= 0 && puzzle.givens[selectedCell] == 0 && !finished) {
                                    if (notesMode) {
                                        // If cell currently holds a digit, clear it first before toggling note
                                        if (board[selectedCell] != 0) {
                                            val cleared = board.copyOf()
                                            cleared[selectedCell] = 0
                                            board = cleared
                                        }
                                        val cur = notes[selectedCell]
                                        val nextNotes = notes.copyOf()
                                        nextNotes[selectedCell] = if (num in cur) cur - num else cur + num
                                        notes = nextNotes
                                    } else {
                                        val next = board.copyOf()
                                        next[selectedCell] = num
                                        board = next
                                        val nextNotes = notes.copyOf()
                                        nextNotes[selectedCell] = emptySet()
                                        // Auto-remove placed correct digit from peer row/col/box pencil marks
                                        if (num == puzzle.solution[selectedCell]) {
                                            val s = puzzle.size
                                            val sr = selectedCell / s
                                            val sc = selectedCell % s
                                            for (i in nextNotes.indices) {
                                                val r = i / s
                                                val c = i % s
                                                val sameBox = (r / puzzle.boxRows == sr / puzzle.boxRows) &&
                                                    (c / puzzle.boxCols == sc / puzzle.boxCols)
                                                if ((r == sr || c == sc || sameBox) && num in nextNotes[i]) {
                                                    nextNotes[i] = nextNotes[i] - num
                                                }
                                            }
                                        }
                                        notes = nextNotes
                                        if (num != puzzle.solution[selectedCell]) {
                                            mistakes++
                                        }
                                        checkCompletion(next)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isMarkedInNote -> accent.copy(alpha = 0.24f)
                                notesMode -> accent.copy(alpha = 0.08f)
                                remaining <= 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .border(
                                    width = if (isMarkedInNote || notesMode) 1.5.dp else 1.dp,
                                    color = if (isMarkedInNote) accent
                                    else if (notesMode) accent.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .testTag("sudoku_num_$num")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                AutoResizeText(
                                    text = "$num",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (notesMode) accent else MaterialTheme.colorScheme.onSurface
                                )
                                if (notesMode) {
                                    Text(
                                        text = if (isMarkedInNote) "✓" else "✎",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = accent
                                    )
                                } else if (remaining > 0) {
                                    Text(
                                        text = "$remaining",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                    message = "Ошибок: $mistakes • Подсказок: $hintsUsed",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
