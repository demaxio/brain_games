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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class ShikakuRect(
    val r1: Int,
    val c1: Int,
    val r2: Int,
    val c2: Int
) {
    val area: Int get() = (r2 - r1 + 1) * (c2 - c1 + 1)
    fun contains(r: Int, c: Int): Boolean = r in r1..r2 && c in c1..c2
    fun overlaps(other: ShikakuRect): Boolean =
        r1 <= other.r2 && r2 >= other.r1 && c1 <= other.c2 && c2 >= other.c1
}

private data class ShikakuClue(
    val r: Int,
    val c: Int,
    val value: Int
)

private data class ShikakuPuzzle(
    val gridSize: Int,
    val clues: List<ShikakuClue>,
    val solution: List<ShikakuRect>
)

private val SHIKAKU_PALETTE = listOf(
    Color(0xFF6366F1),
    Color(0xFF06B6D4),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFF43F5E),
    Color(0xFFA855F7),
    Color(0xFF3B82F6),
    Color(0xFF14B8A6)
)

private fun generateShikakuPuzzle(level: Int): ShikakuPuzzle {
    val gridSize = when (level) {
        in 1..18 -> 4
        in 19..38 -> 5
        in 39..60 -> 6
        else -> 7
    }
    val maxArea = when (level) {
        in 1..18 -> 4
        in 19..38 -> 6
        in 39..60 -> 8
        else -> 10
    }
    val rng = Random(level * 6131 + gridSize * 97)

    // Recursively split rectangles into valid Shikaku regions
    val rects = mutableListOf<ShikakuRect>()
    fun split(r1: Int, c1: Int, r2: Int, c2: Int) {
        val h = r2 - r1 + 1
        val w = c2 - c1 + 1
        val area = h * w
        val mustSplit = area > maxArea || (area >= 4 && rng.nextFloat() < 0.72f)
        if (!mustSplit || (h == 1 && w == 1)) {
            rects.add(ShikakuRect(r1, c1, r2, c2))
            return
        }
        val canSplitH = h >= 2
        val canSplitW = w >= 2
        val splitHorizontally = when {
            canSplitH && canSplitW -> if (h > w) true else if (w > h) false else rng.nextBoolean()
            canSplitH -> true
            else -> false
        }
        if (splitHorizontally) {
            val cut = rng.nextInt(r1, r2) // r1..cut and (cut+1)..r2
            split(r1, c1, cut, c2)
            split(cut + 1, c1, r2, c2)
        } else {
            val cut = rng.nextInt(c1, c2)
            split(r1, c1, r2, cut)
            split(r1, cut + 1, r2, c2)
        }
    }

    split(0, 0, gridSize - 1, gridSize - 1)

    // Merge tiny 1x1 rectangles with an adjacent rectangle of same height/width if possible
    val merged = rects.toMutableList()
    var changed = true
    while (changed) {
        changed = false
        val singleIdx = merged.indexOfFirst { it.area == 1 }
        if (singleIdx >= 0) {
            val s = merged[singleIdx]
            val partnerIdx = merged.indexOfFirst { other ->
                other !== s && (
                    (other.r1 == s.r1 && other.r2 == s.r2 && (other.c2 + 1 == s.c1 || s.c2 + 1 == other.c1)) ||
                        (other.c1 == s.c1 && other.c2 == s.c2 && (other.r2 + 1 == s.r1 || s.r2 + 1 == other.r1))
                    )
            }
            if (partnerIdx >= 0) {
                val p = merged[partnerIdx]
                val combined = ShikakuRect(
                    minOf(s.r1, p.r1),
                    minOf(s.c1, p.c1),
                    maxOf(s.r2, p.r2),
                    maxOf(s.c2, p.c2)
                )
                val hi = maxOf(singleIdx, partnerIdx)
                val lo = minOf(singleIdx, partnerIdx)
                merged.removeAt(hi)
                merged.removeAt(lo)
                merged.add(combined)
                changed = true
            }
        }
    }

    val clues = merged.map { rect ->
        val cr = rng.nextInt(rect.r1, rect.r2 + 1)
        val cc = rng.nextInt(rect.c1, rect.c2 + 1)
        ShikakuClue(cr, cc, rect.area)
    }
    return ShikakuPuzzle(gridSize, clues, merged)
}

