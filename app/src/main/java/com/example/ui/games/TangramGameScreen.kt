package com.example.ui.games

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
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class TangramPiece(
    val id: Int,
    val cells: List<Pair<Int, Int>>, // normalized relative to (0, 0)
    val color: Color
) {
    val rows: Int get() = (cells.maxOfOrNull { it.first } ?: 0) + 1
    val cols: Int get() = (cells.maxOfOrNull { it.second } ?: 0) + 1
}

private data class TangramLevel(
    val gridSize: Int,
    val silhouette: Set<Pair<Int, Int>>,
    val pieces: List<TangramPiece>
)

private val TANGRAM_COLORS = listOf(
    Color(0xFF06B6D4),
    Color(0xFFF59E0B),
    Color(0xFF10B981),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
    Color(0xFF3B82F6)
)

private fun normalizeShape(cells: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
    val minR = cells.minOf { it.first }
    val minC = cells.minOf { it.second }
    return cells.map { (r, c) -> (r - minR) to (c - minC) }.sortedWith(compareBy({ it.first }, { it.second }))
}

private fun rotateShapeCW(cells: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
    val maxR = cells.maxOf { it.first }
    return normalizeShape(cells.map { (r, c) -> c to (maxR - r) })
}

private fun generateTangramLevel(level: Int): TangramLevel {
    val gridSize = when (level) {
        in 1..14 -> 4
        in 15..34 -> 5
        else -> 6
    }
    val targetSilhouetteCells = when (level) {
        in 1..14 -> (8 + level / 3).coerceAtMost(13)
        in 15..34 -> (13 + (level - 14) / 3).coerceAtMost(20)
        else -> (18 + (level - 34) / 3).coerceAtMost(25)
    }
    val pieceSizesCount = when (level) {
        in 1..12 -> 3
        in 13..28 -> 4
        else -> 5
    }

    val rng = Random(level * 4999 + gridSize * 29)
    // Grow a contiguous silhouette on gridSize x gridSize
    val silhouette = linkedSetOf<Pair<Int, Int>>()
    silhouette.add((gridSize / 2) to (gridSize / 2))
    while (silhouette.size < targetSilhouetteCells) {
        val frontier = silhouette.flatMap { (r, c) ->
            listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
        }.filter { (r, c) -> r in 0 until gridSize && c in 0 until gridSize && (r to c) !in silhouette }
        if (frontier.isEmpty()) break
        silhouette.add(frontier[rng.nextInt(frontier.size)])
    }

    // Partition silhouette into contiguous polyomino pieces
    val unassigned = silhouette.toMutableSet()
    val rawPieces = mutableListOf<List<Pair<Int, Int>>>()
    val desiredSizePerPiece = (silhouette.size / pieceSizesCount).coerceAtLeast(2)

    while (unassigned.isNotEmpty()) {
        val seed = unassigned.minWith(compareBy({ it.first }, { it.second }))
        unassigned.remove(seed)
        val piece = mutableListOf(seed)
        val targetSize = (desiredSizePerPiece + rng.nextInt(2)).coerceIn(2, 5)

        while (piece.size < targetSize) {
            val adj = piece.flatMap { (r, c) ->
                listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
            }.filter { it in unassigned }
            if (adj.isEmpty()) break
            val next = adj[rng.nextInt(adj.size)]
            unassigned.remove(next)
            piece.add(next)
        }
        // Merge lonely 1-cell remnants into an adjacent existing piece
        if (piece.size == 1 && rawPieces.isNotEmpty()) {
            val lone = piece.first()
            val neighborIdx = rawPieces.indexOfFirst { existing ->
                existing.any { kotlin.math.abs(it.first - lone.first) + kotlin.math.abs(it.second - lone.second) == 1 }
            }
            if (neighborIdx >= 0) {
                rawPieces[neighborIdx] = rawPieces[neighborIdx] + lone
                continue
            }
        }
        rawPieces.add(piece)
    }

    val pieces = rawPieces.mapIndexed { idx, cells ->
        var shape = normalizeShape(cells)
        repeat(rng.nextInt(4)) { shape = rotateShapeCW(shape) }
        TangramPiece(id = idx, cells = shape, color = TANGRAM_COLORS[idx % TANGRAM_COLORS.size])
    }
    return TangramLevel(gridSize, silhouette, pieces)
}

