package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AlignedDPad
import com.example.ui.components.AutoResizeText
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.components.LocalGameRestartCount
import com.example.ui.theme.NeuroAmber
import com.example.ui.theme.NeuroCyan
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroPurple
import com.example.ui.theme.NeuroRose
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

private const val ANTIX_COLS = 22
private const val ANTIX_ROWS = 26

private data class AntixOrb(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val isFast: Boolean = false
)

private fun createInitialGrid(): IntArray {
    // 0 = empty, 1 = captured, 2 = active trail
    return IntArray(ANTIX_COLS * ANTIX_ROWS) { idx ->
        val r = idx / ANTIX_COLS
        val c = idx % ANTIX_COLS
        if (r == 0 || r == ANTIX_ROWS - 1 || c == 0 || c == ANTIX_COLS - 1) 1 else 0
    }
}

private fun createInitialOrbs(level: Int): List<AntixOrb> {
    val count = when {
        level <= 12 -> 1
        level <= 26 -> 2
        level <= 42 -> 3
        level <= 54 -> 4
        level <= 68 -> 5
        else -> 6
    }
    val baseSpeed = when {
        level <= 26 -> 0.21f + level * 0.0028f
        level <= 54 -> 0.29f + (level - 26) * 0.0028f
        else -> (0.37f + (level - 54) * 0.0035f).coerceAtMost(0.46f)
    }
    val rng = Random(level * 631 + 11)
    return List(count) { i ->
        val isFastOrb = (level >= 27 && i == count - 1) || (level >= 55 && i == count - 2)
        val spd = if (isFastOrb) baseSpeed * 1.40f else baseSpeed
        val sx = if (rng.nextBoolean()) spd else -spd
        val sy = if (rng.nextBoolean()) spd else -spd
        AntixOrb(
            x = (4 + (i * 3) % (ANTIX_COLS - 8)).toFloat() + 0.5f,
            y = (4 + (i * 4) % (ANTIX_ROWS - 8)).toFloat() + 0.5f,
            vx = sx,
            vy = sy,
            isFast = isFastOrb
        )
    }
}

private fun createHazardMines(level: Int, runKey: Int): Set<Pair<Int, Int>> {
    if (level < 14) return emptySet()
    val count = when {
        level <= 26 -> 1
        level <= 54 -> 3
        else -> 5
    }
    val rng = Random(level * 919 + runKey * 37)
    val mines = mutableSetOf<Pair<Int, Int>>()
    var attempts = 0
    while (mines.size < count && attempts < 60) {
        attempts++
        val r = rng.nextInt(4, ANTIX_ROWS - 4)
        val c = rng.nextInt(4, ANTIX_COLS - 4)
        if (mines.none { abs(it.first - r) + abs(it.second - c) < 4 }) {
            mines.add(r to c)
        }
    }
    return mines
}

private fun spawnBonusCapsule(grid: IntArray, mines: Set<Pair<Int, Int>>, rng: Random): Pair<Int, Int>? {
    val candidates = mutableListOf<Pair<Int, Int>>()
    for (r in 3 until ANTIX_ROWS - 3) {
        for (c in 3 until ANTIX_COLS - 3) {
            if (grid[r * ANTIX_COLS + c] == 0 && (r to c) !in mines) {
                candidates.add(r to c)
            }
        }
    }
    return if (candidates.isEmpty()) null else candidates[rng.nextInt(candidates.size)]
}

private fun outerRingCells(): List<Pair<Int, Int>> = buildList {
    for (c in 0 until ANTIX_COLS) add(0 to c)
    for (r in 1 until ANTIX_ROWS) add(r to (ANTIX_COLS - 1))
    for (c in ANTIX_COLS - 2 downTo 0) add((ANTIX_ROWS - 1) to c)
    for (r in ANTIX_ROWS - 2 downTo 1) add(r to 0)
}

