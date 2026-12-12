package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

private val DOT_PALETTE = listOf(
    Color(0xFFEF4444), // Red
    Color(0xFF06B6D4), // Cyan
    Color(0xFF10B981), // Emerald
    Color(0xFFF59E0B), // Amber
    Color(0xFF8B5CF6), // Violet
    Color(0xFFEC4899), // Pink
    Color(0xFFF97316)  // Orange
)

private data class DotPair(
    val colorIndex: Int,
    val start: Pair<Int, Int>,
    val end: Pair<Int, Int>
)

private data class ConnectDotsPuzzle(
    val size: Int,
    val pairs: List<DotPair>
)

private fun generateConnectDotsPuzzle(level: Int): ConnectDotsPuzzle {
    val size = when {
        level <= 26 -> 4
        level <= 54 -> 5
        level <= 67 -> 6
        else -> 7
    }
    val desiredPairs = when {
        level <= 13 -> 3
        level <= 40 -> 4
        level <= 54 -> 5
        level <= 67 -> 6
        else -> 7
    }

    // Build a full Hamiltonian snake on the grid, apply random orthogonal orientation/reflection,
    // and partition into `desiredPairs` disjoint contiguous segments -> 100% guaranteed non-crossing solution!
    val rng = Random(level * 6299 + size * 17)
    val snake = buildList {
        for (r in 0 until size) {
            val cols = if (r % 2 == 0) (0 until size) else (size - 1 downTo 0)
            for (c in cols) add(r to c)
        }
    }

    val rot = rng.nextInt(4)
    val flipX = rng.nextBoolean()
    fun transform(p: Pair<Int, Int>): Pair<Int, Int> {
        var r = p.first
        var c = if (flipX) size - 1 - p.second else p.second
        repeat(rot) {
            val nr = c
            val nc = size - 1 - r
            r = nr
            c = nc
        }
        return r to c
    }

    // Also run randomized pair swaps/rewiring along adjacent edges or clean split cuts
    val totalCells = size * size
    val cuts = mutableListOf(0)
    val minSegLen = 3
    var cursor = 0
    val remainingPairs = desiredPairs
    for (p in 0 until remainingPairs - 1) {
        val pairsLeft = remainingPairs - p
        val maxEnd = totalCells - (pairsLeft - 1) * minSegLen
        val minEnd = cursor + minSegLen
        val cut = if (maxEnd > minEnd) rng.nextInt(minEnd, maxEnd + 1) else minEnd
        cuts.add(cut)
        cursor = cut
    }
    cuts.add(totalCells)

    // Optionally add small bends by shifting internal endpoints on some levels while keeping endpoints distinct
    val pairs = (0 until remainingPairs).map { idx ->
        val seg = snake.subList(cuts[idx], cuts[idx + 1]).map(::transform)
        DotPair(
            colorIndex = idx % DOT_PALETTE.size,
            start = seg.first(),
            end = seg.last()
        )
    }
    return ConnectDotsPuzzle(size, pairs)
}

