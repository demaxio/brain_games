package com.example.ui.games

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class EscapeBlock(
    val id: Int,
    val r: Int,
    val c: Int,
    val len: Int,
    val horizontal: Boolean,
    val isTarget: Boolean = false
)

private data class EscapeLevel(
    val gridSize: Int,
    val exitRow: Int,
    val blocks: List<EscapeBlock>,
    val parMoves: Int
)

private fun buildOccupiedGrid(gridSize: Int, blocks: List<EscapeBlock>, excludeId: Int = -1): Array<IntArray> {
    val g = Array(gridSize) { IntArray(gridSize) { -1 } }
    blocks.forEach { b ->
        if (b.id != excludeId) {
            for (k in 0 until b.len) {
                val rr = if (b.horizontal) b.r else b.r + k
                val cc = if (b.horizontal) b.c + k else b.c
                if (rr in 0 until gridSize && cc in 0 until gridSize) {
                    g[rr][cc] = b.id
                }
            }
        }
    }
    return g
}

private fun canMoveBlock(gridSize: Int, blocks: List<EscapeBlock>, blockIdx: Int, delta: Int): Boolean {
    val b = blocks[blockIdx]
    val occ = buildOccupiedGrid(gridSize, blocks, b.id)
    val nr = if (b.horizontal) b.r else b.r + delta
    val nc = if (b.horizontal) b.c + delta else b.c
    for (k in 0 until b.len) {
        val rr = if (b.horizontal) nr else nr + k
        val cc = if (b.horizontal) nc + k else nc
        if (rr !in 0 until gridSize || cc !in 0 until gridSize) return false
        if (occ[rr][cc] != -1) return false
    }
    return true
}

private fun findMinMovesToExit(gridSize: Int, initial: List<EscapeBlock>): Int {
    fun encode(list: List<EscapeBlock>): String = list.joinToString(",") { "${it.r}:${it.c}" }
    val visited = HashSet<String>()
    val queue = ArrayDeque<Pair<List<EscapeBlock>, Int>>()
    val startKey = encode(initial)
    visited.add(startKey)
    queue.addLast(initial to 0)

    while (queue.isNotEmpty() && visited.size < 4500) {
        val (state, dist) = queue.removeFirst()
        val target = state[0]
        if (target.c + target.len == gridSize) return dist
        for (i in state.indices) {
            for (delta in listOf(-1, 1)) {
                if (canMoveBlock(gridSize, state, i, delta)) {
                    val b = state[i]
                    val nextList = state.toMutableList()
                    nextList[i] = if (b.horizontal) b.copy(c = b.c + delta) else b.copy(r = b.r + delta)
                    val key = encode(nextList)
                    if (visited.add(key)) {
                        queue.addLast(nextList to dist + 1)
                    }
                }
            }
        }
    }
    return -1
}

