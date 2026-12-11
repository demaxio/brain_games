package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AlignedDPad
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

private data class MazeCell(
    val topWall: Boolean = true,
    val rightWall: Boolean = true,
    val bottomWall: Boolean = true,
    val leftWall: Boolean = true
)

private data class MazeBoard(
    val cols: Int,
    val rows: Int,
    val cells: List<MazeCell>
)

private fun generateMaze(level: Int): MazeBoard {
    val size = when {
        level <= 13 -> 7
        level <= 26 -> 9
        level <= 40 -> 11
        level <= 54 -> 13
        level <= 67 -> 15
        else -> 17
    }
    val rng = Random(level * 6271 + 43)
    val cells = MutableList(size * size) { MazeCell() }
    val visited = BooleanArray(size * size)
    val stack = ArrayDeque<Int>()
    visited[0] = true
    stack.addLast(0)

    while (stack.isNotEmpty()) {
        val cur = stack.last()
        val r = cur / size
        val c = cur % size
        val neighbors = mutableListOf<Pair<Int, Int>>() // nextIdx, dir (0=U,1=R,2=D,3=L)
        if (r > 0 && !visited[(r - 1) * size + c]) neighbors.add(((r - 1) * size + c) to 0)
        if (c < size - 1 && !visited[r * size + (c + 1)]) neighbors.add((r * size + (c + 1)) to 1)
        if (r < size - 1 && !visited[(r + 1) * size + c]) neighbors.add(((r + 1) * size + c) to 2)
        if (c > 0 && !visited[r * size + (c - 1)]) neighbors.add((r * size + (c - 1)) to 3)

        if (neighbors.isEmpty()) {
            stack.removeLast()
        } else {
            val (nextIdx, dir) = neighbors[rng.nextInt(neighbors.size)]
            visited[nextIdx] = true
            when (dir) {
                0 -> {
                    cells[cur] = cells[cur].copy(topWall = false)
                    cells[nextIdx] = cells[nextIdx].copy(bottomWall = false)
                }
                1 -> {
                    cells[cur] = cells[cur].copy(rightWall = false)
                    cells[nextIdx] = cells[nextIdx].copy(leftWall = false)
                }
                2 -> {
                    cells[cur] = cells[cur].copy(bottomWall = false)
                    cells[nextIdx] = cells[nextIdx].copy(topWall = false)
                }
                3 -> {
                    cells[cur] = cells[cur].copy(leftWall = false)
                    cells[nextIdx] = cells[nextIdx].copy(rightWall = false)
                }
            }
            stack.addLast(nextIdx)
        }
    }
    return MazeBoard(size, size, cells)
}

