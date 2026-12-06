package com.example.ui.games

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private data class GemVisual(
    val color: Color,
    val icon: ImageVector
)

private data class GemPiece(
    val id: Long,
    val type: Int,
    val row: Int,
    val col: Int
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
    for (r in 0 until size) {
        var c = 0
        while (c < size) {
            val v = board[r * size + c]
            if (v < 0) {
                c++
                continue
            }
            var end = c + 1
            while (end < size && board[r * size + end] == v) end++
            if (end - c >= 3) {
                for (k in c until end) matched.add(r * size + k)
            }
            c = end
        }
    }
    for (c in 0 until size) {
        var r = 0
        while (r < size) {
            val v = board[r * size + c]
            if (v < 0) {
                r++
                continue
            }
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
                val tmp = copy[idx]
                copy[idx] = copy[idx + 1]
                copy[idx + 1] = tmp
                if (findMatches(copy, size).isNotEmpty()) return true
            }
            if (r + 1 < size) {
                val copy = board.copyOf()
                val tmp = copy[idx]
                copy[idx] = copy[idx + size]
                copy[idx + size] = tmp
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

private fun toBoardArray(pieces: List<GemPiece>, size: Int): IntArray {
    val arr = IntArray(size * size) { -1 }
    pieces.forEach { piece ->
        if (piece.row in 0 until size && piece.col in 0 until size) {
            arr[piece.row * size + piece.col] = piece.type
        }
    }
    return arr
}

private fun swapPositions(pieces: List<GemPiece>, posA: Int, posB: Int, size: Int): List<GemPiece> {
    val rA = posA / size
    val cA = posA % size
    val rB = posB / size
    val cB = posB % size
    return pieces.map { piece ->
        when {
            piece.row == rA && piece.col == cA -> piece.copy(row = rB, col = cB)
            piece.row == rB && piece.col == cB -> piece.copy(row = rA, col = cA)
            else -> piece
        }
    }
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
    var nextPieceId by remember(level, runKey) { mutableLongStateOf(1L) }
    var pieces by remember(level, runKey) {
        val initial = generateMatch3Board(gridSize, numColors, rng)
        var idGen = 1L
        val list = buildList {
            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    add(GemPiece(id = idGen++, type = initial[r * gridSize + c], row = r, col = c))
                }
            }
        }
        nextPieceId = idGen
        mutableStateOf(list)
    }
    var clearingIds by remember(level, runKey) { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingSwap by remember(level, runKey) { mutableStateOf<Pair<Int, Int>?>(null) }
    var isAnimating by remember(level, runKey) { mutableStateOf(false) }
    var selectedCell by remember(level, runKey) { mutableStateOf<Int?>(null) }
    var movesLeft by remember(level, runKey) { mutableIntStateOf(maxMoves) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var noMovesDialog by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }
    var feedback by remember(level, runKey) { mutableStateOf("Выберите два соседних кристалла для обмена") }

    LaunchedEffect(level, runKey, finished, noMovesDialog) {
        while (!finished && !noMovesDialog) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    LaunchedEffect(level, runKey, pendingSwap) {
        val swap = pendingSwap ?: return@LaunchedEffect
        isAnimating = true
        val (posA, posB) = swap

        // Animate swap
        pieces = swapPositions(pieces, posA, posB, gridSize)
        delay(210L)

        val afterSwapBoard = toBoardArray(pieces, gridSize)
        if (findMatches(afterSwapBoard, gridSize).isEmpty()) {
            // Invalid move -> bounce back smoothly
            pieces = swapPositions(pieces, posA, posB, gridSize)
            delay(210L)
            feedback = "Нет линии из 3 одинаковых — выберите другой ход"
            isAnimating = false
            pendingSwap = null
            return@LaunchedEffect
        }

        // Resolve cascading matches with animated clearing and falling crystals
        var curPieces = pieces
        var combo = 1
        var curScore = score

        while (true) {
            val grid = toBoardArray(curPieces, gridSize)
            val matchedIndices = findMatches(grid, gridSize)
            if (matchedIndices.isEmpty()) break

            val gained = matchedIndices.size * 25 * combo
            curScore += gained
            score = curScore
            feedback = if (combo > 1) {
                "Каскад ×$combo! +$gained очков"
            } else {
                "Комбинация! +$gained очков"
            }
            combo++

            val matchedCoords = matchedIndices.map { (it / gridSize) to (it % gridSize) }.toSet()
            clearingIds = curPieces.filter { (it.row to it.col) in matchedCoords }.map { it.id }.toSet()
            delay(200L)
            clearingIds = emptySet()

            // Drop existing crystals and spawn new ones above the top edge
            val spawnState = mutableListOf<GemPiece>()
            val landedState = mutableListOf<GemPiece>()
            for (c in 0 until gridSize) {
                val survivors = curPieces
                    .filter { it.col == c && (it.row to it.col) !in matchedCoords }
                    .sortedByDescending { it.row }
                var writeR = gridSize - 1
                survivors.forEach { gem ->
                    val moved = gem.copy(row = writeR)
                    spawnState.add(moved)
                    landedState.add(moved)
                    writeR--
                }
                val spawnCount = writeR + 1
                for (targetR in 0 until spawnCount) {
                    val newId = nextPieceId++
                    val newType = rng.nextInt(numColors)
                    spawnState.add(GemPiece(id = newId, type = newType, row = targetR - spawnCount, col = c))
                    landedState.add(GemPiece(id = newId, type = newType, row = targetR, col = c))
                }
            }

            // First commit spawn coordinates above the board, then animate drop to final coordinates
            pieces = spawnState
            delay(24L)
            curPieces = landedState
            pieces = curPieces
            delay(340L)
        }

        val nextMoves = movesLeft - 1
        movesLeft = nextMoves

        if (curScore >= targetScore) {
            finished = true
            won = true
            if (!resultRecorded) {
                resultRecorded = true
                val finalScore = curScore + nextMoves * 45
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
                onResult(0, curScore, elapsedMs)
            }
        } else if (!hasAnyValidSwap(toBoardArray(curPieces, gridSize), gridSize)) {
            noMovesDialog = true
            feedback = "На поле не осталось возможных ходов"
        }

        isAnimating = false
        pendingSwap = null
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
                    val boardPadding = 6.dp
                    val cellGap = 4.dp
                    val cellSize = (boardDim - boardPadding * 2 - cellGap * (gridSize - 1)) / gridSize
                    val cellStep = cellSize + cellGap
                    val cellStepPx = with(LocalDensity.current) { cellStep.toPx() }

                    Box(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .padding(boardPadding)
                            .clipToBounds()
                    ) {
                        // Subtle grid background slots
                        for (r in 0 until gridSize) {
                            for (c in 0 until gridSize) {
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                x = (c * cellStepPx).roundToInt(),
                                                y = (r * cellStepPx).roundToInt()
                                            )
                                        }
                                        .size(cellSize)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                )
                            }
                        }

                        // Animated crystal pieces
                        pieces.forEach { piece ->
                            key(piece.id) {
                                val gem = GEM_TYPES[piece.type.coerceIn(0, GEM_TYPES.lastIndex)]
                                val idx = piece.row * gridSize + piece.col
                                val isSelected = selectedCell == idx && !isAnimating
                                val isClearing = piece.id in clearingIds

                                val animRow by animateFloatAsState(
                                    targetValue = piece.row.toFloat(),
                                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                                    label = "gem_row"
                                )
                                val animCol by animateFloatAsState(
                                    targetValue = piece.col.toFloat(),
                                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                                    label = "gem_col"
                                )
                                val animScale by animateFloatAsState(
                                    targetValue = if (isClearing) 0.1f else 1f,
                                    animationSpec = tween(durationMillis = 190),
                                    label = "gem_scale"
                                )
                                val animAlpha by animateFloatAsState(
                                    targetValue = if (isClearing) 0f else 1f,
                                    animationSpec = tween(durationMillis = 190),
                                    label = "gem_alpha"
                                )

                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                x = (animCol * cellStepPx).roundToInt(),
                                                y = (animRow * cellStepPx).roundToInt()
                                            )
                                        }
                                        .size(cellSize)
                                        .graphicsLayer {
                                            scaleX = animScale
                                            scaleY = animScale
                                            alpha = animAlpha
                                        }
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(gem.color.copy(alpha = if (isSelected) 0.36f else 0.16f))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) Color.White else gem.color.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable(enabled = !finished && !isAnimating && !noMovesDialog && piece.row >= 0) {
                                            val prev = selectedCell
                                            if (prev == null) {
                                                selectedCell = idx
                                            } else if (prev == idx) {
                                                selectedCell = null
                                            } else {
                                                val pr = prev / gridSize
                                                val pc = prev % gridSize
                                                if (abs(pr - piece.row) + abs(pc - piece.col) == 1) {
                                                    selectedCell = null
                                                    pendingSwap = prev to idx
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
                                        modifier = Modifier.size((cellSize * 0.56f).coerceIn(16.dp, 26.dp))
                                    )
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

            if (noMovesDialog && !finished) {
                AlertDialog(
                    onDismissRequest = {},
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = accent
                        )
                    },
                    title = {
                        AutoResizeText("Нет возможных ходов")
                    },
                    text = {
                        Text(
                            text = "На игровом поле больше невозможно собрать три в ряд. Начните уровень заново.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { runKey++ },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.testTag("match3_no_moves_restart")
                        ) {
                            AutoResizeText("Начать заново")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("match3_no_moves_exit")
                        ) {
                            Text("К уровням", maxLines = 1, softWrap = false)
                        }
                    }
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