@Composable
fun ShikakuGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.SHIKAKU
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generateShikakuPuzzle(level) }

    var placedRects by remember(level, runKey) { mutableStateOf<List<Pair<ShikakuRect, Int>>>(emptyList()) }
    var dragStart by remember(level, runKey) { mutableStateOf<Pair<Int, Int>?>(null) }
    var dragEnd by remember(level, runKey) { mutableStateOf<Pair<Int, Int>?>(null) }
    var colorCounter by remember(level, runKey) { mutableIntStateOf(0) }
    var hintsUsed by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    fun isRectValid(rect: ShikakuRect): Boolean {
        val inside = puzzle.clues.filter { rect.contains(it.r, it.c) }
        return inside.size == 1 && inside[0].value == rect.area
    }

    val coveredCount = remember(placedRects, puzzle) {
        placedRects.sumOf { (rect, _) -> if (isRectValid(rect)) rect.area else 0 }
    }
    val totalCells = puzzle.gridSize * puzzle.gridSize

    fun checkSolved(rects: List<Pair<ShikakuRect, Int>>) {
        val validArea = rects.sumOf { (r, _) -> if (isRectValid(r)) r.area else 0 }
        val allDisjoint = rects.indices.all { i ->
            (i + 1 until rects.size).none { j -> rects[i].first.overlaps(rects[j].first) }
        }
        if (allDisjoint && validArea == totalCells && rects.all { isRectValid(it.first) }) {
            finished = true
            if (!resultRecorded) {
                resultRecorded = true
                val timeBonus = ((120_000L - elapsedMs).coerceAtLeast(0L) / 400L).toInt()
                val finalScore = (900 + level * 30 + timeBonus - hintsUsed * 120).coerceAtLeast(250)
                score = finalScore
                val stars = when {
                    hintsUsed == 0 && elapsedMs < 120_000L -> 3
                    hintsUsed <= 2 -> 2
                    else -> 1
                }
                onResult(stars, finalScore, elapsedMs)
            }
        }
    }

    val won = finished && coveredCount == totalCells
    val stars = when {
        !won -> 0
        hintsUsed == 0 && elapsedMs < 120_000L -> 3
        hintsUsed <= 2 -> 2
        else -> 1
    }

    val previewRect = if (dragStart != null && dragEnd != null) {
        ShikakuRect(
            minOf(dragStart!!.first, dragEnd!!.first),
            minOf(dragStart!!.second, dragEnd!!.second),
            maxOf(dragStart!!.first, dragEnd!!.first),
            maxOf(dragStart!!.second, dragEnd!!.second)
        )
    } else null

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Поле: $coveredCount/$totalCells",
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
                    val infoText = if (previewRect != null) {
                        val h = previewRect.r2 - previewRect.r1 + 1
                        val w = previewRect.c2 - previewRect.c1 + 1
                        "Выделение: $w × $h = ${previewRect.area}"
                    } else {
                        "Проведите пальцем, чтобы выделить прямоугольник"
                    }
                    AutoResizeText(
                        text = infoText,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (previewRect != null) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                // Grid board
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val boardDim = minOf(maxWidth, maxHeight, 400.dp)
                    var boardSizePx by remember { mutableStateOf(IntSize.Zero) }
                    val n = puzzle.gridSize

                    fun offsetToCell(offset: Offset): Pair<Int, Int>? {
                        if (boardSizePx.width <= 0 || boardSizePx.height <= 0) return null
                        val c = ((offset.x / boardSizePx.width) * n).toInt().coerceIn(0, n - 1)
                        val r = ((offset.y / boardSizePx.height) * n).toInt().coerceIn(0, n - 1)
                        return r to c
                    }

                    Box(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(2.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .onSizeChanged { boardSizePx = it }
                            .pointerInput(level, runKey, finished, placedRects) {
                                if (finished) return@pointerInput
                                detectTapGestures { offset ->
                                    val cell = offsetToCell(offset) ?: return@detectTapGestures
                                    val hit = placedRects.firstOrNull { it.first.contains(cell.first, cell.second) }
                                    if (hit != null) {
                                        placedRects = placedRects.filterNot { it === hit }
                                    }
                                }
                            }
                            .pointerInput(level, runKey, finished) {
                                if (finished) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val cell = offsetToCell(offset)
                                        dragStart = cell
                                        dragEnd = cell
                                    },
                                    onDrag = { change, _ ->
                                        val cell = offsetToCell(change.position)
                                        if (cell != null) dragEnd = cell
                                    },
                                    onDragEnd = {
                                        val s = dragStart
                                        val e = dragEnd
                                        dragStart = null
                                        dragEnd = null
                                        if (s != null && e != null) {
                                            val newRect = ShikakuRect(
                                                minOf(s.first, e.first),
                                                minOf(s.second, e.second),
                                                maxOf(s.first, e.first),
                                                maxOf(s.second, e.second)
                                            )
                                            // Remove overlapping rectangles and add new one
                                            val nonOverlapping = placedRects.filterNot { it.first.overlaps(newRect) }
                                            val updated = nonOverlapping + (newRect to (colorCounter++ % SHIKAKU_PALETTE.size))
                                            placedRects = updated
                                            checkSolved(updated)
                                        }
                                    },
                                    onDragCancel = {
                                        dragStart = null
                                        dragEnd = null
                                    }
                                )
                            }
                            .testTag("shikaku_board")
                    ) {
                        // Draw rectangles & grid lines
                        val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cellW = size.width / n
                            val cellH = size.height / n

                            // Placed rectangles
                            placedRects.forEach { (rect, cIdx) ->
                                val baseCol = SHIKAKU_PALETTE[cIdx % SHIKAKU_PALETTE.size]
                                val valid = isRectValid(rect)
                                val fillCol = if (valid) baseCol.copy(alpha = 0.28f) else Color(0xFFEF4444).copy(alpha = 0.22f)
                                val strokeCol = if (valid) baseCol else Color(0xFFEF4444)
                                val topLeft = Offset(rect.c1 * cellW + 3f, rect.r1 * cellH + 3f)
                                val rectSize = Size(
                                    (rect.c2 - rect.c1 + 1) * cellW - 6f,
                                    (rect.r2 - rect.r1 + 1) * cellH - 6f
                                )
                                drawRoundRect(
                                    color = fillCol,
                                    topLeft = topLeft,
                                    size = rectSize,
                                    cornerRadius = CornerRadius(14f, 14f)
                                )
                                drawRoundRect(
                                    color = strokeCol,
                                    topLeft = topLeft,
                                    size = rectSize,
                                    cornerRadius = CornerRadius(14f, 14f),
                                    style = Stroke(width = 5f)
                                )
                            }

                            // Active drag preview
                            previewRect?.let { rect ->
                                val topLeft = Offset(rect.c1 * cellW + 3f, rect.r1 * cellH + 3f)
                                val rectSize = Size(
                                    (rect.c2 - rect.c1 + 1) * cellW - 6f,
                                    (rect.r2 - rect.r1 + 1) * cellH - 6f
                                )
                                drawRoundRect(
                                    color = accent.copy(alpha = 0.28f),
                                    topLeft = topLeft,
                                    size = rectSize,
                                    cornerRadius = CornerRadius(14f, 14f)
                                )
                                drawRoundRect(
                                    color = accent,
                                    topLeft = topLeft,
                                    size = rectSize,
                                    cornerRadius = CornerRadius(14f, 14f),
                                    style = Stroke(width = 6f)
                                )
                            }

                            // Grid lines
                            for (i in 1 until n) {
                                drawLine(gridLineColor, Offset(i * cellW, 0f), Offset(i * cellW, size.height), strokeWidth = 1.5f)
                                drawLine(gridLineColor, Offset(0f, i * cellH), Offset(size.width, i * cellH), strokeWidth = 1.5f)
                            }
                        }

                        // Clue numbers overlay
                        Column(modifier = Modifier.fillMaxSize()) {
                            for (r in 0 until n) {
                                Row(modifier = Modifier.weight(1f)) {
                                    for (c in 0 until n) {
                                        val clue = puzzle.clues.firstOrNull { it.r == r && it.c == c }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (clue != null) {
                                                Text(
                                                    text = "${clue.value}",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = when (n) {
                                                            4 -> 22.sp
                                                            5 -> 19.sp
                                                            6 -> 17.sp
                                                            else -> 15.sp
                                                        }
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Controls Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (placedRects.isNotEmpty() && !finished) {
                                placedRects = placedRects.dropLast(1)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("shikaku_undo_button"),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        AutoResizeText("Отменить")
                    }
                    OutlinedButton(
                        onClick = {
                            if (!finished) placedRects = emptyList()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("shikaku_clear_button"),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        AutoResizeText("Очистить")
                    }
                    OutlinedButton(
                        onClick = {
                            if (finished) return@OutlinedButton
                            val missingSolution = puzzle.solution.firstOrNull { sol ->
                                placedRects.none { it.first == sol }
                            }
                            if (missingSolution != null) {
                                hintsUsed++
                                val cleaned = placedRects.filterNot { it.first.overlaps(missingSolution) }
                                val updated = cleaned + (missingSolution to (colorCounter++ % SHIKAKU_PALETTE.size))
                                placedRects = updated
                                checkSolved(updated)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("shikaku_hint_button"),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        AutoResizeText("Подсказка")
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
                    message = "Все прямоугольники найдены! Подсказок: $hintsUsed",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