@Composable
fun TangramGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.TANGRAM
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generateTangramLevel(level) }
    var trayPieces by remember(puzzle) { mutableStateOf(puzzle.pieces) }
    var selectedPieceId by remember(puzzle) { mutableStateOf<Int?>(puzzle.pieces.firstOrNull()?.id) }
    // Map cell -> pieceId placed there
    var placedCells by remember(puzzle) { mutableStateOf<Map<Pair<Int, Int>, Pair<Int, Color>>>(emptyMap()) }
    var moves by remember(puzzle) { mutableIntStateOf(0) }
    var score by remember(puzzle) { mutableIntStateOf(0) }
    var elapsedMs by remember(puzzle) { mutableLongStateOf(0L) }
    var finished by remember(puzzle) { mutableStateOf(false) }
    var resultRecorded by remember(puzzle) { mutableStateOf(false) }
    var statusTip by remember(puzzle) { mutableStateOf("Выберите фигуру и коснитесь клетки силуэта") }

    LaunchedEffect(puzzle, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val placedPieceIds = remember(placedCells) { placedCells.values.map { it.first }.toSet() }
    val unplacedPieces = remember(trayPieces, placedPieceIds) { trayPieces.filter { it.id !in placedPieceIds } }
    val activePiece = unplacedPieces.firstOrNull { it.id == selectedPieceId } ?: unplacedPieces.firstOrNull()

    val won = finished && placedCells.size == puzzle.silhouette.size
    val stars = when {
        !won -> 0
        moves <= puzzle.pieces.size + 3 -> 3
        moves <= puzzle.pieces.size * 2 + 4 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Детали: ${placedPieceIds.size}/${puzzle.pieces.size}",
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
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Extension, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = statusTip,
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
                    val boardDim = minOf(maxWidth, maxHeight, 350.dp)
                    val n = puzzle.gridSize
                    Column(
                        modifier = Modifier.size(boardDim),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (r in 0 until n) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (c in 0 until n) {
                                    val pos = r to c
                                    val inSilhouette = pos in puzzle.silhouette
                                    val placed = placedCells[pos]

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                when {
                                                    placed != null -> placed.second
                                                    inSilhouette -> MaterialTheme.colorScheme.surfaceVariant
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .border(
                                                width = if (inSilhouette) 1.5.dp else 0.dp,
                                                color = when {
                                                    placed != null -> Color.White.copy(alpha = 0.4f)
                                                    inSilhouette -> accent.copy(alpha = 0.55f)
                                                    else -> Color.Transparent
                                                },
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable(enabled = inSilhouette && !finished) {
                                                if (placed != null) {
                                                    // Remove clicked piece back to tray
                                                    val removeId = placed.first
                                                    placedCells = placedCells.filterValues { it.first != removeId }
                                                    selectedPieceId = removeId
                                                    statusTip = "Деталь возвращена в лоток"
                                                } else if (activePiece != null) {
                                                    val targetCells = activePiece.cells.map { (dr, dc) -> (r + dr) to (c + dc) }
                                                    val fits = targetCells.all { it in puzzle.silhouette && it !in placedCells }
                                                    if (fits) {
                                                        val nextPlaced = placedCells.toMutableMap()
                                                        targetCells.forEach { cell ->
                                                            nextPlaced[cell] = activePiece.id to activePiece.color
                                                        }
                                                        placedCells = nextPlaced
                                                        moves++
                                                        score += activePiece.cells.size * 35
                                                        val nextUnplaced = trayPieces.firstOrNull { it.id !in nextPlaced.values.map { v -> v.first }.toSet() }
                                                        selectedPieceId = nextUnplaced?.id
                                                        statusTip = "Отлично! Деталь установлена"

                                                        if (nextPlaced.size == puzzle.silhouette.size) {
                                                            finished = true
                                                            if (!resultRecorded) {
                                                                resultRecorded = true
                                                                val finalScore = (940 + level * 22 - moves * 15).coerceAtLeast(250)
                                                                score = finalScore
                                                                val s = when {
                                                                    moves <= puzzle.pieces.size + 3 -> 3
                                                                    moves <= puzzle.pieces.size * 2 + 4 -> 2
                                                                    else -> 1
                                                                }
                                                                onResult(s, finalScore, elapsedMs)
                                                            }
                                                        }
                                                    } else {
                                                        statusTip = "Фигура выходит за силуэт — попробуйте повернуть"
                                                    }
                                                }
                                            }
                                            .testTag("tangram_cell_${r}_$c")
                                    )
                                }
                            }
                        }
                    }
                }

                // Tray of remaining pieces
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (unplacedPieces.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.Center) {
                            AutoResizeText("Все детали на поле!", style = MaterialTheme.typography.labelLarge, color = accent)
                        }
                    } else {
                        unplacedPieces.forEach { piece ->
                            val isSelected = piece.id == activePiece?.id
                            Surface(
                                onClick = { selectedPieceId = piece.id },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(72.dp)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .testTag("tangram_piece_${piece.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    val cellDp = 11.dp
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        for (pr in 0 until piece.rows) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                for (pc in 0 until piece.cols) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(cellDp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(if ((pr to pc) in piece.cells) piece.color else Color.Transparent)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Rotate / Clear buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val p = activePiece ?: return@Button
                            trayPieces = trayPieces.map {
                                if (it.id == p.id) it.copy(cells = rotateShapeCW(it.cells)) else it
                            }
                        },
                        enabled = activePiece != null && !finished,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tangram_rotate"),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText("Повернуть 90°")
                    }
                    OutlinedButton(
                        onClick = {
                            placedCells = emptyMap()
                            selectedPieceId = trayPieces.firstOrNull()?.id
                            statusTip = "Поле очищено"
                        },
                        enabled = placedCells.isNotEmpty() && !finished,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tangram_clear"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText("Сбросить")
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
                    message = "Силуэт собран из всех деталей!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