private fun floodCapture(grid: IntArray, orbs: List<AntixOrb>): IntArray {
    val result = grid.copyOf()
    for (i in result.indices) {
        if (result[i] == 2) result[i] = 1
    }
    val visited = BooleanArray(result.size)
    val queue = ArrayDeque<Int>()
    for (orb in orbs) {
        val c = orb.x.toInt().coerceIn(1, ANTIX_COLS - 2)
        val r = orb.y.toInt().coerceIn(1, ANTIX_ROWS - 2)
        val idx = r * ANTIX_COLS + c
        if (result[idx] == 0 && !visited[idx]) {
            visited[idx] = true
            queue.addLast(idx)
        }
    }
    while (queue.isNotEmpty()) {
        val cur = queue.removeFirst()
        val r = cur / ANTIX_COLS
        val c = cur % ANTIX_COLS
        val neighbors = listOf(
            (r - 1) * ANTIX_COLS + c,
            (r + 1) * ANTIX_COLS + c,
            r * ANTIX_COLS + (c - 1),
            r * ANTIX_COLS + (c + 1)
        )
        for (n in neighbors) {
            if (n in result.indices && result[n] == 0 && !visited[n]) {
                visited[n] = true
                queue.addLast(n)
            }
        }
    }
    for (i in result.indices) {
        if (result[i] == 0 && !visited[i]) {
            result[i] = 1
        }
    }
    return result
}

private fun capturedPercent(grid: IntArray): Int {
    var innerTotal = 0
    var innerCaptured = 0
    for (r in 1 until ANTIX_ROWS - 1) {
        for (c in 1 until ANTIX_COLS - 1) {
            innerTotal++
            if (grid[r * ANTIX_COLS + c] == 1) innerCaptured++
        }
    }
    return if (innerTotal == 0) 0 else (innerCaptured * 100) / innerTotal
}

