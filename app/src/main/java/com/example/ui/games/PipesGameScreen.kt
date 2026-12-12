package com.example.ui.games

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.filled.Loop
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
private data class LoopsLevel(
    val size: Int,
    val masks: List<Int>
)

private fun rotateLoopMask(mask: Int): Int {
    var out = 0
    if ((mask and 1) != 0) out = out or 2
    if ((mask and 2) != 0) out = out or 4
    if ((mask and 4) != 0) out = out or 8
    if ((mask and 8) != 0) out = out or 1
    return out
}

private fun evaluateLoopConnections(size: Int, masks: List<Int>): Pair<Int, Int> {
    var totalPorts = 0
    var matchedPorts = 0

    for (r in 0 until size) {
        for (c in 0 until size) {
            val idx = r * size + c
            val m = masks[idx]
            if ((m and 1) != 0) {
                totalPorts++
                if (r > 0 && (masks[(r - 1) * size + c] and 4) != 0) matchedPorts++
            }
            if ((m and 2) != 0) {
                totalPorts++
                if (c < size - 1 && (masks[r * size + c + 1] and 8) != 0) matchedPorts++
            }
            if ((m and 4) != 0) {
                totalPorts++
                if (r < size - 1 && (masks[(r + 1) * size + c] and 1) != 0) matchedPorts++
            }
            if ((m and 8) != 0) {
                totalPorts++
                if (c > 0 && (masks[r * size + c - 1] and 2) != 0) matchedPorts++
            }
        }
    }
    return matchedPorts to totalPorts
}

private fun isCellFullyMatched(size: Int, masks: List<Int>, r: Int, c: Int): Boolean {
    val m = masks[r * size + c]
    if (m == 0) return true
    if ((m and 1) != 0 && (r == 0 || (masks[(r - 1) * size + c] and 4) == 0)) return false
    if ((m and 2) != 0 && (c == size - 1 || (masks[r * size + c + 1] and 8) == 0)) return false
    if ((m and 4) != 0 && (r == size - 1 || (masks[(r + 1) * size + c] and 1) == 0)) return false
    if ((m and 8) != 0 && (c == 0 || (masks[r * size + c - 1] and 2) == 0)) return false
    return true
}

