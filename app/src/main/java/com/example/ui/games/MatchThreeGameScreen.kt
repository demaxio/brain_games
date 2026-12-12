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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.components.LocalGameRestartCount
import com.example.ui.theme.NeuroAmber
import com.example.ui.theme.NeuroCyan
import com.example.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private const val CRATE_TYPE = -2

private data class GemVisual(
    val color: Color,
    val icon: ImageVector
)

private data class GemPiece(
    val id: Long,
    val type: Int,
    val row: Int,
    val col: Int,
    val isBomb: Boolean = false
)

private val GEM_TYPES = listOf(
    GemVisual(Color(0xFFEF4444), Icons.Filled.Favorite),
    GemVisual(Color(0xFF06B6D4), Icons.Filled.Hexagon),
    GemVisual(Color(0xFFF59E0B), Icons.Filled.Star),
    GemVisual(Color(0xFF10B981), Icons.Filled.Circle),
    GemVisual(Color(0xFF8B5CF6), Icons.Filled.Bolt),
    GemVisual(Color(0xFFEC4899), Icons.Filled.ChangeHistory)
)

private fun findMatchRuns(board: IntArray, size: Int): List<List<Int>> {
    val runs = mutableListOf<List<Int>>()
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
                runs.add((c until end).map { k -> r * size + k })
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
                runs.add((r until end).map { k -> k * size + c })
            }
            r = end
        }
    }
    return runs
}

private fun findMatches(board: IntArray, size: Int): Set<Int> {
    return findMatchRuns(board, size).flatten().toSet()
}

private fun canSwapCells(board: IntArray, ice: IntArray, idxA: Int, idxB: Int): Boolean {
    return board[idxA] >= 0 && board[idxB] >= 0 && ice[idxA] < 2 && ice[idxB] < 2
}

