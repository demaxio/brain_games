package com.example.ui.games

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.random.Random

// Bitmask directions: 1 = Up, 2 = Right, 4 = Down, 8 = Left
private data class WaterPipeCell(
    val mask: Int,
    val blocked: Boolean = false
)

private data class PipesLevel(
    val size: Int,
    val cells: List<WaterPipeCell>,
    val startIdx: Int,
    val endIdx: Int
)

private fun rotatePipeMask(mask: Int): Int {
    var out = 0
    if ((mask and 1) != 0) out = out or 2
    if ((mask and 2) != 0) out = out or 4
    if ((mask and 4) != 0) out = out or 8
    if ((mask and 8) != 0) out = out or 1
    return out
}

private fun evaluateWaterNetwork(
    size: Int,
    cells: List<WaterPipeCell>,
    startIdx: Int,
    endIdx: Int
): Pair<Set<Int>, Set<Int>> {
    val wet = mutableSetOf<Int>()
    val leaks = mutableSetOf<Int>()
    if ((cells[startIdx].mask and 8) == 0) return wet to leaks

    val queue = ArrayDeque<Int>()
    wet.add(startIdx)
    queue.addLast(startIdx)

    while (queue.isNotEmpty()) {
        val cur = queue.removeFirst()
        val r = cur / size
        val c = cur % size
        val m = cells[cur].mask

        // Check Up
        if ((m and 1) != 0) {
            if (r > 0 && !cells[(r - 1) * size + c].blocked && (cells[(r - 1) * size + c].mask and 4) != 0) {
                val nxt = (r - 1) * size + c
                if (wet.add(nxt)) queue.addLast(nxt)
            } else {
                leaks.add(cur)
            }
        }
        // Check Right (allowed at endIdx as exit!)
        if ((m and 2) != 0) {
            if (cur == endIdx) {
                // Connected cleanly to output drain
            } else if (c < size - 1 && !cells[r * size + c + 1].blocked && (cells[r * size + c + 1].mask and 8) != 0) {
                val nxt = r * size + c + 1
                if (wet.add(nxt)) queue.addLast(nxt)
            } else {
                leaks.add(cur)
            }
        }
        // Check Down
        if ((m and 4) != 0) {
            if (r < size - 1 && !cells[(r + 1) * size + c].blocked && (cells[(r + 1) * size + c].mask and 1) != 0) {
                val nxt = (r + 1) * size + c
                if (wet.add(nxt)) queue.addLast(nxt)
            } else {
                leaks.add(cur)
            }
        }
        // Check Left (allowed at startIdx as intake!)
        if ((m and 8) != 0) {
            if (cur == startIdx) {
                // Connected cleanly to water source
            } else if (c > 0 && !cells[r * size + c - 1].blocked && (cells[r * size + c - 1].mask and 2) != 0) {
                val nxt = r * size + c - 1
                if (wet.add(nxt)) queue.addLast(nxt)
            } else {
                leaks.add(cur)
            }
        }
    }
    return wet to leaks
}

