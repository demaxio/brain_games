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
import androidx.compose.material.icons.filled.GridView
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class FitPiece(
    val cells: List<Pair<Int, Int>>,
    val color: Color
) {
    val rows: Int get() = (cells.maxOfOrNull { it.first } ?: 0) + 1
    val cols: Int get() = (cells.maxOfOrNull { it.second } ?: 0) + 1
}

private val FIT_SHAPES: List<List<Pair<Int, Int>>> = listOf(
    listOf(0 to 0),                                         // 1x1
    listOf(0 to 0, 0 to 1),                                 // 1x2
    listOf(0 to 0, 1 to 0),                                 // 2x1
    listOf(0 to 0, 0 to 1, 0 to 2),                         // 1x3
    listOf(0 to 0, 1 to 0, 2 to 0),                         // 3x1
    listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1),                 // 2x2
    listOf(0 to 0, 1 to 0, 1 to 1),                         // small L
    listOf(0 to 0, 0 to 1, 1 to 1),                         // small L mirrored
    listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1),                 // L
    listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1),                 // T
    listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2),                 // Z
    listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3)                  // 1x4
)

private val FIT_COLORS = listOf(
    Color(0xFF06B6D4),
    Color(0xFFF59E0B),
    Color(0xFF10B981),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
    Color(0xFF3B82F6)
)

private fun randomFitTray(rng: Random, level: Int): List<FitPiece?> {
    val maxIdx = if (level <= 12) 8 else FIT_SHAPES.size
    return List(3) {
        val shape = FIT_SHAPES[rng.nextInt(maxIdx)]
        val color = FIT_COLORS[rng.nextInt(FIT_COLORS.size)]
        FitPiece(shape, color)
    }
}

private fun canPlaceFitPiece(board: List<Color?>, size: Int, piece: FitPiece, anchorR: Int, anchorC: Int): Boolean {
    return piece.cells.all { (dr, dc) ->
        val r = anchorR + dr
        val c = anchorC + dc
        r in 0 until size && c in 0 until size && board[r * size + c] == null
    }
}

private fun anyPieceFits(board: List<Color?>, size: Int, tray: List<FitPiece?>): Boolean {
    return tray.filterNotNull().any { piece ->
        (0 until size).any { r ->
            (0 until size).any { c -> canPlaceFitPiece(board, size, piece, r, c) }
        }
    }
}