@Composable
fun AntixGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.ANTIX
    val accent = game.domain.accentColor
    val targetPercent = (60 + (level - 1) * 25 / 79).coerceAtMost(85)
    val hasSentinel = level >= 6
    val ring = remember { outerRingCells() }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    val rng = remember(level, runKey) { Random(level * 811 + runKey * 43) }
    var grid by remember(level, runKey) { mutableStateOf(createInitialGrid()) }
    var orbs by remember(level, runKey) { mutableStateOf(createInitialOrbs(level)) }
    var mines by remember(level, runKey) { mutableStateOf(createHazardMines(level, runKey)) }
    var bonusCell by remember(level, runKey) {
        mutableStateOf(if (level >= 4) spawnBonusCapsule(createInitialGrid(), mines, rng) else null)
    }
    var slowMoMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var sentinelRingIdx by remember(level, runKey) { mutableIntStateOf(ring.size / 2) }
    var playerX by remember(level, runKey) { mutableIntStateOf(ANTIX_COLS / 2) }
    var playerY by remember(level, runKey) { mutableIntStateOf(0) }
    var dirX by remember(level, runKey) { mutableIntStateOf(0) }
    var dirY by remember(level, runKey) { mutableIntStateOf(0) }
    var lives by remember(level, runKey) { mutableIntStateOf(3) }
    var percent by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    fun resetAfterHit() {
        val cleared = grid.copyOf()
        for (i in cleared.indices) if (cleared[i] == 2) cleared[i] = 0
        grid = cleared
        playerX = ANTIX_COLS / 2
        playerY = 0
        dirX = 0
        dirY = 0
        lives--
        if (lives <= 0) {
            finished = true
            won = false
            if (!resultRecorded) {
                resultRecorded = true
                onResult(0, score, elapsedMs)
            }
        }
    }

    LaunchedEffect(level, runKey, finished) {
        var stepAccum = 0L
        var sentinelAccum = 0L
        val playerStepMs = (95L - level / 2L).coerceAtLeast(64L)
        val sentinelStepMs = (210L - level * 2L).coerceAtLeast(105L)
        while (!finished) {
            delay(35L)
            elapsedMs += 35L
            stepAccum += 35L
            sentinelAccum += 35L
            if (slowMoMs > 0L) {
                slowMoMs = (slowMoMs - 35L).coerceAtLeast(0L)
            }

            // Border sentinel patrolling perimeter
            if (hasSentinel && sentinelAccum >= sentinelStepMs) {
                sentinelAccum = 0L
                val nextIdx = (sentinelRingIdx + 1) % ring.size
                sentinelRingIdx = nextIdx
                val (sr, sc) = ring[nextIdx]
                if (sr == playerY && sc == playerX) {
                    resetAfterHit()
                    continue
                }
            }

            // Move orbs smoothly and bounce off captured walls
            val speedFactor = if (slowMoMs > 0L) 0.52f else 1f
            val currentGrid = grid
            var hitTrail = false
            val nextOrbs = orbs.map { orb ->
                var nx = orb.x + orb.vx * speedFactor
                var ny = orb.y + orb.vy * speedFactor
                var nvx = orb.vx
                var nvy = orb.vy

                val checkColX = nx.toInt().coerceIn(0, ANTIX_COLS - 1)
                val curRow = orb.y.toInt().coerceIn(0, ANTIX_ROWS - 1)
                if (currentGrid[curRow * ANTIX_COLS + checkColX] == 1) {
                    nvx = -nvx
                    nx = orb.x + nvx * speedFactor
                }

                val curCol = nx.toInt().coerceIn(0, ANTIX_COLS - 1)
                val checkRowY = ny.toInt().coerceIn(0, ANTIX_ROWS - 1)
                if (currentGrid[checkRowY * ANTIX_COLS + curCol] == 1) {
                    nvy = -nvy
                    ny = orb.y + nvy * speedFactor
                }

                val finalC = nx.toInt().coerceIn(0, ANTIX_COLS - 1)
                val finalR = ny.toInt().coerceIn(0, ANTIX_ROWS - 1)
                if (currentGrid[finalR * ANTIX_COLS + finalC] == 2 ||
                    (finalC == playerX && finalR == playerY && currentGrid[playerY * ANTIX_COLS + playerX] != 1)
                ) {
                    hitTrail = true
                }

                orb.copy(
                    x = nx.coerceIn(1.1f, ANTIX_COLS - 1.1f),
                    y = ny.coerceIn(1.1f, ANTIX_ROWS - 1.1f),
                    vx = nvx,
                    vy = nvy
                )
            }
            orbs = nextOrbs

            if (hitTrail) {
                resetAfterHit()
                continue
            }

            // Player step
            if (stepAccum >= playerStepMs && (dirX != 0 || dirY != 0)) {
                stepAccum = 0L
                val nx = (playerX + dirX).coerceIn(0, ANTIX_COLS - 1)
                val ny = (playerY + dirY).coerceIn(0, ANTIX_ROWS - 1)
                val nextIdx = ny * ANTIX_COLS + nx
                val curIdx = playerY * ANTIX_COLS + playerX
                val sentPos = if (hasSentinel) ring[sentinelRingIdx] else null

                if (grid[nextIdx] == 2 || (ny to nx) in mines || (sentPos != null && sentPos.first == ny && sentPos.second == nx)) {
                    resetAfterHit()
                } else {
                    val wasDrawing = grid[curIdx] == 2
                    playerX = nx
                    playerY = ny

                    val bonus = bonusCell
                    if (bonus != null && bonus.first == ny && bonus.second == nx) {
                        score += 150
                        slowMoMs = 4_500L
                        bonusCell = spawnBonusCapsule(grid, mines, rng)
                    }

                    if (grid[nextIdx] == 0) {
                        val updated = grid.copyOf()
                        updated[nextIdx] = 2
                        grid = updated
                    } else if (grid[nextIdx] == 1 && wasDrawing) {
                        val flooded = floodCapture(grid, orbs)
                        val newPct = capturedPercent(flooded)
                        val gained = (newPct - percent).coerceAtLeast(0)
                        grid = flooded
                        percent = newPct
                        score += gained * 25 + 40

                        // Neutralize any mines captured inside new territory
                        val remainingMines = mines.filter { (mr, mc) -> flooded[mr * ANTIX_COLS + mc] == 0 }.toSet()
                        if (remainingMines.size < mines.size) {
                            score += (mines.size - remainingMines.size) * 100
                            mines = remainingMines
                        }

                        // Check if bonus capsule was enclosed
                        val curBonus = bonusCell
                        if (curBonus != null && flooded[curBonus.first * ANTIX_COLS + curBonus.second] == 1) {
                            score += 150
                            slowMoMs = 4_500L
                            bonusCell = spawnBonusCapsule(flooded, remainingMines, rng)
                        }

                        dirX = 0
                        dirY = 0
                        if (newPct >= targetPercent) {
                            finished = true
                            won = true
                            if (!resultRecorded) {
                                resultRecorded = true
                                val finalScore = (score + lives * 200 + level * 20).coerceAtLeast(250)
                                score = finalScore
                                val s = when {
                                    lives == 3 -> 3
                                    lives == 2 -> 2
                                    else -> 1
                                }
                                onResult(s, finalScore, elapsedMs)
                            }
                        }
                    }
                }
            }
        }
    }

    val stars = when {
        !won -> 0
        lives == 3 -> 3
        lives == 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Захват: $percent%/$targetPercent% • Шары: ${orbs.size}",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LinearProgressIndicator(
                            progress = { (percent.toFloat() / targetPercent).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = accent,
                            trackColor = accent.copy(alpha = 0.2f)
                        )
                        Spacer(Modifier.width(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(3) { idx ->
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = if (idx < lives) accent else Color.Gray.copy(alpha = 0.3f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (hasSentinel || mines.isNotEmpty() || slowMoMs > 0L || level >= 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasSentinel) {
                                Surface(color = NeuroAmber.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        "Страж границы",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeuroAmber,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            if (mines.isNotEmpty()) {
                                Surface(color = NeuroPurple.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        "Мины: ${mines.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeuroPurple,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            if (slowMoMs > 0L) {
                                Surface(color = NeuroEmerald.copy(alpha = 0.18f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        "Замедление ${"%.1f".format(slowMoMs / 1000f)}с",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NeuroEmerald,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            } else if (bonusCell != null) {
                                AutoResizeText(
                                    text = "Золотая капсула замедляет шары",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Arena Canvas with swipe control
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val cellPx = minOf(maxWidth / ANTIX_COLS, maxHeight / ANTIX_ROWS)
                    val arenaW = cellPx * ANTIX_COLS
                    val arenaH = cellPx * ANTIX_ROWS

                    Canvas(
                        modifier = Modifier
                            .size(arenaW, arenaH)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = 2.dp,
                                color = if (slowMoMs > 0L) NeuroEmerald else accent.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .pointerInput(level, runKey, finished) {
                                if (finished) return@pointerInput
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    if (abs(dragAmount.x) > abs(dragAmount.y)) {
                                        if (dragAmount.x > 4f && dirX != -1) {
                                            dirX = 1; dirY = 0
                                        } else if (dragAmount.x < -4f && dirX != 1) {
                                            dirX = -1; dirY = 0
                                        }
                                    } else {
                                        if (dragAmount.y > 4f && dirY != -1) {
                                            dirX = 0; dirY = 1
                                        } else if (dragAmount.y < -4f && dirY != 1) {
                                            dirX = 0; dirY = -1
                                        }
                                    }
                                }
                            }
                            .testTag("antix_arena")
                    ) {
                        val cw = size.width / ANTIX_COLS
                        val ch = size.height / ANTIX_ROWS

                        drawRect(color = Color(0xFF0A0F1F))

                        for (r in 0 until ANTIX_ROWS) {
                            for (c in 0 until ANTIX_COLS) {
                                val cell = grid[r * ANTIX_COLS + c]
                                if (cell == 1) {
                                    drawRect(
                                        color = Color(0xFF1E3A5F),
                                        topLeft = Offset(c * cw, r * ch),
                                        size = Size(cw + 0.5f, ch + 0.5f)
                                    )
                                } else if (cell == 2) {
                                    drawRect(
                                        color = NeuroCyan,
                                        topLeft = Offset(c * cw, r * ch),
                                        size = Size(cw + 0.5f, ch + 0.5f)
                                    )
                                }
                            }
                        }

                        // Hazard mines inside arena
                        mines.forEach { (mr, mc) ->
                            val center = Offset((mc + 0.5f) * cw, (mr + 0.5f) * ch)
                            drawCircle(
                                color = NeuroPurple.copy(alpha = 0.35f),
                                radius = minOf(cw, ch) * 0.62f,
                                center = center
                            )
                            drawCircle(
                                color = NeuroPurple,
                                radius = minOf(cw, ch) * 0.38f,
                                center = center
                            )
                            drawCircle(
                                color = NeuroRose,
                                radius = minOf(cw, ch) * 0.16f,
                                center = center
                            )
                        }

                        // Slow-mo golden bonus capsule
                        bonusCell?.let { (br, bc) ->
                            val center = Offset((bc + 0.5f) * cw, (br + 0.5f) * ch)
                            drawCircle(
                                color = NeuroAmber.copy(alpha = 0.30f),
                                radius = minOf(cw, ch) * 0.62f,
                                center = center
                            )
                            drawCircle(
                                color = NeuroAmber,
                                radius = minOf(cw, ch) * 0.36f,
                                center = center
                            )
                            drawCircle(
                                color = Color.White,
                                radius = minOf(cw, ch) * 0.14f,
                                center = center
                            )
                        }

                        // Bouncing energy orbs
                        for (orb in orbs) {
                            val orbColor = if (orb.isFast) NeuroCyan else NeuroRose
                            drawCircle(
                                color = orbColor,
                                radius = minOf(cw, ch) * 0.44f,
                                center = Offset(orb.x * cw, orb.y * ch)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = minOf(cw, ch) * 0.16f,
                                center = Offset(orb.x * cw, orb.y * ch)
                            )
                        }

                        // Border sentinel patrolling perimeter
                        if (hasSentinel) {
                            val (sr, sc) = ring[sentinelRingIdx]
                            val center = Offset((sc + 0.5f) * cw, (sr + 0.5f) * ch)
                            drawCircle(
                                color = NeuroAmber.copy(alpha = 0.38f),
                                radius = minOf(cw, ch) * 0.58f,
                                center = center
                            )
                            drawCircle(
                                color = NeuroAmber,
                                radius = minOf(cw, ch) * 0.38f,
                                center = center
                            )
                        }

                        // Player runner
                        drawRect(
                            color = Color(0xFFFBBF24),
                            topLeft = Offset(playerX * cw + 1f, playerY * ch + 1f),
                            size = Size(cw - 2f, ch - 2f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                AlignedDPad(
                    accentColor = accent,
                    onUp = { if (dirY != 1) { dirX = 0; dirY = -1 } },
                    onDown = { if (dirY != -1) { dirX = 0; dirY = 1 } },
                    onLeft = { if (dirX != 1) { dirX = -1; dirY = 0 } },
                    onRight = { if (dirX != -1) { dirX = 1; dirY = 0 } },
                    buttonSize = 52.dp,
                    gap = 14.dp,
                    tagPrefix = "antix"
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
                    message = if (won) "Захвачено $percent% поля!" else "Сфера или препятствие прервали путь",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}