private fun generatePipesLevel(level: Int): PipesLevel {
    val size = when (level) {
        in 1..12 -> 4
        in 13..32 -> 5
        else -> 6
    }
    val rng = Random(level * 4813 + size * 31)
    val startR = rng.nextInt(size)
    val endR = rng.nextInt(size)
    val startIdx = startR * size
    val endIdx = endR * size + (size - 1)

    // Carve a guaranteed winding path from start to end using randomized DFS
    fun findPath(): List<Pair<Int, Int>>? {
        val visited = mutableSetOf<Pair<Int, Int>>()
        val path = mutableListOf<Pair<Int, Int>>()
        fun dfs(r: Int, c: Int): Boolean {
            visited.add(r to c)
            path.add(r to c)
            if (r == endR && c == size - 1) return path.size >= size + 2
            val dirs = listOf(-1 to 0, 1 to 0, 0 to 1, 0 to -1).shuffled(rng)
            for ((dr, dc) in dirs) {
                val nr = r + dr
                val nc = c + dc
                if (nr in 0 until size && nc in 0 until size && (nr to nc) !in visited) {
                    if (dfs(nr, nc)) return true
                }
            }
            path.removeAt(path.lastIndex)
            visited.remove(r to c)
            return false
        }
        return if (dfs(startR, 0)) path else null
    }

    val path = findPath() ?: run {
        // Fallback monotone L-path
        val p = mutableListOf<Pair<Int, Int>>()
        var r = startR
        var c = 0
        p.add(r to c)
        while (c < size - 1) {
            c++
            p.add(r to c)
        }
        while (r != endR) {
            r += if (endR > r) 1 else -1
            p.add(r to c)
        }
        p
    }

    val pathSet = path.toSet()
    val masks = IntArray(size * size)
    for (i in path.indices) {
        val (pr, pc) = path[i]
        var m = 0
        if (i == 0) m = m or 8
        if (i == path.lastIndex) m = m or 2
        if (i > 0) {
            val (prevR, prevC) = path[i - 1]
            if (prevR < pr) m = m or 1
            if (prevR > pr) m = m or 4
            if (prevC < pc) m = m or 8
            if (prevC > pc) m = m or 2
        }
        if (i < path.lastIndex) {
            val (nextR, nextC) = path[i + 1]
            if (nextR < pr) m = m or 1
            if (nextR > pr) m = m or 4
            if (nextC < pc) m = m or 8
            if (nextC > pc) m = m or 2
        }
        masks[pr * size + pc] = m
    }

    // Place stone obstacles on some non-path tiles, fill remaining with decoy straight/elbow pipes
    val obstacleBudget = when {
        level <= 8 -> 1
        level <= 20 -> 2
        level <= 35 -> 3
        else -> 4
    }
    val nonPathIndices = (0 until size * size).filter { (it / size to it % size) !in pathSet }.shuffled(rng)
    val obstacleSet = nonPathIndices.take(obstacleBudget).toSet()

    val cells = MutableList(size * size) { idx ->
        if (idx in obstacleSet) {
            WaterPipeCell(mask = 0, blocked = true)
        } else if (masks[idx] != 0) {
            var m = masks[idx]
            val rots = rng.nextInt(1, 4)
            repeat(rots) { m = rotatePipeMask(m) }
            WaterPipeCell(mask = m, blocked = false)
        } else {
            val decoys = listOf(5, 10, 3, 6, 9, 12)
            WaterPipeCell(mask = decoys[rng.nextInt(decoys.size)], blocked = false)
        }
    }

    // Ensure level never spawns already solved
    val (initWet, initLeaks) = evaluateWaterNetwork(size, cells, startIdx, endIdx)
    if (endIdx in initWet && (cells[endIdx].mask and 2) != 0 && initLeaks.isEmpty()) {
        val mid = path[path.size / 2]
        val midIdx = mid.first * size + mid.second
        cells[midIdx] = cells[midIdx].copy(mask = rotatePipeMask(cells[midIdx].mask))
    }

    return PipesLevel(size, cells, startIdx, endIdx)
}

