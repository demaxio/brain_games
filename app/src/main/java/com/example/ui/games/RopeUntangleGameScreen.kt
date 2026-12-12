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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class UntangleLevel(
    val initialNodes: List<Offset>, // normalized [0.1f..0.9f]
    val edges: List<Pair<Int, Int>>
)

private fun segmentsIntersect(a: Offset, b: Offset, c: Offset, d: Offset): Boolean {
    fun ccw(p1: Offset, p2: Offset, p3: Offset): Float =
        (p3.y - p1.y) * (p2.x - p1.x) - (p2.y - p1.y) * (p3.x - p1.x)

    val d1 = ccw(a, c, d)
    val d2 = ccw(b, c, d)
    val d3 = ccw(a, b, c)
    val d4 = ccw(a, b, d)
    return (d1 * d2 < -1e-6f) && (d3 * d4 < -1e-6f)
}

private fun evaluateCrossings(
    nodes: List<Offset>,
    edges: List<Pair<Int, Int>>
): Pair<Int, Set<Int>> {
    var count = 0
    val crossingEdgeIndices = mutableSetOf<Int>()
    for (i in edges.indices) {
        val (u1, v1) = edges[i]
        for (j in i + 1 until edges.size) {
            val (u2, v2) = edges[j]
            if (u1 == u2 || u1 == v2 || v1 == u2 || v1 == v2) continue
            if (segmentsIntersect(nodes[u1], nodes[v1], nodes[u2], nodes[v2])) {
                count++
                crossingEdgeIndices.add(i)
                crossingEdgeIndices.add(j)
            }
        }
    }
    return count to crossingEdgeIndices
}

private fun generateUntangleLevel(level: Int): UntangleLevel {
    val nodeCount = (5 + (level - 1) / 11).coerceIn(5, 12)
    val rng = Random(level * 8191 + 17)

    // Construct a guaranteed planar graph: outer cycle + non-crossing polygon triangulation chords
    val edgeSet = linkedSetOf<Pair<Int, Int>>()
    fun addEdge(a: Int, b: Int) {
        val e = if (a < b) a to b else b to a
        edgeSet.add(e)
    }

    for (i in 0 until nodeCount) {
        addEdge(i, (i + 1) % nodeCount)
    }

    // Add non-crossing internal chords by ear-clipping / fan triangulation subsets
    val chordBudget = (nodeCount - 3).coerceAtLeast(1)
    val active = (0 until nodeCount).toMutableList()
    var addedChords = 0
    while (active.size > 3 && addedChords < chordBudget) {
        val pick = rng.nextInt(active.size)
        val prev = active[(pick - 1 + active.size) % active.size]
        val next = active[(pick + 1) % active.size]
        addEdge(prev, next)
        active.removeAt(pick)
        addedChords++
    }
    val edges = edgeSet.toList()

    // Scramble vertices on a circle until crossings >= 2
    var bestNodes: List<Offset> = emptyList()
    var bestCrossings = 0
    for (attempt in 0 until 20) {
        val perm = (0 until nodeCount).shuffled(rng)
        val candidate = MutableList(nodeCount) { Offset(0.5f, 0.5f) }
        perm.forEachIndexed { slot, nodeIdx ->
            val angle = -PI / 2.0 + (2.0 * PI * slot / nodeCount)
            val rad = 0.36f + (rng.nextFloat() - 0.5f) * 0.06f
            candidate[nodeIdx] = Offset(
                (0.5f + rad * cos(angle).toFloat()).coerceIn(0.12f, 0.88f),
                (0.5f + rad * sin(angle).toFloat()).coerceIn(0.12f, 0.88f)
            )
        }
        val (crossCount, _) = evaluateCrossings(candidate, edges)
        if (crossCount > bestCrossings) {
            bestCrossings = crossCount
            bestNodes = candidate
        }
        if (crossCount >= (nodeCount / 2).coerceAtLeast(2)) break
    }
    if (bestNodes.isEmpty()) {
        bestNodes = List(nodeCount) { i ->
            val angle = -PI / 2.0 + (2.0 * PI * i / nodeCount)
            Offset(0.5f + 0.35f * cos(angle).toFloat(), 0.5f + 0.35f * sin(angle).toFloat())
        }
    }

    return UntangleLevel(bestNodes, edges)
}

