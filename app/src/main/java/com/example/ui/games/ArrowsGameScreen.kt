package com.example.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.random.Random

// Direction: 0 = Up, 1 = Right, 2 = Down, 3 = Left
private data class ArrowTile(
    val r: Int,
    val c: Int,
    val dir: Int
)

private data class ArrowsPuzzle(
    val size: Int,
    val arrows: Map<Pair<Int, Int>, ArrowTile>
)

private fun dirColorFor(dir: Int): Color = when (dir) {
    0 -> Color(0xFF06B6D4)
    1 -> Color(0xFF10B981)
    2 -> Color(0xFFF59E0B)
    else -> Color(0xFF6366F1)
}

private fun DrawScope.drawCrispArrow(dir: Int, color: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val u = minOf(w, h)

    // Symmetrical closed arrow polygon pointing Up (dir == 0), rotated around center
    val halfHeadW = u * 0.31f
    val halfShaftW = u * 0.105f
    val tipY = cy - u * 0.36f
    val neckY = cy - u * 0.04f
    val tailY = cy + u * 0.36f

    val arrowPath = Path().apply {
        moveTo(cx, tipY)
        lineTo(cx + halfHeadW, neckY)
        lineTo(cx + halfShaftW, neckY)
        lineTo(cx + halfShaftW, tailY)
        lineTo(cx - halfShaftW, tailY)
        lineTo(cx - halfShaftW, neckY)
        lineTo(cx - halfHeadW, neckY)
        close()
    }

    rotate(degrees = dir * 90f, pivot = Offset(cx, cy)) {
        drawPath(arrowPath, color = color)
    }
}

private fun rayIsClear(
    r: Int,
    c: Int,
    dir: Int,
    size: Int,
    occupied: Set<Pair<Int, Int>>
): Boolean {
    val (dr, dc) = when (dir) {
        0 -> -1 to 0
        1 -> 0 to 1
        2 -> 1 to 0
        else -> 0 to -1
    }
    var nr = r + dr
    var nc = c + dc
    while (nr in 0 until size && nc in 0 until size) {
        if ((nr to nc) in occupied) return false
        nr += dr
        nc += dc
    }
    return true
}

private fun generateArrowsPuzzle(level: Int): ArrowsPuzzle {
    val size = when (level) {
        in 1..20 -> 4
        in 21..42 -> 5
        in 43..64 -> 6
        else -> 7
    }
    val targetCount = when (level) {
        in 1..20 -> (6 + level / 3).coerceAtMost(size * size - 2)
        in 21..42 -> (12 + (level - 20) / 3).coerceAtMost(size * size - 3)
        in 43..64 -> (18 + (level - 42) / 3).coerceAtMost(size * size - 4)
        else -> (26 + (level - 64)).coerceAtMost(size * size - 5)
    }

    val rng = Random(level * 5381 + size * 97)
    val placed = linkedMapOf<Pair<Int, Int>, ArrowTile>()
    val allCells = buildList {
        for (r in 0 until size) for (c in 0 until size) add(r to c)
    }.shuffled(rng).toMutableList()

    var attempts = 0
    while (placed.size < targetCount && attempts < size * size * 6) {
        attempts++
        val candidate = allCells.firstOrNull { pos ->
            pos !in placed && (0..3).any { d -> rayIsClear(pos.first, pos.second, d, size, placed.keys) }
        } ?: break
        allCells.remove(candidate)

        val validDirs = (0..3).filter { d ->
            rayIsClear(candidate.first, candidate.second, d, size, placed.keys)
        }
        val chosenDir = validDirs.maxByOrNull { d ->
            val (dr, dc) = when (d) {
                0 -> -1 to 0
                1 -> 0 to 1
                2 -> 1 to 0
                else -> 0 to -1
            }
            val backR = candidate.first - dr
            val backC = candidate.second - dc
            val hasBackNeighbor = backR in 0 until size && backC in 0 until size
            (if (hasBackNeighbor) 2 else 0) + rng.nextInt(3)
        } ?: validDirs.first()

        placed[candidate] = ArrowTile(candidate.first, candidate.second, chosenDir)
    }

    return ArrowsPuzzle(size, placed)
}

@Composable
private fun FlyingOutArrowOverlay(
    arrow: ArrowTile,
    onDone: () -> Unit
) {
    val progress = remember(arrow) { Animatable(0f) }
    LaunchedEffect(arrow) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing)
        )
        onDone()
    }
    val (dr, dc) = when (arrow.dir) {
        0 -> -1f to 0f
        1 -> 0f to 1f
        2 -> 1f to 0f
        else -> 0f to -1f
    }
    val dirColor = dirColorFor(arrow.dir)
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp)
            .graphicsLayer {
                val p = progress.value
                translationX = dc * size.width * 1.45f * p
                translationY = dr * size.height * 1.45f * p
                alpha = (1f - p * 0.9f).coerceIn(0f, 1f)
                val s = 1f + p * 0.12f
                scaleX = s
                scaleY = s
            }
    ) {
        drawCrispArrow(arrow.dir, dirColor)
    }
}