@Composable
fun BlockFitGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.BLOCK_FIT
    val accent = game.domain.accentColor
    val gridSize = if (level <= 18) 7 else 8
    val targetScore = 160 + level * 22

    var runKey by remember(level) { mutableIntStateOf(0) }
    val rng = remember(level, runKey) { Random(level * 3571 + runKey * 97) }
    var board by remember(level, runKey) {
        val init = MutableList<Color?>(gridSize * gridSize) { null }
        val prefill = (level / 6).coerceAtMost(8)
        repeat(prefill) {
            val idx = rng.nextInt(init.size)
            init[idx] = Color(0xFF475569)
        }
        mutableStateOf(init.toList())
    }
    var tray by remember(level, runKey) { mutableStateOf(randomFitTray(rng, level)) }
    var selectedTrayIdx by remember(level, runKey) { mutableIntStateOf(0) }
    var linesCleared by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }
    var statusTip by remember(level, runKey) { mutableStateOf<String?>("Выберите фигуру ниже и нажмите на клетку поля") }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val activePiece = tray.getOrNull(selectedTrayIdx) ?: tray.firstOrNull { it != null }
    val stars = when {
        !won -> 0
        linesCleared >= 3 && elapsedMs < 90_000L -> 3
        linesCleared >= 1 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Цель: $score/$targetScore • Линии: $linesCleared",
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.GridView, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = statusTip ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    val boardDim = minOf(maxWidth, maxHeight, 360.dp)
                    Column(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (r in 0 until gridSize) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                for (c in 0 until gridSize) {
                                    val cellColor = board[r * gridSize + c]
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(cellColor ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                            .clickable(enabled = !finished && activePiece != null) {
                                                val piece = activePiece ?: return@clickable
                                                val idxInTray = tray.indexOf(piece)
                                                if (canPlaceFitPiece(board, gridSize, piece, r, c)) {
                                                    val nextBoard = board.toMutableList()
                                                    piece.cells.forEach { (dr, dc) ->
                                                        nextBoard[(r + dr) * gridSize + (c + dc)] = piece.color
                                                    }

                                                    // Check full rows and columns
                                                    val fullRows = (0 until gridSize).filter { row ->
                                                        (0 until gridSize).all { col -> nextBoard[row * gridSize + col] != null }
                                                    }
                                                    val fullCols = (0 until gridSize).filter { col ->
                                                        (0 until gridSize).all { row -> nextBoard[row * gridSize + col] != null }
                                                    }
                                                    fullRows.forEach { row ->
                                                        for (col in 0 until gridSize) nextBoard[row * gridSize + col] = null
                                                    }
                                                    fullCols.forEach { col ->
                                                        for (row in 0 until gridSize) nextBoard[row * gridSize + col] = null
                                                    }

                                                    val clearedNow = fullRows.size + fullCols.size
                                                    linesCleared += clearedNow
                                                    val gained = piece.cells.size * 12 + clearedNow * clearedNow * 55
                                                    val newScore = score + gained
                                                    score = newScore
                                                    board = nextBoard.toList()
                                                    statusTip = if (clearedNow > 0) "Линий очищено: +$clearedNow! (+$gained)" else "Фигура размещена (+$gained)"

                                                    val nextTray = tray.toMutableList()
                                                    if (idxInTray >= 0) nextTray[idxInTray] = null
                                                    val refreshedTray = if (nextTray.all { it == null }) randomFitTray(rng, level) else nextTray.toList()
                                                    tray = refreshedTray
                                                    val firstAvail = refreshedTray.indexOfFirst { it != null }
                                                    if (firstAvail >= 0) selectedTrayIdx = firstAvail

                                                    if (newScore >= targetScore) {
                                                        finished = true
                                                        won = true
                                                        if (!resultRecorded) {
                                                            resultRecorded = true
                                                            val s = when {
                                                                linesCleared >= 3 && elapsedMs < 90_000L -> 3
                                                                linesCleared >= 1 -> 2
                                                                else -> 1
                                                            }
                                                            onResult(s, newScore, elapsedMs)
                                                        }
                                                    } else if (!anyPieceFits(nextBoard, gridSize, refreshedTray)) {
                                                        finished = true
                                                        won = false
                                                        if (!resultRecorded) {
                                                            resultRecorded = true
                                                            onResult(0, newScore, elapsedMs)
                                                        }
                                                    }
                                                } else {
                                                    statusTip = "Сюда фигура не помещается!"
                                                }
                                            }
                                            .testTag("fit_cell_${r}_$c")
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom tray of 3 pieces
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    tray.forEachIndexed { idx, piece ->
                        val isSelected = piece != null && (idx == selectedTrayIdx || tray[selectedTrayIdx] == null)
                        Surface(
                            onClick = { if (piece != null) selectedTrayIdx = idx },
                            enabled = piece != null && !finished,
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .weight(1f)
                                .height(84.dp)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .testTag("fit_tray_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                if (piece != null) {
                                    val blockSize = 13.dp
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        for (pr in 0 until piece.rows) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                for (pc in 0 until piece.cols) {
                                                    val filled = (pr to pc) in piece.cells
                                                    Box(
                                                        modifier = Modifier
                                                            .size(blockSize)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(if (filled) piece.color else Color.Transparent)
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

            if (finished) {
                LevelResultOverlay(
                    won = won,
                    stars = stars,
                    score = score,
                    durationMs = elapsedMs,
                    level = level,
                    accentColor = accent,
                    message = if (won) "Цель $targetScore очков достигнута!" else "Нет свободного места для оставшихся фигур",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