private fun generateLoopsLevel(level: Int): LoopsLevel {
    val size = when (level) {
        in 1..20 -> 4
        in 21..44 -> 5
        in 45..64 -> 6
        else -> 7
    }
    val rng = Random(level * 9137 + size * 43)
    val solved = IntArray(size * size)

    // Create closed loops & organic network using edge activation (Infinity Loop style)
    val edgeDensity = (0.44f + level * 0.0028f).coerceAtMost(0.65f)
    for (r in 0 until size) {
        for (c in 0 until size) {
            if (c < size - 1 && rng.nextFloat() < edgeDensity) {
                solved[r * size + c] = solved[r * size + c] or 2
                solved[r * size + c + 1] = solved[r * size + c + 1] or 8
            }
            if (r < size - 1 && rng.nextFloat() < edgeDensity) {
                solved[r * size + c] = solved[r * size + c] or 4
                solved[(r + 1) * size + c] = solved[(r + 1) * size + c] or 1
            }
        }
    }

    // Guarantee at least one rich closed cycle in the center
    val r0 = rng.nextInt(size - 1)
    val c0 = rng.nextInt(size - 1)
    val c1 = c0 + 1
    val r1 = r0 + 1
    solved[r0 * size + c0] = solved[r0 * size + c0] or 2 or 4
    solved[r0 * size + c1] = solved[r0 * size + c1] or 8 or 4
    solved[r1 * size + c0] = solved[r1 * size + c0] or 1 or 2
    solved[r1 * size + c1] = solved[r1 * size + c1] or 1 or 8

    // Scramble orientations for every rotatable cell
    val scrambled = MutableList(size * size) { idx ->
        val m = solved[idx]
        if (m == 0 || m == 15) m
        else {
            val rots = rng.nextInt(1, 4)
            var res = m
            repeat(rots) { res = rotateLoopMask(res) }
            res
        }
    }

    // Ensure puzzle never starts already solved
    val (mPorts, tPorts) = evaluateLoopConnections(size, scrambled)
    if (mPorts == tPorts) {
        val candidate = scrambled.indexOfFirst { it != 0 && it != 15 && rotateLoopMask(it) != it }
        if (candidate >= 0) {
            scrambled[candidate] = rotateLoopMask(scrambled[candidate])
        }
    }

    return LoopsLevel(size, scrambled)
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
    val puzzle = remember(level, runKey) { generateLoopsLevel(level) }
    var masks by remember(level, runKey) { mutableStateOf(puzzle.masks) }
    var tapRotations by remember(level, runKey) { mutableStateOf(List(puzzle.masks.size) { 0 }) }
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

    val (matchedPorts, totalPorts) = remember(masks, puzzle) {
        evaluateLoopConnections(puzzle.size, masks)
    }

    val won = finished && totalPorts > 0 && matchedPorts == totalPorts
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
        statusBadge = "Стыки: $matchedPorts/$totalPorts • Ходы: $moves",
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
                            imageVector = Icons.Filled.Loop,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = if (won) {
                                "Все контуры замкнуты!"
                            } else {
                                "Поворачивайте элементы, чтобы сомкнуть все петли"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (won) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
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
                            .border(1.5.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (r in 0 until n) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                for (c in 0 until n) {
                                    val idx = r * n + c
                                    val baseMask = puzzle.masks[idx]
                                    val m = masks[idx]
                                    val cellMatched = isCellFullyMatched(n, masks, r, c)
                                    val lineColor by animateColorAsState(
                                        targetValue = when {
                                            won -> Color(0xFF10B981)
                                            cellMatched && m != 0 -> accent
                                            else -> Color(0xFF64748B)
                                        },
                                        animationSpec = tween(220),
                                        label = "pipe_color"
                                    )
                                    val visualRotation by animateFloatAsState(
                                        targetValue = tapRotations[idx] * 90f,
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                                        label = "pipe_rotation"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (m != 0 && cellMatched) accent.copy(alpha = 0.08f)
                                                else Color.Transparent
                                            )
                                            .clickable(enabled = m != 0 && m != 15 && !finished) {
                                                val next = masks.toMutableList()
                                                next[idx] = rotateLoopMask(m)
                                                masks = next
                                                val nextRots = tapRotations.toMutableList()
                                                nextRots[idx] = nextRots[idx] + 1
                                                tapRotations = nextRots
                                                moves++
                                                val (mp, tp) = evaluateLoopConnections(n, next)
                                                if (tp > 0 && mp == tp) {
                                                    finished = true
                                                    if (!resultRecorded) {
                                                        resultRecorded = true
                                                        val finalScore = (980 + level * 25 - moves * 8).coerceAtLeast(250)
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
                                            .testTag("loops_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (baseMask != 0) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val w = size.width
                                                val h = size.height
                                                val cx = w / 2f
                                                val cy = h / 2f
                                                val strokeW = minOf(w, h) * 0.22f
                                                val bitCount = Integer.bitCount(baseMask)

                                                rotate(degrees = visualRotation, pivot = Offset(cx, cy)) {
                                                    when {
                                                        // Single cap (end-loop teardrop node)
                                                        bitCount == 1 -> {
                                                            val target = when (baseMask) {
                                                                1 -> Offset(cx, 0f)
                                                                2 -> Offset(w, cy)
                                                                4 -> Offset(cx, h)
                                                                else -> Offset(0f, cy)
                                                            }
                                                            drawLine(lineColor, Offset(cx, cy), target, strokeW, StrokeCap.Round)
                                                            drawCircle(lineColor, radius = minOf(w, h) * 0.22f, center = Offset(cx, cy))
                                                            drawCircle(Color(0xFF0B1021), radius = minOf(w, h) * 0.09f, center = Offset(cx, cy))
                                                        }
                                                        // Straight line
                                                        baseMask == 5 -> {
                                                            drawLine(lineColor, Offset(cx, 0f), Offset(cx, h), strokeW, StrokeCap.Butt)
                                                        }
                                                        baseMask == 10 -> {
                                                            drawLine(lineColor, Offset(0f, cy), Offset(w, cy), strokeW, StrokeCap.Butt)
                                                        }
                                                        // Smooth curved 90° arcs (Infinity Loop corners)
                                                        bitCount == 2 -> {
                                                            val (topLeftOffset, startAngle) = when (baseMask) {
                                                                3 -> Offset(cx, -cy) to 90f     // Up + Right
                                                                6 -> Offset(cx, cy) to 180f     // Right + Down
                                                                12 -> Offset(-cx, cy) to 270f   // Down + Left
                                                                else -> Offset(-cx, -cy) to 0f  // Left + Up (9)
                                                            }
                                                            drawArc(
                                                                color = lineColor,
                                                                startAngle = startAngle,
                                                                sweepAngle = 90f,
                                                                useCenter = false,
                                                                topLeft = topLeftOffset,
                                                                size = Size(w, h),
                                                                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                                            )
                                                        }
                                                        // T-junction or Cross
                                                        else -> {
                                                            if ((baseMask and 1) != 0) drawLine(lineColor, Offset(cx, cy), Offset(cx, 0f), strokeW, StrokeCap.Butt)
                                                            if ((baseMask and 2) != 0) drawLine(lineColor, Offset(cx, cy), Offset(w, cy), strokeW, StrokeCap.Butt)
                                                            if ((baseMask and 4) != 0) drawLine(lineColor, Offset(cx, cy), Offset(cx, h), strokeW, StrokeCap.Butt)
                                                            if ((baseMask and 8) != 0) drawLine(lineColor, Offset(cx, cy), Offset(0f, cy), strokeW, StrokeCap.Butt)
                                                            drawCircle(lineColor, radius = strokeW * 0.52f, center = Offset(cx, cy))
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

                AutoResizeText(
                    text = "Нажмите на плитку для поворота на 90°",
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
                    message = "Все петли замкнуты за $moves ходов!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
