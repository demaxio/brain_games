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
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.components.LocalGameRestartCount
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroRose
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private data class FitPiece(
    val cells: List<Pair<Int, Int>>,
    val color: Color
) {
    val rows: Int get() = (cells.maxOfOrNull { it.first } ?: 0) + 1
    val cols: Int get() = (cells.maxOfOrNull { it.second } ?: 0) + 1
}

private val FIT_SHAPES_TIER1: List<List<Pair<Int, Int>>> = listOf(
    listOf(0 to 0),                                         // 1x1
    listOf(0 to 0, 0 to 1),                                 // 1x2
    listOf(0 to 0, 1 to 0),                                 // 2x1
    listOf(0 to 0, 0 to 1, 0 to 2),                         // 1x3
    listOf(0 to 0, 1 to 0, 2 to 0),                         // 3x1
    listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1),                 // 2x2
    listOf(0 to 0, 1 to 0, 1 to 1),                         // small L
    listOf(0 to 0, 0 to 1, 1 to 1)                          // small L mirrored
)

private val FIT_SHAPES_TIER2: List<List<Pair<Int, Int>>> = FIT_SHAPES_TIER1 + listOf(
    listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1),                 // L
    listOf(0 to 1, 1 to 1, 2 to 0, 2 to 1),                 // J
    listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1),                 // T
    listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2),                 // Z
    listOf(0 to 1, 0 to 2, 1 to 0, 1 to 1),                 // S
    listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3),                 // 1x4
    listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0),                 // 4x1
    listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0, 1 to 1, 1 to 2)  // 2x3
)

private val FIT_SHAPES_TIER3: List<List<Pair<Int, Int>>> = listOf(
    listOf(0 to 0, 0 to 1, 0 to 2),                         // 1x3
    listOf(0 to 0, 1 to 0, 2 to 0),                         // 3x1
    listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1),                 // 2x2
    listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1),                 // L
    listOf(0 to 1, 1 to 1, 2 to 0, 2 to 1),                 // J
    listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1),                 // T
    listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2),                 // Z
    listOf(0 to 1, 0 to 2, 1 to 0, 1 to 1),                 // S
    listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3),                 // 1x4
    listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0),                 // 4x1
    listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4),         // 1x5
    listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0),         // 5x1
    listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0, 1 to 1, 1 to 2), // 2x3
    listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1, 2 to 0, 2 to 1), // 3x2
    listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1, 2 to 2),         // big L
    listOf(0 to 2, 1 to 2, 2 to 0, 2 to 1, 2 to 2),         // big L mirrored
    listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0, 2 to 0),         // big L top-left
    listOf(0 to 1, 1 to 0, 1 to 1, 1 to 2, 2 to 1),         // + cross
    listOf(
        0 to 0, 0 to 1, 0 to 2,
        1 to 0, 1 to 1, 1 to 2,
        2 to 0, 2 to 1, 2 to 2
    )                                                       // 3x3 heavy square
)

private val FIT_COLORS = listOf(
    Color(0xFF06B6D4),
    Color(0xFFF59E0B),
    Color(0xFF10B981),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
    Color(0xFF3B82F6)
)

private fun randomFitTray(rng: Random, level: Int): List<FitPiece?> {
    val pool = when {
        level <= 26 -> FIT_SHAPES_TIER1
        level <= 54 -> FIT_SHAPES_TIER2
        else -> FIT_SHAPES_TIER3
    }
    return List(3) {
        // In Tier 2 reduce frequency of 1x1 helper block; in Tier 3 no 1x1 at all
        var idx = rng.nextInt(pool.size)
        if (level in 27..54 && idx == 0 && rng.nextInt(3) != 0) {
            idx = rng.nextInt(1, pool.size)
        }
        val shape = pool[idx]
        val color = FIT_COLORS[rng.nextInt(FIT_COLORS.size)]
        FitPiece(shape, color)
    }
}

private fun canPlaceFitPiece(board: List<Color?>, size: Int, piece: FitPiece, anchorR: Int, anchorC: Int): Boolean {
    return piece.cells.all { (dr, dc) ->
        val r = anchorR + dr
        val c = anchorC + dc
        r in 0 until size && c in 0 until size && board[r * size + c] == null
    }
}