private fun generateBlockEscapeLevel(level: Int): EscapeLevel {
    val gridSize = when {
        level <= 20 -> 5
        level <= 54 -> 6
        else -> 7
    }
    val exitRow = gridSize / 2
    val targetBlockCount = when {
        level <= 13 -> 5
        level <= 26 -> 7
        level <= 40 -> 9
        level <= 54 -> 10
        else -> 13
    }
    val minExpectedMoves = when {
        level <= 13 -> 3
        level <= 26 -> 5
        level <= 40 -> 7
        level <= 54 -> 9
        else -> 11
    }

    var bestPuzzle: EscapeLevel? = null
    for (attempt in 0 until 24) {
        val rng = Random(level * 4099 + attempt * 131 + 7)
        val blocks = mutableListOf<EscapeBlock>()
        blocks.add(EscapeBlock(id = 0, r = exitRow, c = gridSize - 2, len = 2, horizontal = true, isTarget = true))

        var tries = 0
        while (blocks.size < targetBlockCount && tries < 95) {
            tries++
            val horiz = rng.nextBoolean()
            val len = if (gridSize >= 6 && rng.nextInt(if (level >= 55) 3 else 4) == 0) 3 else 2
            val r = if (horiz) rng.nextInt(gridSize) else rng.nextInt(gridSize - len + 1)
            val c = if (horiz) rng.nextInt(gridSize - len + 1) else rng.nextInt(gridSize)
            if (horiz && r == exitRow) continue

            val candidate = EscapeBlock(id = blocks.size, r = r, c = c, len = len, horizontal = horiz)
            val occ = buildOccupiedGrid(gridSize, blocks)
            var fits = true
            for (k in 0 until len) {
                val rr = if (horiz) r else r + k
                val cc = if (horiz) c + k else c
                if (occ[rr][cc] != -1) {
                    fits = false
                    break
                }
            }
            if (fits) blocks.add(candidate)
        }

        val scrambled = blocks.toMutableList()
        repeat(90 + level * 2) {
            val idx = rng.nextInt(scrambled.size)
            val delta = if (rng.nextBoolean()) -1 else 1
            if (canMoveBlock(gridSize, scrambled, idx, delta)) {
                val b = scrambled[idx]
                scrambled[idx] = if (b.horizontal) b.copy(c = b.c + delta) else b.copy(r = b.r + delta)
            }
        }

        val minMoves = findMinMovesToExit(gridSize, scrambled)
        if (minMoves >= minExpectedMoves) {
            return EscapeLevel(gridSize, exitRow, scrambled, minMoves)
        }
        if (minMoves >= 2 && (bestPuzzle == null || minMoves > bestPuzzle.parMoves)) {
            bestPuzzle = EscapeLevel(gridSize, exitRow, scrambled, minMoves)
        }
    }

    if (bestPuzzle != null) return bestPuzzle

    val fallback = listOf(
        EscapeBlock(0, exitRow, 0, 2, horizontal = true, isTarget = true),
        EscapeBlock(1, 0, 2, 3, horizontal = false),
        EscapeBlock(2, 3, 1, 2, horizontal = true),
        EscapeBlock(3, 1, 3, 2, horizontal = false),
        EscapeBlock(4, 0, 0, 2, horizontal = true)
    )
    return EscapeLevel(gridSize, exitRow, fallback, 4)
}

private val ESCAPE_PALETTE = listOf(
    Color(0xFFEF4444), // Target Red
    Color(0xFF3B82F6),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFF8B5CF6),
    Color(0xFF06B6D4),
    Color(0xFFEC4899),
    Color(0xFF14B8A6),
    Color(0xFFF97316),
    Color(0xFF6366F1),
    Color(0xFF84CC16)
)

