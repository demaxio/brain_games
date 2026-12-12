package com.example.ui.games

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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.NeuroRose
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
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
    val gridSize = when {
        level <= 26 -> 4
        level <= 54 -> 5
        else -> 6
    }
    val targetSilhouetteCells = when {
        level <= 26 -> (7 + (level - 1) / 4).coerceIn(7, 13)
        level <= 54 -> (13 + (level - 27) / 4).coerceIn(13, 20)
        else -> (19 + (level - 55) / 3).coerceIn(19, 27)
    }
    val pieceSizesCount = when {
        level <= 13 -> 3
        level <= 40 -> 4
        level <= 67 -> 5
        else -> 6
    }

    val rng = Random(level * 4999 + gridSize * 29)
    val silhouette = linkedSetOf<Pair<Int, Int>>()
    silhouette.add((gridSize / 2) to (gridSize / 2))
    while (silhouette.size < targetSilhouetteCells) {
        val frontier = silhouette.flatMap { (r, c) ->
            listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
        }.filter { (r, c) -> r in 0 until gridSize && c in 0 until gridSize && (r to c) !in silhouette }
        if (frontier.isEmpty()) break
        silhouette.add(frontier[rng.nextInt(frontier.size)])
    }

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
    val density = LocalDensity.current
    val dragLiftPx = remember(density) { with(density) { 58.dp.toPx() } }

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generateTangramLevel(level) }
    var trayPieces by remember(level, runKey) { mutableStateOf(puzzle.pieces) }
    var selectedPieceId by remember(level, runKey) { mutableStateOf<Int?>(puzzle.pieces.firstOrNull()?.id) }
    var placedCells by remember(level, runKey) { mutableStateOf<Map<Pair<Int, Int>, Pair<Int, Color>>>(emptyMap()) }
    var moves by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }
    var statusTip by remember(level, runKey) { mutableStateOf("Перетащите фигуру в силуэт • Нажатие на деталь возвращает её") }

    val rootOriginState = remember { mutableStateOf(Offset.Zero) }
    val gridBoundsState = remember { mutableStateOf<Rect?>(null) }
    val trayBoundsMap = remember(level, runKey) { mutableStateMapOf<Int, Rect>() }
    var draggingPieceId by remember(level, runKey) { mutableStateOf<Int?>(null) }
    var dragPointerRoot by remember(level, runKey) { mutableStateOf(Offset.Zero) }
    var boardCellSizePx by remember(level, runKey) { mutableFloatStateOf(40f) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val placedPieceIds = remember(placedCells) { placedCells.values.map { it.first }.toSet() }
    val unplacedPieces = remember(trayPieces, placedPieceIds) { trayPieces.filter { it.id !in placedPieceIds } }
    val activePiece = unplacedPieces.firstOrNull { it.id == selectedPieceId } ?: unplacedPieces.firstOrNull()

    fun canPlaceTangramPiece(
        piece: TangramPiece,
        anchorR: Int,
        anchorC: Int,
        currentPlaced: Map<Pair<Int, Int>, Pair<Int, Color>>
    ): Boolean {
        return piece.cells.all { (dr, dc) ->
            val target = (anchorR + dr) to (anchorC + dc)
            target in puzzle.silhouette && target !in currentPlaced
        }
    }

    fun placePieceAt(piece: TangramPiece, anchorR: Int, anchorC: Int) {
        if (finished) return
        val targetCells = piece.cells.map { (dr, dc) -> (anchorR + dr) to (anchorC + dc) }
        val fits = targetCells.all { it in puzzle.silhouette && it !in placedCells }
        if (fits) {
            val nextPlaced = placedCells.toMutableMap()
            targetCells.forEach { cell ->
                nextPlaced[cell] = piece.id to piece.color
            }
            placedCells = nextPlaced
            moves++
            score += piece.cells.size * 35
            val placedIdsNow = nextPlaced.values.map { v -> v.first }.toSet()
            val nextUnplaced = trayPieces.firstOrNull { it.id !in placedIdsNow }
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
            statusTip = "Фигура не помещается — поверните на 90° или выберите другое место"
        }
    }

    fun computeDropAnchor(piece: TangramPiece, pointerRoot: Offset): Pair<Int, Int>? {
        val gb = gridBoundsState.value ?: return null
        val cellPx = gb.width / puzzle.gridSize
        if (cellPx <= 1f) return null
        val centerY = pointerRoot.y - dragLiftPx
        val centerX = pointerRoot.x
        val pieceW = piece.cols * cellPx
        val pieceH = piece.rows * cellPx
        val topLeftX = centerX - pieceW / 2f
        val topLeftY = centerY - pieceH / 2f
        val anchorC = ((topLeftX - gb.left) / cellPx).roundToInt()
        val anchorR = ((topLeftY - gb.top) / cellPx).roundToInt()
        if (anchorR !in -1..puzzle.gridSize || anchorC !in -1..puzzle.gridSize) return null
        val overlapsBoard = piece.cells.any { (dr, dc) ->
            (anchorR + dr) in 0 until puzzle.gridSize && (anchorC + dc) in 0 until puzzle.gridSize
        }
        return if (overlapsBoard) anchorR to anchorC else null
    }

    val draggedPiece = draggingPieceId?.let { id -> unplacedPieces.firstOrNull { it.id == id } }
    val hoverAnchor = draggedPiece?.let { computeDropAnchor(it, dragPointerRoot) }
    val hoverValid = if (draggedPiece != null && hoverAnchor != null) {
        canPlaceTangramPiece(draggedPiece, hoverAnchor.first, hoverAnchor.second, placedCells)
    } else {
        false
    }
    val hoverCellsSet = if (draggedPiece != null && hoverAnchor != null) {
        draggedPiece.cells.map { (dr, dc) -> (hoverAnchor.first + dr) to (hoverAnchor.second + dc) }.toSet()
    } else {
        emptySet()
    }

    val latestFinished by rememberUpdatedState(finished)
    val latestOnDropPiece by rememberUpdatedState { p: TangramPiece, r: Int, c: Int ->
        placePieceAt(p, r, c)
    }
    val latestCanPlace by rememberUpdatedState { p: TangramPiece, r: Int, c: Int ->
        canPlaceTangramPiece(p, r, c, placedCells)
    }
    val latestComputeDropAnchor by rememberUpdatedState { p: TangramPiece, ptr: Offset ->
        computeDropAnchor(p, ptr)
    }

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
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { rootOriginState.value = it.positionInRoot() }
        ) {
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
                    val cellGapDp = 4.dp
                    boardCellSizePx = with(density) {
                        ((boardDim - cellGapDp * (n - 1)) / n).toPx()
                    }
                    Column(
                        modifier = Modifier
                            .size(boardDim)
                            .onGloballyPositioned { gridBoundsState.value = it.boundsInRoot() },
                        verticalArrangement = Arrangement.spacedBy(cellGapDp)
                    ) {
                        for (r in 0 until n) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(cellGapDp)
                            ) {
                                for (c in 0 until n) {
                                    val pos = r to c
                                    val inSilhouette = pos in puzzle.silhouette
                                    val placed = placedCells[pos]
                                    val isGhost = pos in hoverCellsSet

                                    val cellBg = when {
                                        isGhost && hoverValid -> (draggedPiece?.color ?: accent).copy(alpha = 0.72f)
                                        isGhost && !hoverValid -> NeuroRose.copy(alpha = 0.45f)
                                        placed != null -> placed.second
                                        inSilhouette -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> Color.Transparent
                                    }
                                    val borderColor = when {
                                        isGhost && hoverValid -> Color.White
                                        isGhost && !hoverValid -> NeuroRose
                                        placed != null -> Color.White.copy(alpha = 0.4f)
                                        inSilhouette -> accent.copy(alpha = 0.55f)
                                        else -> Color.Transparent
                                    }
                                    val borderWidth = if (isGhost || inSilhouette) 1.5.dp else 0.dp

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(cellBg)
                                            .border(
                                                width = borderWidth,
                                                color = borderColor,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable(enabled = placed != null && !finished && draggingPieceId == null) {
                                                val removeId = placed?.first ?: return@clickable
                                                placedCells = placedCells.filterValues { it.first != removeId }
                                                selectedPieceId = removeId
                                                statusTip = "Деталь возвращена в лоток"
                                            }
                                            .testTag("tangram_cell_${r}_$c")
                                    )
                                }
                            }
                        }
                    }
                }

                // Tray of draggable pieces (tap to select for rotation, drag directly onto silhouette)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (unplacedPieces.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                            AutoResizeText("Все детали на поле!", style = MaterialTheme.typography.labelLarge, color = accent)
                        }
                    } else {
                        unplacedPieces.forEach { piece ->
                            val isSelected = piece.id == activePiece?.id
                            val isBeingDragged = draggingPieceId == piece.id
                            val latestPiece by rememberUpdatedState(piece)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(80.dp)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .onGloballyPositioned { trayBoundsMap[piece.id] = it.boundsInRoot() }
                                    .pointerInput(piece.id, finished) {
                                        if (finished) return@pointerInput
                                        detectTapGestures {
                                            selectedPieceId = piece.id
                                            statusTip = "Перетащите деталь на силуэт или поверните на 90°"
                                        }
                                    }
                                    .pointerInput(piece.id, level, runKey, finished) {
                                        if (finished) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                if (latestFinished) return@detectDragGestures
                                                val origin = trayBoundsMap[piece.id]?.topLeft ?: Offset.Zero
                                                draggingPieceId = piece.id
                                                selectedPieceId = piece.id
                                                dragPointerRoot = origin + start
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val origin = trayBoundsMap[piece.id]?.topLeft ?: Offset.Zero
                                                dragPointerRoot = origin + change.position
                                            },
                                            onDragEnd = {
                                                val currentPiece = latestPiece
                                                val anchor = latestComputeDropAnchor(currentPiece, dragPointerRoot)
                                                if (anchor != null && latestCanPlace(currentPiece, anchor.first, anchor.second)) {
                                                    latestOnDropPiece(currentPiece, anchor.first, anchor.second)
                                                } else if (anchor != null) {
                                                    statusTip = "Фигура не помещается — попробуйте повернуть на 90°"
                                                }
                                                draggingPieceId = null
                                            },
                                            onDragCancel = {
                                                draggingPieceId = null
                                            }
                                        )
                                    }
                                    .testTag("tangram_piece_${piece.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    if (!isBeingDragged) {
                                        val maxSpan = maxOf(piece.rows, piece.cols)
                                        val cellDp = when {
                                            unplacedPieces.size >= 5 && maxSpan >= 4 -> 7.5.dp
                                            unplacedPieces.size >= 5 -> 9.dp
                                            maxSpan >= 4 -> 9.dp
                                            maxSpan == 3 -> 11.dp
                                            else -> 13.dp
                                        }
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

            // Floating lifted piece while dragging
            if (draggedPiece != null) {
                val cellDp = with(density) { boardCellSizePx.toDp() }.coerceIn(22.dp, 54.dp)
                val gapDp = 4.dp
                val pieceW = cellDp * draggedPiece.cols + gapDp * (draggedPiece.cols - 1)
                val pieceH = cellDp * draggedPiece.rows + gapDp * (draggedPiece.rows - 1)
                val pieceWPx = with(density) { pieceW.toPx() }
                val pieceHPx = with(density) { pieceH.toPx() }
                val relX = dragPointerRoot.x - rootOriginState.value.x - pieceWPx / 2f
                val relY = dragPointerRoot.y - rootOriginState.value.y - dragLiftPx - pieceHPx / 2f

                Column(
                    modifier = Modifier.offset { IntOffset(relX.roundToInt(), relY.roundToInt()) },
                    verticalArrangement = Arrangement.spacedBy(gapDp)
                ) {
                    for (pr in 0 until draggedPiece.rows) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gapDp)) {
                            for (pc in 0 until draggedPiece.cols) {
                                val filled = (pr to pc) in draggedPiece.cells
                                Box(
                                    modifier = Modifier
                                        .size(cellDp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (filled) draggedPiece.color.copy(alpha = 0.88f) else Color.Transparent)
                                )
                            }
                        }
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