@Composable
fun PipesGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.PIPES
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generatePipesLevel(level) }
    var cells by remember(puzzle) { mutableStateOf(puzzle.cells) }
    var moves by remember(puzzle) { mutableIntStateOf(0) }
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

    val (wetCells, leakCells) = remember(cells, puzzle) {
        evaluateWaterNetwork(puzzle.size, cells, puzzle.startIdx, puzzle.endIdx)
    }

    val won = finished && puzzle.endIdx in wetCells && (cells[puzzle.endIdx].mask and 2) != 0 && leakCells.isEmpty()
    val stars = when {
        !won -> 0
        moves <= puzzle.size * puzzle.size * 2 -> 3
        moves <= puzzle.size * puzzle.size * 3 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Повороты: $moves",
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
                            imageVector = Icons.Filled.WaterDrop,
                            contentDescription = null,
                            tint = Color(0xFF0EA5E9),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = if (leakCells.isNotEmpty()) {
                                "Есть утечка воды — закройте открытый конец трубы!"
                            } else {
                                "Проведите воду от синего входа к зелёному клапану"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (leakCells.isNotEmpty()) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    Column(
                        modifier = Modifier.size(boardDim),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (r in 0 until n) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (c in 0 until n) {
                                    val idx = r * n + c
                                    val cell = cells[idx]
                                    val isStart = idx == puzzle.startIdx
                                    val isEnd = idx == puzzle.endIdx
                                    val isWet = idx in wetCells
                                    val isLeaking = idx in leakCells

                                    val pipeColor = when {
                                        isLeaking -> Color(0xFFF59E0B)
                                        isWet -> Color(0xFF0EA5E9)
                                        else -> Color(0xFF64748B)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    cell.blocked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                                    isWet -> Color(0xFF0EA5E9).copy(alpha = 0.14f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            )
                                            .border(
                                                width = if (isStart || isEnd) 2.5.dp else 1.dp,
                                                color = when {
                                                    isStart -> Color(0xFF0EA5E9)
                                                    isEnd -> Color(0xFF10B981)
                                                    isLeaking -> Color(0xFFF59E0B)
                                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable(enabled = !cell.blocked && !finished) {
                                                val next = cells.toMutableList()
                                                next[idx] = cell.copy(mask = rotatePipeMask(cell.mask))
                                                cells = next
                                                moves++
                                                val (wSet, lSet) = evaluateWaterNetwork(n, next, puzzle.startIdx, puzzle.endIdx)
                                                if (puzzle.endIdx in wSet && (next[puzzle.endIdx].mask and 2) != 0 && lSet.isEmpty()) {
                                                    finished = true
                                                    if (!resultRecorded) {
                                                        resultRecorded = true
                                                        val finalScore = (950 + level * 25 - moves * 12).coerceAtLeast(250)
                                                        score = finalScore
                                                        val s = when {
                                                            moves <= n * n * 2 -> 3
                                                            moves <= n * n * 3 -> 2
                                                            else -> 1
                                                        }
                                                        onResult(s, finalScore, elapsedMs)
                                                    }
                                                }
                                            }
                                            .testTag("pipes_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (cell.blocked) {
                                            Icon(
                                                imageVector = Icons.Filled.Block,
                                                contentDescription = "Препятствие",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val cx = size.width / 2f
                                                val cy = size.height / 2f
                                                val outerStroke = minOf(size.width, size.height) * 0.28f
                                                val innerStroke = outerStroke * 0.56f
                                                val coreColor = if (isWet) Color(0xFF38BDF8) else Color(0xFF94A3B8)

                                                if ((cell.mask and 1) != 0) {
                                                    drawLine(pipeColor, Offset(cx, cy), Offset(cx, 0f), outerStroke, StrokeCap.Butt)
                                                    drawLine(coreColor, Offset(cx, cy), Offset(cx, 0f), innerStroke, StrokeCap.Butt)
                                                }
                                                if ((cell.mask and 2) != 0) {
                                                    drawLine(pipeColor, Offset(cx, cy), Offset(size.width, cy), outerStroke, StrokeCap.Butt)
                                                    drawLine(coreColor, Offset(cx, cy), Offset(size.width, cy), innerStroke, StrokeCap.Butt)
                                                }
                                                if ((cell.mask and 4) != 0) {
                                                    drawLine(pipeColor, Offset(cx, cy), Offset(cx, size.height), outerStroke, StrokeCap.Butt)
                                                    drawLine(coreColor, Offset(cx, cy), Offset(cx, size.height), innerStroke, StrokeCap.Butt)
                                                }
                                                if ((cell.mask and 8) != 0) {
                                                    drawLine(pipeColor, Offset(cx, cy), Offset(0f, cy), outerStroke, StrokeCap.Butt)
                                                    drawLine(coreColor, Offset(cx, cy), Offset(0f, cy), innerStroke, StrokeCap.Butt)
                                                }
                                                drawCircle(pipeColor, radius = outerStroke * 0.65f, center = Offset(cx, cy))
                                                drawCircle(coreColor, radius = innerStroke * 0.65f, center = Offset(cx, cy))

                                                if (isStart) {
                                                    drawCircle(Color(0xFF0EA5E9), radius = outerStroke * 0.45f, center = Offset(outerStroke * 0.5f, cy))
                                                }
                                                if (isEnd) {
                                                    drawCircle(Color(0xFF10B981), radius = outerStroke * 0.45f, center = Offset(size.width - outerStroke * 0.5f, cy))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AutoResizeText(
                        text = "● Синий — вход воды",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF0EA5E9),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    AutoResizeText(
                        text = "● Зелёный — клапан",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF10B981),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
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
                    message = "Водопровод собран без утечек за $moves ходов!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