@Composable
fun RopeUntangleGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.ROPE_UNTANGLE
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generateUntangleLevel(level) }
    var nodes by remember(level, runKey) { mutableStateOf(puzzle.initialNodes) }
    var draggedIndex by remember(level, runKey) { mutableStateOf<Int?>(null) }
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

    val (crossings, crossingEdges) = remember(nodes, puzzle) {
        evaluateCrossings(nodes, puzzle.edges)
    }

    val won = finished && crossings == 0
    val stars = when {
        !won -> 0
        moves <= nodes.size * 2 -> 3
        moves <= nodes.size * 4 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Пересечения: $crossings • Узлы: ${nodes.size}",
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
                            imageVector = Icons.Filled.Hub,
                            contentDescription = null,
                            tint = if (crossings == 0) Color(0xFF10B981) else Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = if (crossings == 0) {
                                "Все нити распутаны!"
                            } else {
                                "Перетаскивайте узлы, чтобы убрать красные пересечения"
                            },
                            style = MaterialTheme.typography.labelLarge,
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
                    val boardDim = minOf(maxWidth, maxHeight, 410.dp)
                    Canvas(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(2.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            .pointerInput(level, runKey, finished) {
                                if (finished) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        var bestIdx: Int? = null
                                        var bestDist = Float.MAX_VALUE
                                        nodes.forEachIndexed { idx, pt ->
                                            val px = pt.x * w
                                            val py = pt.y * h
                                            val d = hypot(offset.x - px, offset.y - py)
                                            if (d < 70f && d < bestDist) {
                                                bestDist = d
                                                bestIdx = idx
                                            }
                                        }
                                        draggedIndex = bestIdx
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val idx = draggedIndex ?: return@detectDragGestures
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val nx = (change.position.x / w).coerceIn(0.08f, 0.92f)
                                        val ny = (change.position.y / h).coerceIn(0.08f, 0.92f)
                                        val updated = nodes.toMutableList()
                                        updated[idx] = Offset(nx, ny)
                                        nodes = updated
                                    },
                                    onDragEnd = {
                                        if (draggedIndex != null) {
                                            moves++
                                            draggedIndex = null
                                            val (c, _) = evaluateCrossings(nodes, puzzle.edges)
                                            if (c == 0) {
                                                finished = true
                                                if (!resultRecorded) {
                                                    resultRecorded = true
                                                    val finalScore = (960 + level * 24 - moves * 12).coerceAtLeast(250)
                                                    score = finalScore
                                                    val s = when {
                                                        moves <= nodes.size * 2 -> 3
                                                        moves <= nodes.size * 4 -> 2
                                                        else -> 1
                                                    }
                                                    onResult(s, finalScore, elapsedMs)
                                                }
                                            }
                                        }
                                    },
                                    onDragCancel = { draggedIndex = null }
                                )
                            }
                            .testTag("untangle_canvas")
                    ) {
                        val w = size.width
                        val h = size.height
                        val nodeRadius = minOf(w, h) * 0.044f

                        // Draw edges
                        puzzle.edges.forEachIndexed { idx, (u, v) ->
                            val isCrossing = idx in crossingEdges
                            val p1 = Offset(nodes[u].x * w, nodes[u].y * h)
                            val p2 = Offset(nodes[v].x * w, nodes[v].y * h)
                            drawLine(
                                color = if (isCrossing) Color(0xFFEF4444) else Color(0xFF10B981),
                                start = p1,
                                end = p2,
                                strokeWidth = if (isCrossing) 5.5f else 4.5f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Draw draggable vertices
                        nodes.forEachIndexed { idx, pt ->
                            val center = Offset(pt.x * w, pt.y * h)
                            val isDragged = idx == draggedIndex
                            drawCircle(
                                color = accent.copy(alpha = if (isDragged) 0.4f else 0.2f),
                                radius = nodeRadius * 1.45f,
                                center = center
                            )
                            drawCircle(
                                color = if (isDragged) Color(0xFFFBBF24) else accent,
                                radius = nodeRadius,
                                center = center
                            )
                            drawCircle(
                                color = Color.White,
                                radius = nodeRadius * 0.42f,
                                center = center
                            )
                        }
                    }
                }

                AutoResizeText(
                    text = "Зелёные линии не пересекаются • Красные пересекаются",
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
                    message = "Узел распутан за $moves перемещений!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