@Composable
fun BlockEscapeGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.BLOCK_ESCAPE
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generateBlockEscapeLevel(level) }
    var blocks by remember(level, runKey) { mutableStateOf(puzzle.blocks) }
    var selectedId by remember(level, runKey) { mutableIntStateOf(0) }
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

    fun stepBlock(blockId: Int, delta: Int): Boolean {
        if (finished) return false
        val idx = blocks.indexOfFirst { it.id == blockId }
        if (idx < 0) return false
        if (canMoveBlock(puzzle.gridSize, blocks, idx, delta)) {
            val b = blocks[idx]
            val updated = blocks.toMutableList()
            val moved = if (b.horizontal) b.copy(c = b.c + delta) else b.copy(r = b.r + delta)
            updated[idx] = moved
            blocks = updated
            moves++
            if (moved.isTarget && moved.c + moved.len == puzzle.gridSize) {
                finished = true
                if (!resultRecorded) {
                    resultRecorded = true
                    val finalScore = (960 + level * 22 - (moves - puzzle.parMoves).coerceAtLeast(0) * 18).coerceAtLeast(250)
                    score = finalScore
                    val s = when {
                        moves <= puzzle.parMoves + 4 -> 3
                        moves <= puzzle.parMoves * 2 + 4 -> 2
                        else -> 1
                    }
                    onResult(s, finalScore, elapsedMs)
                }
            }
            return true
        }
        return false
    }

    fun slideSelectedToCell(targetR: Int, targetC: Int) {
        if (finished) return
        val b = blocks.firstOrNull { it.id == selectedId } ?: return
        if (b.horizontal && targetR == b.r) {
            if (targetC < b.c) {
                while (blocks.first { it.id == b.id }.c > targetC && stepBlock(b.id, -1)) {
                    // slide step by step while clear
                }
            } else if (targetC >= b.c + b.len) {
                while (blocks.first { it.id == b.id }.let { it.c + it.len - 1 } < targetC && stepBlock(b.id, 1)) {
                    // slide step by step while clear
                }
            }
        } else if (!b.horizontal && targetC == b.c) {
            if (targetR < b.r) {
                while (blocks.first { it.id == b.id }.r > targetR && stepBlock(b.id, -1)) {
                    // slide step by step while clear
                }
            } else if (targetR >= b.r + b.len) {
                while (blocks.first { it.id == b.id }.let { it.r + it.len - 1 } < targetR && stepBlock(b.id, 1)) {
                    // slide step by step while clear
                }
            }
        }
    }

    val selectedBlock = blocks.firstOrNull { it.id == selectedId } ?: blocks.first()
    val targetBlock = blocks.first { it.isTarget }
    val won = finished && targetBlock.c + targetBlock.len == puzzle.gridSize
    val stars = when {
        !won -> 0
        moves <= puzzle.parMoves + 4 -> 3
        moves <= puzzle.parMoves * 2 + 4 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Ходы: $moves • Цель: ~${puzzle.parMoves}",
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
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = "Сдвигайте блоки пальцем или нажатием по краю блока",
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
                    val boardDim = minOf(maxWidth, maxHeight, 370.dp)
                    val innerPad = 8.dp
                    val cellDim = (boardDim - innerPad * 2) / puzzle.gridSize
                    val cellDimPx = with(LocalDensity.current) { cellDim.toPx() }

                    Box(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(2.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            .padding(innerPad)
                    ) {
                        // Grid background cells + tap empty cell in line with selected block to slide it there
                        for (r in 0 until puzzle.gridSize) {
                            for (c in 0 until puzzle.gridSize) {
                                val isExitCell = r == puzzle.exitRow && c == puzzle.gridSize - 1
                                val onSelectedAxis = (selectedBlock.horizontal && r == selectedBlock.r) ||
                                    (!selectedBlock.horizontal && c == selectedBlock.c)
                                Box(
                                    modifier = Modifier
                                        .offset(x = cellDim * c, y = cellDim * r)
                                        .size(cellDim)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isExitCell -> Color(0xFF10B981).copy(alpha = 0.24f)
                                                onSelectedAxis -> ESCAPE_PALETTE[selectedBlock.id % ESCAPE_PALETTE.size].copy(alpha = 0.10f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                            }
                                        )
                                        .clickable(enabled = !finished && onSelectedAxis) {
                                            slideSelectedToCell(r, c)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isExitCell) {
                                        Text(
                                            text = "→",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF10B981)
                                        )
                                    }
                                }
                            }
                        }

                        // Movable touch-interactive blocks (direct drag + directional tap + fallback buttons)
                        blocks.forEach { block ->
                            val w = if (block.horizontal) cellDim * block.len else cellDim
                            val h = if (block.horizontal) cellDim else cellDim * block.len
                            val blockColor = ESCAPE_PALETTE[block.id % ESCAPE_PALETTE.size]
                            val isSelected = block.id == selectedId
                            val bIdx = blocks.indexOfFirst { it.id == block.id }.coerceAtLeast(0)
                            val canNegHere = canMoveBlock(puzzle.gridSize, blocks, bIdx, -1)
                            val canPosHere = canMoveBlock(puzzle.gridSize, blocks, bIdx, 1)

                            val animX by animateDpAsState(
                                targetValue = cellDim * block.c,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                                label = "escape_block_x"
                            )
                            val animY by animateDpAsState(
                                targetValue = cellDim * block.r,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                                label = "escape_block_y"
                            )
                            val selScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.03f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                label = "escape_block_scale"
                            )
                            var dragAccum by remember(block.id, level, runKey) { mutableFloatStateOf(0f) }

                            Box(
                                modifier = Modifier
                                    .offset(x = animX, y = animY)
                                    .size(w, h)
                                    .graphicsLayer {
                                        scaleX = selScale
                                        scaleY = selScale
                                    }
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(blockColor)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.Black.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .pointerInput(block.id, finished, level, runKey) {
                                        if (finished) return@pointerInput
                                        detectTapGestures { tapOffset ->
                                            selectedId = block.id
                                            val curIdx = blocks.indexOfFirst { it.id == block.id }
                                            if (curIdx < 0) return@detectTapGestures
                                            val canNeg = canMoveBlock(puzzle.gridSize, blocks, curIdx, -1)
                                            val canPos = canMoveBlock(puzzle.gridSize, blocks, curIdx, 1)
                                            val ratio = if (block.horizontal) {
                                                tapOffset.x / size.width.toFloat().coerceAtLeast(1f)
                                            } else {
                                                tapOffset.y / size.height.toFloat().coerceAtLeast(1f)
                                            }
                                            when {
                                                canNeg && !canPos -> stepBlock(block.id, -1)
                                                canPos && !canNeg -> stepBlock(block.id, 1)
                                                canNeg && canPos -> {
                                                    if (ratio < 0.5f) stepBlock(block.id, -1) else stepBlock(block.id, 1)
                                                }
                                            }
                                        }
                                    }
                                    .pointerInput(block.id, finished, cellDimPx, puzzle) {
                                        if (finished) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = {
                                                selectedId = block.id
                                                dragAccum = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragAccum += if (block.horizontal) dragAmount.x else dragAmount.y
                                                val stepThreshold = cellDimPx * 0.52f
                                                while (dragAccum >= stepThreshold) {
                                                    if (stepBlock(block.id, 1)) {
                                                        dragAccum -= cellDimPx
                                                    } else {
                                                        dragAccum = 0f
                                                        break
                                                    }
                                                }
                                                while (dragAccum <= -stepThreshold) {
                                                    if (stepBlock(block.id, -1)) {
                                                        dragAccum += cellDimPx
                                                    } else {
                                                        dragAccum = 0f
                                                        break
                                                    }
                                                }
                                            },
                                            onDragEnd = { dragAccum = 0f },
                                            onDragCancel = { dragAccum = 0f }
                                        )
                                    }
                                    .testTag("escape_block_${block.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                val label = when {
                                    block.isTarget -> "ВЫХОД →"
                                    block.horizontal && canNegHere && canPosHere -> "← · →"
                                    block.horizontal && canNegHere -> "←"
                                    block.horizontal && canPosHere -> "→"
                                    block.horizontal -> "↔"
                                    !block.horizontal && canNegHere && canPosHere -> "↑·↓"
                                    !block.horizontal && canNegHere -> "↑"
                                    !block.horizontal && canPosHere -> "↓"
                                    else -> "↕"
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Controls for selected block
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val canNeg = canMoveBlock(puzzle.gridSize, blocks, blocks.indexOfFirst { it.id == selectedBlock.id }.coerceAtLeast(0), -1)
                    val canPos = canMoveBlock(puzzle.gridSize, blocks, blocks.indexOfFirst { it.id == selectedBlock.id }.coerceAtLeast(0), 1)
                    Button(
                        onClick = { stepBlock(selectedBlock.id, -1) },
                        enabled = canNeg && !finished,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("escape_move_neg"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ESCAPE_PALETTE[selectedBlock.id % ESCAPE_PALETTE.size]
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(
                            imageVector = if (selectedBlock.horizontal) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.Filled.KeyboardArrowUp,
                            contentDescription = "Назад"
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(if (selectedBlock.horizontal) "Влево" else "Вверх")
                    }
                    Button(
                        onClick = { stepBlock(selectedBlock.id, 1) },
                        enabled = canPos && !finished,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("escape_move_pos"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ESCAPE_PALETTE[selectedBlock.id % ESCAPE_PALETTE.size]
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        AutoResizeText(if (selectedBlock.horizontal) "Вправо" else "Вниз")
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = if (selectedBlock.horizontal) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Вперёд"
                        )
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
                    message = "Блок выведен за $moves ходов!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