@Composable
fun ArrowsGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.ARROWS
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generateArrowsPuzzle(level) }
    var remaining by remember(level, runKey) { mutableStateOf(puzzle.arrows) }
    var flyingOut by remember(level, runKey) { mutableStateOf<Map<Pair<Int, Int>, ArrowTile>>(emptyMap()) }
    var blockedCell by remember(level, runKey) { mutableStateOf<Pair<Int, Int>?>(null) }
    var blockedSeq by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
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

    LaunchedEffect(blockedCell, blockedSeq) {
        if (blockedCell != null) {
            delay(340L)
            blockedCell = null
        }
    }

    val totalInitial = puzzle.arrows.size
    val won = finished && remaining.isEmpty()
    val stars = when {
        !won -> 0
        mistakes == 0 -> 3
        mistakes <= 3 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Осталось: ${remaining.size}/$totalInitial • Ошибки: $mistakes",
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
                            imageVector = Icons.AutoMirrored.Filled.TrendingFlat,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = if (blockedCell != null) {
                                "Путь перекрыт другой стрелкой!"
                            } else {
                                "Нажимайте на стрелки со свободным выходом"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (blockedCell != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    val boardDim = minOf(maxWidth, maxHeight, 400.dp)
                    val n = puzzle.size
                    Column(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (r in 0 until n) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                for (c in 0 until n) {
                                    val pos = r to c
                                    val arrow = remaining[pos]
                                    val departingArrow = flyingOut[pos]
                                    val isBlockedFlash = blockedCell == pos
                                    val dirColor = if (arrow != null) dirColorFor(arrow.dir) else Color.Transparent

                                    val shakeOffset = remember(level, runKey, pos) { Animatable(0f) }
                                    LaunchedEffect(isBlockedFlash, blockedSeq) {
                                        if (isBlockedFlash) {
                                            for (x in listOf(-9f, 9f, -6f, 6f, -3f, 0f)) {
                                                shakeOffset.animateTo(x, tween(42, easing = FastOutSlowInEasing))
                                            }
                                        }
                                    }

                                    val tileScale by animateFloatAsState(
                                        targetValue = if (isBlockedFlash) 0.92f else 1f,
                                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                        label = "arrow_tile_scale"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                translationX = shakeOffset.value
                                                scaleX = tileScale
                                                scaleY = tileScale
                                            }
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isBlockedFlash -> MaterialTheme.colorScheme.error.copy(alpha = 0.28f)
                                                    arrow != null -> dirColor.copy(alpha = 0.16f)
                                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                                }
                                            )
                                            .border(
                                                width = if (arrow != null) 1.5.dp else 0.5.dp,
                                                color = when {
                                                    isBlockedFlash -> MaterialTheme.colorScheme.error
                                                    arrow != null -> dirColor.copy(alpha = 0.65f)
                                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable(enabled = arrow != null && !finished) {
                                                if (arrow != null) {
                                                    if (rayIsClear(r, c, arrow.dir, n, remaining.keys)) {
                                                        val next = remaining.toMutableMap()
                                                        next.remove(pos)
                                                        remaining = next
                                                        flyingOut = flyingOut + (pos to arrow)
                                                        moves++
                                                        score += 40 + level * 2
                                                        if (next.isEmpty()) {
                                                            finished = true
                                                            if (!resultRecorded) {
                                                                resultRecorded = true
                                                                val finalScore = (score + (5 - mistakes).coerceAtLeast(0) * 100).coerceAtLeast(250)
                                                                score = finalScore
                                                                val s = when {
                                                                    mistakes == 0 -> 3
                                                                    mistakes <= 3 -> 2
                                                                    else -> 1
                                                                }
                                                                onResult(s, finalScore, elapsedMs)
                                                            }
                                                        }
                                                    } else {
                                                        blockedCell = pos
                                                        blockedSeq++
                                                        mistakes++
                                                    }
                                                }
                                            }
                                            .testTag("arrows_cell_${r}_$c"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (arrow != null) {
                                            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                                val tint = if (isBlockedFlash) Color(0xFFEF4444) else dirColor
                                                drawCrispArrow(arrow.dir, tint)
                                            }
                                        } else if (departingArrow != null) {
                                            FlyingOutArrowOverlay(
                                                arrow = departingArrow,
                                                onDone = { flyingOut = flyingOut - pos }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AutoResizeText(
                    text = "Освободите все стрелки без столкновений",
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
                    message = "Поле очищено! Ошибок: $mistakes",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