private fun anyPieceFits(board: List<Color?>, size: Int, tray: List<FitPiece?>): Boolean {
    return tray.filterNotNull().any { piece ->
        (0 until size).any { r ->
            (0 until size).any { c -> canPlaceFitPiece(board, size, piece, r, c) }
        }
    }
}

@Composable
fun BlockFitGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.BLOCK_FIT
    val accent = game.domain.accentColor
    val gridSize = when {
        level <= 26 -> 7
        level <= 54 -> 8
        else -> 9
    }
    val targetScore = when {
        level <= 26 -> 140 + level * 11
        level <= 54 -> 450 + (level - 26) * 24
        else -> 1150 + (level - 54) * 35
    }
    val star3Lines = when {
        level <= 26 -> 2
        level <= 54 -> 4
        else -> 6
    }
    val star3TimeMs = when {
        level <= 26 -> 90_000L
        level <= 54 -> 110_000L
        else -> 130_000L
    }
    val density = LocalDensity.current
    val dragLiftPx = remember(density) { with(density) { 58.dp.toPx() } }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    val rng = remember(level, runKey) { Random(level * 3571 + runKey * 97) }
    var tray by remember(level, runKey) { mutableStateOf(randomFitTray(rng, level)) }
    var board by remember(level, runKey) {
        val prefill = when {
            level <= 6 -> 0
            level <= 26 -> 2 + (level - 7) / 5
            level <= 54 -> 6 + (level - 27) / 4
            else -> (13 + (level - 55) / 3).coerceAtMost(22)
        }
        val init = MutableList<Color?>(gridSize * gridSize) { null }
        val candidates = (0 until init.size).shuffled(rng)
        var placed = 0
        for (idx in candidates) {
            if (placed >= prefill) break
            val r = idx / gridSize
            val c = idx % gridSize
            val rowFilled = (0 until gridSize).count { cc -> init[r * gridSize + cc] != null }
            val colFilled = (0 until gridSize).count { rr -> init[rr * gridSize + c] != null }
            if (rowFilled < gridSize - 2 && colFilled < gridSize - 2) {
                init[idx] = Color(0xFF475569)
                placed++
            }
        }
        mutableStateOf(init.toList())
    }
    var selectedTrayIdx by remember(level, runKey) { mutableIntStateOf(0) }
    var linesCleared by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }
    var statusTip by remember(level, runKey) { mutableStateOf<String?>("Перетащите фигуру на поле или коснитесь клетки") }

    val rootOriginState = remember { mutableStateOf(Offset.Zero) }
    val gridBoundsState = remember { mutableStateOf<Rect?>(null) }
    val trayBoundsMap = remember { mutableStateMapOf<Int, Rect>() }
    var draggingTrayIdx by remember(level, runKey) { mutableStateOf<Int?>(null) }
    var dragPointerRoot by remember(level, runKey) { mutableStateOf(Offset.Zero) }
    var boardCellSizePx by remember(level, runKey) { mutableFloatStateOf(36f) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    fun placePieceAt(piece: FitPiece, idxInTray: Int, r: Int, c: Int) {
        if (finished) return
        if (canPlaceFitPiece(board, gridSize, piece, r, c)) {
            val nextBoard = board.toMutableList()
            piece.cells.forEach { (dr, dc) ->
                nextBoard[(r + dr) * gridSize + (c + dc)] = piece.color
            }

            val fullRows = (0 until gridSize).filter { row ->
                (0 until gridSize).all { col -> nextBoard[row * gridSize + col] != null }
            }
            val fullCols = (0 until gridSize).filter { col ->
                (0 until gridSize).all { row -> nextBoard[row * gridSize + col] != null }
            }
            fullRows.forEach { row ->
                for (col in 0 until gridSize) nextBoard[row * gridSize + col] = null
            }
            fullCols.forEach { col ->
                for (row in 0 until gridSize) nextBoard[row * gridSize + col] = null
            }

            val clearedNow = fullRows.size + fullCols.size
            linesCleared += clearedNow
            val gained = piece.cells.size * 12 + clearedNow * clearedNow * 55
            val newScore = score + gained
            score = newScore
            board = nextBoard.toList()
            statusTip = if (clearedNow > 0) "Линий очищено: +$clearedNow! (+$gained)" else "Фигура размещена (+$gained)"

            val nextTray = tray.toMutableList()
            if (idxInTray >= 0) nextTray[idxInTray] = null
            val refreshedTray = if (nextTray.all { it == null }) randomFitTray(rng, level) else nextTray.toList()
            tray = refreshedTray
            val firstAvail = refreshedTray.indexOfFirst { it != null }
            if (firstAvail >= 0) selectedTrayIdx = firstAvail

            if (newScore >= targetScore) {
                finished = true
                won = true
                if (!resultRecorded) {
                    resultRecorded = true
                    val s = when {
                        linesCleared >= star3Lines && elapsedMs < star3TimeMs -> 3
                        linesCleared >= (star3Lines / 2).coerceAtLeast(1) -> 2
                        else -> 1
                    }
                    onResult(s, newScore, elapsedMs)
                }
            } else if (!anyPieceFits(nextBoard, gridSize, refreshedTray)) {
                finished = true
                won = false
                if (!resultRecorded) {
                    resultRecorded = true
                    onResult(0, newScore, elapsedMs)
                }
            }
        } else {
            statusTip = "Сюда фигура не помещается!"
        }
    }

    fun computeDropAnchor(piece: FitPiece, pointerRoot: Offset): Pair<Int, Int>? {
        val gb = gridBoundsState.value ?: return null
        val cellPx = gb.width / gridSize
        if (cellPx <= 1f) return null
        val centerY = pointerRoot.y - dragLiftPx
        val centerX = pointerRoot.x
        val pieceW = piece.cols * cellPx
        val pieceH = piece.rows * cellPx
        val topLeftX = centerX - pieceW / 2f
        val topLeftY = centerY - pieceH / 2f
        val anchorC = ((topLeftX - gb.left) / cellPx).roundToInt()
        val anchorR = ((topLeftY - gb.top) / cellPx).roundToInt()
        if (anchorR !in -1..gridSize || anchorC !in -1..gridSize) return null
        // Check that at least one cell falls on board
        val overlapsBoard = piece.cells.any { (dr, dc) ->
            (anchorR + dr) in 0 until gridSize && (anchorC + dc) in 0 until gridSize
        }
        return if (overlapsBoard) anchorR to anchorC else null
    }

    val draggedPiece = draggingTrayIdx?.let { tray.getOrNull(it) }
    val hoverAnchor = draggedPiece?.let { computeDropAnchor(it, dragPointerRoot) }
    val hoverValid = if (draggedPiece != null && hoverAnchor != null) {
        canPlaceFitPiece(board, gridSize, draggedPiece, hoverAnchor.first, hoverAnchor.second)
    } else {
        false
    }
    val hoverCellsSet = if (draggedPiece != null && hoverAnchor != null) {
        draggedPiece.cells.map { (dr, dc) -> (hoverAnchor.first + dr) to (hoverAnchor.second + dc) }.toSet()
    } else {
        emptySet()
    }

    val activePiece = tray.getOrNull(selectedTrayIdx) ?: tray.firstOrNull { it != null }
    val stars = when {
        !won -> 0
        linesCleared >= star3Lines && elapsedMs < star3TimeMs -> 3
        linesCleared >= (star3Lines / 2).coerceAtLeast(1) -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "${gridSize}×${gridSize} • $score/$targetScore • Линии: $linesCleared",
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { (score.toFloat() / targetScore).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.2f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.GridView, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = statusTip ?: "",
                            style = MaterialTheme.typography.labelMedium,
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
                    val boardDim = minOf(maxWidth, maxHeight, 360.dp)
                    val cellGapDp = 3.dp
                    boardCellSizePx = with(density) {
                        ((boardDim - 12.dp - cellGapDp * (gridSize - 1)) / gridSize).toPx()
                    }
                    Column(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .padding(6.dp)
                            .onGloballyPositioned { gridBoundsState.value = it.boundsInRoot() },
                        verticalArrangement = Arrangement.spacedBy(cellGapDp)
                    ) {
                        for (r in 0 until gridSize) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(cellGapDp)
                            ) {
                                for (c in 0 until gridSize) {
                                    val cellColor = board[r * gridSize + c]
                                    val isGhost = (r to c) in hoverCellsSet
                                    val bg = when {
                                        isGhost && hoverValid -> (draggedPiece?.color ?: NeuroEmerald).copy(alpha = 0.65f)
                                        isGhost && !hoverValid -> NeuroRose.copy(alpha = 0.45f)
                                        else -> cellColor ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bg)
                                            .then(
                                                if (isGhost) {
                                                    Modifier.border(
                                                        1.5.dp,
                                                        if (hoverValid) Color.White else NeuroRose,
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                } else Modifier
                                            )
                                            .clickable(enabled = !finished && activePiece != null && draggingTrayIdx == null) {
                                                val piece = activePiece ?: return@clickable
                                                val idxInTray = tray.indexOf(piece)
                                                placePieceAt(piece, idxInTray, r, c)
                                            }
                                            .testTag("fit_cell_${r}_$c")
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom tray of 3 draggable/tappable pieces
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    tray.forEachIndexed { idx, piece ->
                        val isSelected = piece != null && (idx == selectedTrayIdx || tray[selectedTrayIdx] == null)
                        val isBeingDragged = draggingTrayIdx == idx
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .weight(1f)
                                .height(84.dp)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .onGloballyPositioned { trayBoundsMap[idx] = it.boundsInRoot() }
                                .pointerInput(idx, piece, finished) {
                                    if (piece == null || finished) return@pointerInput
                                    detectTapGestures {
                                        selectedTrayIdx = idx
                                    }
                                }
                                .pointerInput(idx, piece, finished) {
                                    if (piece == null || finished) return@pointerInput
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val origin = trayBoundsMap[idx]?.topLeft ?: Offset.Zero
                                            draggingTrayIdx = idx
                                            selectedTrayIdx = idx
                                            dragPointerRoot = origin + start
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val origin = trayBoundsMap[idx]?.topLeft ?: Offset.Zero
                                            dragPointerRoot = origin + change.position
                                        },
                                        onDragEnd = {
                                            val anchor = computeDropAnchor(piece, dragPointerRoot)
                                            if (anchor != null && canPlaceFitPiece(board, gridSize, piece, anchor.first, anchor.second)) {
                                                placePieceAt(piece, idx, anchor.first, anchor.second)
                                            }
                                            draggingTrayIdx = null
                                        },
                                        onDragCancel = {
                                            draggingTrayIdx = null
                                        }
                                    )
                                }
                                .testTag("fit_tray_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                if (piece != null && !isBeingDragged) {
                                    val maxSpan = maxOf(piece.rows, piece.cols)
                                    val blockSize = when {
                                        maxSpan >= 5 -> 9.dp
                                        maxSpan == 4 -> 11.dp
                                        maxSpan == 3 -> 12.dp
                                        else -> 14.dp
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        for (pr in 0 until piece.rows) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                for (pc in 0 until piece.cols) {
                                                    val filled = (pr to pc) in piece.cells
                                                    Box(
                                                        modifier = Modifier
                                                            .size(blockSize)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(if (filled) piece.color else Color.Transparent)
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

            // Floating piece under finger while dragging
            if (draggedPiece != null) {
                val cellDp = with(density) { boardCellSizePx.toDp() }.coerceIn(22.dp, 46.dp)
                val gapDp = 3.dp
                val pieceW = cellDp * draggedPiece.cols + gapDp * (draggedPiece.cols - 1)
                val pieceH = cellDp * draggedPiece.rows + gapDp * (draggedPiece.rows - 1)
                val pieceWPx = with(density) { pieceW.toPx() }
                val pieceHPx = with(density) { pieceH.toPx() }
                val relX = dragPointerRoot.x - rootOriginState.value.x - pieceWPx / 2f
                val relY = dragPointerRoot.y - rootOriginState.value.y - dragLiftPx - pieceHPx / 2f

                Column(
                    modifier = Modifier
                        .offset { IntOffset(relX.roundToInt(), relY.roundToInt()) },
                    verticalArrangement = Arrangement.spacedBy(gapDp)
                ) {
                    for (pr in 0 until draggedPiece.rows) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gapDp)) {
                            for (pc in 0 until draggedPiece.cols) {
                                val filled = (pr to pc) in draggedPiece.cells
                                Box(
                                    modifier = Modifier
                                        .size(cellDp)
                                        .clip(RoundedCornerShape(6.dp))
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
                    message = if (won) "Цель $targetScore очков достигнута!" else "Нет свободного места для оставшихся фигур",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