@Composable
fun MazeRunnerGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.MAZE_RUNNER
    val accent = game.domain.accentColor
    val timeLimitMs = when {
        level <= 26 -> 26_000L + (level / 14) * 4_000L
        level <= 54 -> 34_000L + ((level - 27) / 14) * 4_000L
        else -> 42_000L + ((level - 55) / 13) * 4_000L
    }

    var runKey by remember(level) { mutableIntStateOf(0) }
    val maze = remember(level, runKey) { generateMaze(level) }
    var playerCol by remember(level, runKey) { mutableIntStateOf(0) }
    var playerRow by remember(level, runKey) { mutableIntStateOf(0) }
    var steps by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(100L)
            elapsedMs += 100L
            if (elapsedMs >= timeLimitMs) {
                finished = true
                won = false
                if (!resultRecorded) {
                    resultRecorded = true
                    onResult(0, 0, elapsedMs)
                }
            }
        }
    }

    fun tryMove(dc: Int, dr: Int) {
        if (finished) return
        val cur = maze.cells[playerRow * maze.cols + playerCol]
        val blocked = when {
            dr == -1 -> cur.topWall
            dc == 1 -> cur.rightWall
            dr == 1 -> cur.bottomWall
            dc == -1 -> cur.leftWall
            else -> true
        }
        if (!blocked) {
            playerCol = (playerCol + dc).coerceIn(0, maze.cols - 1)
            playerRow = (playerRow + dr).coerceIn(0, maze.rows - 1)
            steps++
            if (playerCol == maze.cols - 1 && playerRow == maze.rows - 1) {
                finished = true
                won = true
                if (!resultRecorded) {
                    resultRecorded = true
                    val remainingBonus = ((timeLimitMs - elapsedMs) / 25L).toInt().coerceAtLeast(0)
                    val finalScore = (600 + level * 20 + remainingBonus).coerceAtLeast(250)
                    score = finalScore
                    val stars = when {
                        elapsedMs < timeLimitMs * 0.48 -> 3
                        elapsedMs < timeLimitMs * 0.78 -> 2
                        else -> 1
                    }
                    onResult(stars, finalScore, elapsedMs)
                }
            }
        }
    }

    val stars = when {
        !won -> 0
        elapsedMs < timeLimitMs * 0.48 -> 3
        elapsedMs < timeLimitMs * 0.78 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = (timeLimitMs - elapsedMs).coerceAtLeast(0L),
        score = score,
        statusBadge = "${maze.cols}×${maze.rows} • Шаги: $steps",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                LinearProgressIndicator(
                    progress = { ((timeLimitMs - elapsedMs).toFloat() / timeLimitMs).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.2f)
                )

                Spacer(Modifier.height(8.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val boardDim = minOf(maxWidth, maxHeight, 390.dp)
                    var swipeAccX = 0f
                    var swipeAccY = 0f

                    Canvas(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .pointerInput(level, runKey, finished) {
                                if (finished) return@pointerInput
                                detectDragGestures(
                                    onDragStart = {
                                        swipeAccX = 0f
                                        swipeAccY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        swipeAccX += dragAmount.x
                                        swipeAccY += dragAmount.y
                                        val threshold = 34f
                                        if (abs(swipeAccX) > threshold || abs(swipeAccY) > threshold) {
                                            if (abs(swipeAccX) > abs(swipeAccY)) {
                                                tryMove(if (swipeAccX > 0) 1 else -1, 0)
                                            } else {
                                                tryMove(0, if (swipeAccY > 0) 1 else -1)
                                            }
                                            swipeAccX = 0f
                                            swipeAccY = 0f
                                        }
                                    }
                                )
                            }
                            .testTag("maze_canvas")
                    ) {
                        drawRect(color = Color(0xFF0A0F1F))
                        val cw = size.width / maze.cols
                        val ch = size.height / maze.rows

                        // Exit cell highlight
                        drawRect(
                            color = Color(0xFF10B981).copy(alpha = 0.35f),
                            topLeft = Offset((maze.cols - 1) * cw, (maze.rows - 1) * ch),
                            size = Size(cw, ch)
                        )
                        drawCircle(
                            color = Color(0xFF10B981),
                            radius = minOf(cw, ch) * 0.28f,
                            center = Offset((maze.cols - 0.5f) * cw, (maze.rows - 0.5f) * ch)
                        )

                        // Walls
                        val wallColor = Color(0xFF64748B)
                        for (r in 0 until maze.rows) {
                            for (c in 0 until maze.cols) {
                                val cell = maze.cells[r * maze.cols + c]
                                val x0 = c * cw
                                val y0 = r * ch
                                val x1 = x0 + cw
                                val y1 = y0 + ch
                                if (cell.topWall) drawLine(wallColor, Offset(x0, y0), Offset(x1, y0), 4f, StrokeCap.Round)
                                if (cell.rightWall) drawLine(wallColor, Offset(x1, y0), Offset(x1, y1), 4f, StrokeCap.Round)
                                if (cell.bottomWall) drawLine(wallColor, Offset(x0, y1), Offset(x1, y1), 4f, StrokeCap.Round)
                                if (cell.leftWall) drawLine(wallColor, Offset(x0, y0), Offset(x0, y1), 4f, StrokeCap.Round)
                            }
                        }

                        // Player marker
                        val px = (playerCol + 0.5f) * cw
                        val py = (playerRow + 0.5f) * ch
                        drawCircle(
                            color = accent.copy(alpha = 0.3f),
                            radius = minOf(cw, ch) * 0.42f,
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = Color(0xFFFBBF24),
                            radius = minOf(cw, ch) * 0.28f,
                            center = Offset(px, py)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                AlignedDPad(
                    accentColor = accent,
                    onUp = { tryMove(0, -1) },
                    onDown = { tryMove(0, 1) },
                    onLeft = { tryMove(-1, 0) },
                    onRight = { tryMove(1, 0) },
                    buttonSize = 52.dp,
                    gap = 14.dp,
                    tagPrefix = "maze"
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
                    message = if (won) "Выход найден за $steps шагов!" else "Время вышло",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