@Composable
fun ConnectDotsGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.CONNECT_DOTS
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generateConnectDotsPuzzle(level) }
    var paths by remember(level, runKey) { mutableStateOf<Map<Int, List<Pair<Int, Int>>>>(emptyMap()) }
    var activeColor by remember(level, runKey) { mutableStateOf<Int?>(null) }
    var moves by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val endpointMap = remember(puzzle) {
        buildMap {
            puzzle.pairs.forEach { pair ->
                put(pair.start, pair.colorIndex)
                put(pair.end, pair.colorIndex)
            }
        }
    }

    fun isPairComplete(pair: DotPair, path: List<Pair<Int, Int>>?): Boolean {
        if (path == null || path.size < 2) return false
        return (path.first() == pair.start && path.last() == pair.end) ||
            (path.first() == pair.end && path.last() == pair.start)
    }

    val totalCells = puzzle.size * puzzle.size
    val coveredCellsSet = remember(paths) { paths.values.flatten().toSet() }
    val coveredCount = coveredCellsSet.size
    val connectedCount = puzzle.pairs.count { pair -> isPairComplete(pair, paths[pair.colorIndex]) }
    val allPairsConnected = connectedCount == puzzle.pairs.size
    val won = finished && allPairsConnected && coveredCount == totalCells
    val stars = when {
        !won -> 0
        moves <= puzzle.pairs.size + 4 -> 3
        moves <= puzzle.pairs.size * 2 + 4 -> 2
        else -> 1
    }

    fun checkCompletion(nextPaths: Map<Int, List<Pair<Int, Int>>>) {
        val allConnected = puzzle.pairs.all { pair -> isPairComplete(pair, nextPaths[pair.colorIndex]) }
        val filledCells = nextPaths.values.flatten().toSet().size
        if (allConnected && filledCells == totalCells) {
            finished = true
            if (!resultRecorded) {
                resultRecorded = true
                val finalScore = (920 + level * 25 - moves * 15).coerceAtLeast(250)
                score = finalScore
                val s = when {
                    moves <= puzzle.pairs.size + 4 -> 3
                    moves <= puzzle.pairs.size * 2 + 4 -> 2
                    else -> 1
                }
                onResult(s, finalScore, elapsedMs)
            }
        }
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Линии: $connectedCount/${puzzle.pairs.size} • Клетки: $coveredCount/$totalCells",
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
                            imageVector = Icons.Filled.Timeline,
                            contentDescription = null,
                            tint = if (allPairsConnected && coveredCount < totalCells) Color(0xFFF59E0B) else accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = if (allPairsConnected && coveredCount < totalCells) {
                                "Заполните пустые клетки ($coveredCount/$totalCells) — растяните линии!"
                            } else {
                                "Соедините точки и заполните все $totalCells клеток поля"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (allPairsConnected && coveredCount < totalCells) {
                                Color(0xFFF59E0B)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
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
                    val n = puzzle.size

                    Canvas(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(2.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .pointerInput(puzzle, finished) {
                                if (finished) return@pointerInput
                                detectTapGestures { offset ->
                                    val cellSize = size.width.toFloat() / n
                                    val c = (offset.x / cellSize).toInt().coerceIn(0, n - 1)
                                    val r = (offset.y / cellSize).toInt().coerceIn(0, n - 1)
                                    val dotCol = endpointMap[r to c]
                                    if (dotCol != null) {
                                        paths = paths - dotCol
                                    }
                                }
                            }
                            .pointerInput(puzzle, finished) {
                                if (finished) return@pointerInput
                                fun toCell(offset: Offset): Pair<Int, Int> {
                                    val cellSize = size.width.toFloat() / n
                                    val c = (offset.x / cellSize).toInt().coerceIn(0, n - 1)
                                    val r = (offset.y / cellSize).toInt().coerceIn(0, n - 1)
                                    return r to c
                                }

                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val cell = toCell(offset)
                                        val dotColor = endpointMap[cell]
                                        if (dotColor != null) {
                                            activeColor = dotColor
                                            paths = paths + (dotColor to listOf(cell))
                                            moves++
                                        } else {
                                            // Check if starting from the tip of an existing incomplete path
                                            val hitColor = paths.entries.firstOrNull { cell in it.value }?.key
                                            if (hitColor != null) {
                                                val curList = paths[hitColor].orEmpty()
                                                val idx = curList.indexOf(cell)
                                                activeColor = hitColor
                                                paths = paths + (hitColor to curList.subList(0, idx + 1))
                                            }
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val col = activeColor ?: return@detectDragGestures
                                        val curList = paths[col] ?: return@detectDragGestures
                                        val target = toCell(change.position)
                                        val last = curList.last()
                                        if (target == last) return@detectDragGestures

                                        // Allow stepping back onto previous cell
                                        if (curList.size >= 2 && target == curList[curList.size - 2]) {
                                            paths = paths + (col to curList.dropLast(1))
                                            return@detectDragGestures
                                        }

                                        // Must be orthogonally adjacent
                                        if (abs(target.first - last.first) + abs(target.second - last.second) != 1) {
                                            return@detectDragGestures
                                        }

                                        // Cannot extend past the matching destination dot if already reached
                                        val pair = puzzle.pairs.first { it.colorIndex == col }
                                        if (isPairComplete(pair, curList)) return@detectDragGestures

                                        // Cannot step on another color's endpoint
                                        val ep = endpointMap[target]
                                        if (ep != null && ep != col) return@detectDragGestures

                                        // Cannot self-intersect
                                        if (target in curList) return@detectDragGestures

                                        // Remove colliding segment from any other color path if crossed
                                        val nextMap = paths.toMutableMap()
                                        paths.forEach { (otherCol, otherPath) ->
                                            if (otherCol != col && target in otherPath) {
                                                val cutIdx = otherPath.indexOf(target)
                                                if (cutIdx <= 0) nextMap.remove(otherCol)
                                                else nextMap[otherCol] = otherPath.subList(0, cutIdx)
                                            }
                                        }

                                        nextMap[col] = curList + target
                                        paths = nextMap
                                        checkCompletion(nextMap)
                                    },
                                    onDragEnd = { activeColor = null },
                                    onDragCancel = { activeColor = null }
                                )
                            }
                            .testTag("connect_dots_board")
                    ) {
                        val cw = size.width / n
                        val ch = size.height / n

                        // Highlight uncovered cells when user connected pairs with gaps remaining
                        if (allPairsConnected && coveredCount < totalCells) {
                            for (r in 0 until n) {
                                for (c in 0 until n) {
                                    if ((r to c) !in coveredCellsSet) {
                                        drawCircle(
                                            color = Color(0xFFF59E0B).copy(alpha = 0.28f),
                                            radius = minOf(cw, ch) * 0.18f,
                                            center = Offset((c + 0.5f) * cw, (r + 0.5f) * ch)
                                        )
                                    }
                                }
                            }
                        }

                        // Grid lines
                        for (i in 1 until n) {
                            drawLine(
                                color = Color(0xFF64748B).copy(alpha = 0.25f),
                                start = Offset(i * cw, 0f),
                                end = Offset(i * cw, size.height),
                                strokeWidth = 2f
                            )
                            drawLine(
                                color = Color(0xFF64748B).copy(alpha = 0.25f),
                                start = Offset(0f, i * ch),
                                end = Offset(size.width, i * ch),
                                strokeWidth = 2f
                            )
                        }

                        // Paths
                        paths.forEach { (colorIdx, cells) ->
                            if (cells.size >= 2) {
                                val lineColor = DOT_PALETTE[colorIdx % DOT_PALETTE.size]
                                val strokePath = Path().apply {
                                    cells.forEachIndexed { idx, (r, c) ->
                                        val cx = (c + 0.5f) * cw
                                        val cy = (r + 0.5f) * ch
                                        if (idx == 0) moveTo(cx, cy) else lineTo(cx, cy)
                                    }
                                }
                                drawPath(
                                    path = strokePath,
                                    color = lineColor.copy(alpha = 0.25f),
                                    style = Stroke(width = minOf(cw, ch) * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    path = strokePath,
                                    color = lineColor,
                                    style = Stroke(width = minOf(cw, ch) * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }

                        // Endpoints
                        puzzle.pairs.forEach { pair ->
                            val dotColor = DOT_PALETTE[pair.colorIndex % DOT_PALETTE.size]
                            val complete = isPairComplete(pair, paths[pair.colorIndex])
                            listOf(pair.start, pair.end).forEach { (r, c) ->
                                val center = Offset((c + 0.5f) * cw, (r + 0.5f) * ch)
                                if (complete) {
                                    drawCircle(
                                        color = dotColor.copy(alpha = 0.28f),
                                        radius = minOf(cw, ch) * 0.42f,
                                        center = center
                                    )
                                }
                                drawCircle(
                                    color = dotColor,
                                    radius = minOf(cw, ch) * 0.30f,
                                    center = center
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.85f),
                                    radius = minOf(cw, ch) * 0.11f,
                                    center = center
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { paths = emptyMap() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("connect_dots_clear"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = CompactButtonPadding
                ) {
                    Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    AutoResizeText("Очистить линии")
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
                    message = "Все ${puzzle.pairs.size} пары соединены и все $totalCells клеток заполнены!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