private fun hasAnyValidSwap(board: IntArray, ice: IntArray, size: Int): Boolean {
    for (r in 0 until size) {
        for (c in 0 until size) {
            val idx = r * size + c
            if (c + 1 < size && canSwapCells(board, ice, idx, idx + 1)) {
                val copy = board.copyOf()
                val tmp = copy[idx]
                copy[idx] = copy[idx + 1]
                copy[idx + 1] = tmp
                if (findMatches(copy, size).isNotEmpty()) return true
            }
            if (r + 1 < size && canSwapCells(board, ice, idx, idx + size)) {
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

private fun generateInitialIce(level: Int, size: Int, rng: Random): IntArray {
    val ice = IntArray(size * size)
    if (level < 4) return ice
    val count = when {
        level <= 13 -> 3
        level <= 26 -> 5
        level <= 54 -> 8 + (level - 27) / 9
        else -> (12 + (level - 55) / 6).coerceAtMost(18)
    }
    val candidates = (size until size * size).shuffled(rng)
    for (idx in candidates.take(count)) {
        ice[idx] = when {
            level >= 55 -> if (rng.nextInt(2) == 0) 2 else 1
            level >= 27 -> if (rng.nextInt(3) == 0) 2 else 1
            else -> 1
        }
    }
    return ice
}

private fun generateMatch3Board(size: Int, numColors: Int, level: Int, ice: IntArray, rng: Random): IntArray {
    val board = IntArray(size * size)
    val cratePositions = if (level >= 15) {
        val count = when {
            level <= 26 -> 1
            level <= 54 -> 3
            else -> 5
        }
        (0 until size * size)
            .filter { idx ->
                val r = idx / size
                val c = idx % size
                r in 2..(size - 2) && c in 1..(size - 2) && ice[idx] == 0
            }
            .shuffled(rng)
            .take(count)
            .toSet()
    } else {
        emptySet()
    }

    do {
        for (r in 0 until size) {
            for (c in 0 until size) {
                val idx = r * size + c
                if (idx in cratePositions) {
                    board[idx] = CRATE_TYPE
                    continue
                }
                val forbidden = mutableSetOf<Int>()
                if (c >= 2 && board[idx - 1] == board[idx - 2] && board[idx - 1] >= 0) {
                    forbidden.add(board[idx - 1])
                }
                if (r >= 2 && board[(r - 1) * size + c] == board[(r - 2) * size + c] && board[(r - 1) * size + c] >= 0) {
                    forbidden.add(board[(r - 1) * size + c])
                }
                val allowed = (0 until numColors).filter { it !in forbidden }
                board[idx] = allowed[rng.nextInt(allowed.size)]
            }
        }
    } while (!hasAnyValidSwap(board, ice, size))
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
    val gridSize = when {
        level <= 26 -> 6
        level <= 54 -> 7
        else -> 8
    }
    val numColors = if (level <= 26) 5 else 6
    val maxMoves = when {
        level <= 26 -> 18 + level / 6
        level <= 54 -> 22 + (level - 26) / 7
        else -> 25 + (level - 54) / 6
    }
    val targetScore = when {
        level <= 26 -> 360 + level * 22
        level <= 54 -> 960 + (level - 26) * 34
        else -> 1950 + (level - 54) * 45
    }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    val rng = remember(level, runKey) { Random(level * 2749 + runKey * 61) }
    var iceGrid by remember(level, runKey) { mutableStateOf(generateInitialIce(level, gridSize, rng)) }
    val initialHadIce = remember(level, runKey) { iceGrid.any { it > 0 } }
    var nextPieceId by remember(level, runKey) { mutableLongStateOf(1L) }
    var pieces by remember(level, runKey) {
        val initial = generateMatch3Board(gridSize, numColors, level, iceGrid, rng)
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

    val remainingIce = remember(iceGrid) { iceGrid.count { it > 0 } }
    val remainingCrates = remember(pieces) { pieces.count { it.type == CRATE_TYPE } }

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

        pieces = swapPositions(pieces, posA, posB, gridSize)
        delay(210L)

        val afterSwapBoard = toBoardArray(pieces, gridSize)
        if (findMatches(afterSwapBoard, gridSize).isEmpty()) {
            pieces = swapPositions(pieces, posA, posB, gridSize)
            delay(210L)
            feedback = "Нет линии из 3 одинаковых — выберите другой ход"
            isAnimating = false
            pendingSwap = null
            return@LaunchedEffect
        }

        var curPieces = pieces
        var curIce = iceGrid.copyOf()
        var combo = 1
        var curScore = score

        while (true) {
            val grid = toBoardArray(curPieces, gridSize)
            val runs = findMatchRuns(grid, gridSize)
            if (runs.isEmpty()) break

            val matchedIndices = runs.flatten().toMutableSet()

            // Create bomb gem on 4+ crystal run if no bomb already consumed there
            var bombSpawnIdx: Int? = null
            var bombSpawnType = 0
            val longRun = runs.firstOrNull { it.size >= 4 }
            if (longRun != null) {
                val anchor = if (posB in longRun) posB else if (posA in longRun) posA else longRun[longRun.size / 2]
                val anchorPiece = curPieces.firstOrNull { it.row * gridSize + it.col == anchor }
                if (anchorPiece != null && anchorPiece.type >= 0 && !anchorPiece.isBomb) {
                    bombSpawnIdx = anchor
                    bombSpawnType = anchorPiece.type
                }
            }

            // Detonate any matched bomb gems (3x3 blast)
            val explodedIndices = mutableSetOf<Int>()
            val queue = ArrayDeque(matchedIndices)
            val seenBombs = mutableSetOf<Int>()
            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val p = curPieces.firstOrNull { it.row * gridSize + it.col == idx }
                if (p != null && p.isBomb && seenBombs.add(idx)) {
                    val br = idx / gridSize
                    val bc = idx % gridSize
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            val nr = br + dr
                            val nc = bc + dc
                            if (nr in 0 until gridSize && nc in 0 until gridSize) {
                                val nIdx = nr * gridSize + nc
                                explodedIndices.add(nIdx)
                                val np = curPieces.firstOrNull { it.row * gridSize + it.col == nIdx }
                                if (np != null && np.isBomb && nIdx !in seenBombs) {
                                    queue.addLast(nIdx)
                                }
                            }
                        }
                    }
                }
            }

            // Orthogonal crates adjacent to normal matched cells also smash!
            val smashedCrates = mutableSetOf<Int>()
            matchedIndices.forEach { mIdx ->
                val mr = mIdx / gridSize
                val mc = mIdx % gridSize
                listOf(
                    (mr - 1) to mc,
                    (mr + 1) to mc,
                    mr to (mc - 1),
                    mr to (mc + 1)
                ).forEach { (nr, nc) ->
                    if (nr in 0 until gridSize && nc in 0 until gridSize) {
                        val nIdx = nr * gridSize + nc
                        if (grid[nIdx] == CRATE_TYPE) smashedCrates.add(nIdx)
                    }
                }
            }

            val allClearedIndices = (matchedIndices + explodedIndices + smashedCrates).toMutableSet()
            if (bombSpawnIdx != null) {
                allClearedIndices.remove(bombSpawnIdx)
            }

            // Melt ice on matched/exploded cells
            var meltedCount = 0
            (matchedIndices + explodedIndices).forEach { i ->
                if (curIce[i] > 0) {
                    curIce[i] = (curIce[i] - 1).coerceAtLeast(0)
                    meltedCount++
                }
            }
            iceGrid = curIce.copyOf()

            val gained = allClearedIndices.size * 25 * combo + meltedCount * 40 + smashedCrates.size * 55
            curScore += gained
            score = curScore
            feedback = when {
                seenBombs.isNotEmpty() -> "Взрыв бомбы! +$gained"
                bombSpawnIdx != null -> "Создана бомба 3×3! +$gained"
                combo > 1 -> "Каскад ×$combo! +$gained очков"
                meltedCount > 0 -> "Лёд расколот! +$gained"
                else -> "Комбинация! +$gained очков"
            }
            combo++

            val clearedCoords = allClearedIndices.map { (it / gridSize) to (it % gridSize) }.toSet()
            clearingIds = curPieces.filter { (it.row to it.col) in clearedCoords }.map { it.id }.toSet()
            delay(200L)
            clearingIds = emptySet()

            // Transform bomb spawn cell if applicable
            val afterBombPieces = if (bombSpawnIdx != null) {
                val br = bombSpawnIdx / gridSize
                val bc = bombSpawnIdx % gridSize
                curPieces.map { p ->
                    if (p.row == br && p.col == bc) p.copy(type = bombSpawnType, isBomb = true) else p
                }
            } else {
                curPieces
            }

            // Drop existing crystals/crates and spawn new ones above the top edge
            val spawnState = mutableListOf<GemPiece>()
            val landedState = mutableListOf<GemPiece>()
            for (c in 0 until gridSize) {
                val survivors = afterBombPieces
                    .filter { it.col == c && (it.row to it.col) !in clearedCoords }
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

            pieces = spawnState
            delay(24L)
            curPieces = landedState
            pieces = curPieces
            delay(340L)
        }

        val nextMoves = movesLeft - 1
        movesLeft = nextMoves
        val iceLeftNow = curIce.count { it > 0 }

        if (curScore >= targetScore && iceLeftNow == 0) {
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
        } else if (curScore >= targetScore && iceLeftNow > 0) {
            feedback = "Очки набраны — осталось разбить лёд: $iceLeftNow"
            if (nextMoves <= 0) {
                finished = true
                won = false
                if (!resultRecorded) {
                    resultRecorded = true
                    onResult(0, curScore, elapsedMs)
                }
            } else if (!hasAnyValidSwap(toBoardArray(curPieces, gridSize), curIce, gridSize)) {
                noMovesDialog = true
                feedback = "На поле не осталось возможных ходов"
            }
        } else if (nextMoves <= 0) {
            finished = true
            won = false
            if (!resultRecorded) {
                resultRecorded = true
                onResult(0, curScore, elapsedMs)
            }
        } else if (!hasAnyValidSwap(toBoardArray(curPieces, gridSize), curIce, gridSize)) {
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
        statusBadge = if (initialHadIce) {
            "Счёт: $score/$targetScore • Лёд: $remainingIce • Ходы: $movesLeft"
        } else {
            "Цель: $score/$targetScore • Ходы: $movesLeft"
        },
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
                    if (initialHadIce || remainingCrates > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            if (initialHadIce) {
                                Surface(color = NeuroCyan.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        "Лёд: $remainingIce",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NeuroCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            if (remainingCrates > 0) {
                                Surface(color = NeuroAmber.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        "Ящики: $remainingCrates",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NeuroAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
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
                        // Subtle grid background slots + ice layer indicator
                        for (r in 0 until gridSize) {
                            for (c in 0 until gridSize) {
                                val slotIdx = r * gridSize + c
                                val iceLevel = iceGrid[slotIdx]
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
                                        .background(
                                            when (iceLevel) {
                                                2 -> Color(0xFF0EA5E9).copy(alpha = 0.42f)
                                                1 -> Color(0xFF38BDF8).copy(alpha = 0.24f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                            }
                                        )
                                        .then(
                                            if (iceLevel > 0) {
                                                Modifier.border(
                                                    width = if (iceLevel == 2) 2.dp else 1.2.dp,
                                                    color = Color(0xFF7DD3FC),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                            } else Modifier
                                        )
                                )
                            }
                        }

                        // Animated crystal pieces + destructible crates + bombs
                        pieces.forEach { piece ->
                            key(piece.id) {
                                val idx = piece.row * gridSize + piece.col
                                val isCrate = piece.type == CRATE_TYPE
                                val iceHere = if (idx in iceGrid.indices) iceGrid[idx] else 0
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

                                if (isCrate) {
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
                                            .background(Color(0xFF78350F).copy(alpha = 0.85f))
                                            .border(2.dp, NeuroAmber.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                                            .testTag("match3_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.GridView,
                                            contentDescription = "Ящик",
                                            tint = NeuroAmber,
                                            modifier = Modifier.size((cellSize * 0.56f).coerceIn(16.dp, 26.dp))
                                        )
                                    }
                                } else {
                                    val gem = GEM_TYPES[piece.type.coerceIn(0, GEM_TYPES.lastIndex)]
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
                                                width = if (isSelected || piece.isBomb) 2.5.dp else 1.dp,
                                                color = when {
                                                    isSelected -> Color.White
                                                    piece.isBomb -> StarGold
                                                    iceHere == 2 -> Color(0xFF38BDF8)
                                                    else -> gem.color.copy(alpha = 0.45f)
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable(
                                                enabled = !finished && !isAnimating && !noMovesDialog && piece.row >= 0 && iceHere < 2
                                            ) {
                                                val prev = selectedCell
                                                if (prev == null) {
                                                    selectedCell = idx
                                                } else if (prev == idx) {
                                                    selectedCell = null
                                                } else {
                                                    val pr = prev / gridSize
                                                    val pc = prev % gridSize
                                                    if (abs(pr - piece.row) + abs(pc - piece.col) == 1 && iceGrid[prev] < 2) {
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
                                        if (piece.isBomb) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(3.dp)
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(StarGold)
                                            )
                                        }
                                        if (iceHere == 2) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(3.dp)
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF7DD3FC))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AutoResizeText(
                    text = if (initialHadIce) {
                        "Осталось ходов: $movesLeft • Цель: $targetScore • Расколите весь лёд!"
                    } else {
                        "Осталось ходов: $movesLeft • Цель: $targetScore • 4 в ряд = Бомба 3×3"
                    },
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

