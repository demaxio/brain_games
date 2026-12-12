package com.example.ui.games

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Science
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

private data class MoleculeNode(
    val id: Int,
    val r: Int,
    val c: Int,
    val targetBonds: Int
)

private data class MoleculesPuzzle(
    val gridSize: Int,
    val nodes: List<MoleculeNode>
)

private fun bondKey(a: Int, b: Int): Pair<Int, Int> = if (a < b) a to b else b to a

private fun canConnectMolecules(
    a: MoleculeNode,
    b: MoleculeNode,
    allNodes: List<MoleculeNode>,
    existingBonds: Map<Pair<Int, Int>, Int>
): Boolean {
    if (a.id == b.id) return false
    if (a.r != b.r && a.c != b.c) return false

    // No intermediate molecule along the line segment
    val hasIntermediate = allNodes.any { other ->
        other.id != a.id && other.id != b.id && if (a.r == b.r) {
            other.r == a.r && other.c in (min(a.c, b.c) + 1) until max(a.c, b.c)
        } else {
            other.c == a.c && other.r in (min(a.r, b.r) + 1) until max(a.r, b.r)
        }
    }
    if (hasIntermediate) return false

    // Must not cross any perpendicular active bridge
    val key = bondKey(a.id, b.id)
    val nodeById = allNodes.associateBy { it.id }
    val crossesExisting = existingBonds.any { (otherKey, count) ->
        if (count <= 0 || otherKey == key) return@any false
        val u = nodeById[otherKey.first] ?: return@any false
        val v = nodeById[otherKey.second] ?: return@any false
        if (a.r == b.r && u.c == v.c) {
            u.c in (min(a.c, b.c) + 1) until max(a.c, b.c) &&
                a.r in (min(u.r, v.r) + 1) until max(u.r, v.r)
        } else if (a.c == b.c && u.r == v.r) {
            a.c in (min(u.c, v.c) + 1) until max(u.c, v.c) &&
                u.r in (min(a.r, b.r) + 1) until max(a.r, b.r)
        } else {
            false
        }
    }
    return !crossesExisting
}

private fun generateMoleculesPuzzle(level: Int): MoleculesPuzzle {
    val gridSize = when (level) {
        in 1..24 -> 5
        in 25..54 -> 6
        else -> 7
    }
    val desiredAtoms = when (level) {
        in 1..20 -> 5 + level / 5
        in 21..50 -> 8 + (level - 20) / 6
        else -> 11 + (level - 50) / 10
    }.coerceAtMost(14)

    val rng = Random(level * 6733 + gridSize * 19)
    // Start with one atom, grow valid orthogonal visible atoms with gap >= 1 cell so bridges are crisp & planar!
    val coords = mutableListOf((rng.nextInt(gridSize)) to (rng.nextInt(gridSize)))
    val bonds = mutableMapOf<Pair<Int, Int>, Int>()

    var attempts = 0
    while (coords.size < desiredAtoms && attempts < 140) {
        attempts++
        val baseIdx = rng.nextInt(coords.size)
        val (br, bc) = coords[baseIdx]
        val dirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1).shuffled(rng)
        var added = false
        for ((dr, dc) in dirs) {
            val step = rng.nextInt(1, gridSize - 1)
            val nr = br + dr * step
            val nc = bc + dc * step
            if (nr !in 0 until gridSize || nc !in 0 until gridSize) continue
            // Keep at least 1 empty gap on major bridges or avoid crowding
            if (coords.any { it.first == nr && it.second == nc }) continue
            if (coords.any { kotlin.math.abs(it.first - nr) + kotlin.math.abs(it.second - nc) == 1 }) continue

            val candidateId = coords.size
            val tempNodes = (coords + (nr to nc)).mapIndexed { idx, p -> MoleculeNode(idx, p.first, p.second, 0) }
            if (canConnectMolecules(tempNodes[baseIdx], tempNodes[candidateId], tempNodes, bonds)) {
                coords.add(nr to nc)
                bonds[bondKey(baseIdx, candidateId)] = if (rng.nextBoolean()) 2 else 1
                added = true
                break
            }
        }
        if (!added) continue
    }

    val tempNodes = coords.mapIndexed { idx, p -> MoleculeNode(idx, p.first, p.second, 0) }
    // Optionally add 1..3 non-crossing cycle bonds
    val extraCandidates = mutableListOf<Pair<Int, Int>>()
    for (i in tempNodes.indices) {
        for (j in i + 1 until tempNodes.size) {
            val k = bondKey(i, j)
            if (k !in bonds) extraCandidates.add(k)
        }
    }
    extraCandidates.shuffle(rng)
    var extrasAdded = 0
    for (k in extraCandidates) {
        if (extrasAdded >= 2) break
        if (canConnectMolecules(tempNodes[k.first], tempNodes[k.second], tempNodes, bonds)) {
            bonds[k] = if (rng.nextInt(3) == 0) 2 else 1
            extrasAdded++
        }
    }

    val nodes = coords.mapIndexed { idx, (r, c) ->
        val valence = bonds.entries.sumOf { (pair, cnt) ->
            if (pair.first == idx || pair.second == idx) cnt else 0
        }
        MoleculeNode(id = idx, r = r, c = c, targetBonds = valence.coerceAtLeast(1))
    }

    return MoleculesPuzzle(gridSize, nodes)
}

private fun allMoleculesConnected(nodes: List<MoleculeNode>, bonds: Map<Pair<Int, Int>, Int>): Boolean {
    if (nodes.isEmpty()) return true
    val visited = mutableSetOf<Int>()
    val queue = ArrayDeque<Int>()
    visited.add(nodes.first().id)
    queue.addLast(nodes.first().id)
    while (queue.isNotEmpty()) {
        val cur = queue.removeFirst()
        bonds.forEach { (pair, cnt) ->
            if (cnt > 0) {
                val other = when (cur) {
                    pair.first -> pair.second
                    pair.second -> pair.first
                    else -> -1
                }
                if (other >= 0 && visited.add(other)) {
                    queue.addLast(other)
                }
            }
        }
    }
    return visited.size == nodes.size
}

@Composable
fun MoleculesGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.MOLECULES
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val puzzle = remember(level, runKey) { generateMoleculesPuzzle(level) }
    var bonds by remember(level, runKey) { mutableStateOf<Map<Pair<Int, Int>, Int>>(emptyMap()) }
    var selectedNodeId by remember(level, runKey) { mutableStateOf<Int?>(null) }
    var moves by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }
    var tipText by remember(level, runKey) { mutableStateOf("Нажмите на две соседние молекулы по прямой, чтобы связать их") }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val bondCounts = remember(bonds, puzzle) {
        puzzle.nodes.associate { n ->
            n.id to bonds.entries.sumOf { (pair, cnt) ->
                if (pair.first == n.id || pair.second == n.id) cnt else 0
            }
        }
    }

    val satisfiedCount = puzzle.nodes.count { bondCounts[it.id] == it.targetBonds }
    val won = finished && satisfiedCount == puzzle.nodes.size && allMoleculesConnected(puzzle.nodes, bonds)
    val stars = when {
        !won -> 0
        moves <= puzzle.nodes.size * 2 -> 3
        moves <= puzzle.nodes.size * 3 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Молекулы: $satisfiedCount/${puzzle.nodes.size}",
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
                        Icon(Icons.Filled.Science, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(
                            text = tipText,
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
                    val boardDim = minOf(maxWidth, maxHeight, 380.dp)
                    val innerPad = 10.dp
                    val cellDim = (boardDim - innerPad * 2) / puzzle.gridSize
                    val nodeById = remember(puzzle) { puzzle.nodes.associateBy { it.id } }

                    Box(
                        modifier = Modifier
                            .size(boardDim)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .padding(innerPad)
                    ) {
                        // Draw grid dots + covalent bonds
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cw = size.width / puzzle.gridSize
                            val ch = size.height / puzzle.gridSize

                            for (r in 0 until puzzle.gridSize) {
                                for (c in 0 until puzzle.gridSize) {
                                    drawCircle(
                                        color = Color(0xFF64748B).copy(alpha = 0.16f),
                                        radius = 3f,
                                        center = Offset((c + 0.5f) * cw, (r + 0.5f) * ch)
                                    )
                                }
                            }

                            bonds.forEach { (pair, count) ->
                                if (count <= 0) return@forEach
                                val a = nodeById[pair.first] ?: return@forEach
                                val b = nodeById[pair.second] ?: return@forEach
                                val p1 = Offset((a.c + 0.5f) * cw, (a.r + 0.5f) * ch)
                                val p2 = Offset((b.c + 0.5f) * cw, (b.r + 0.5f) * ch)
                                val bondColor = if (
                                    bondCounts[a.id] == a.targetBonds && bondCounts[b.id] == b.targetBonds
                                ) Color(0xFF10B981) else accent

                                if (count == 1) {
                                    drawLine(bondColor, p1, p2, strokeWidth = 7f, cap = StrokeCap.Round)
                                } else {
                                    val shiftX = if (a.c == b.c) 6.5f else 0f
                                    val shiftY = if (a.r == b.r) 6.5f else 0f
                                    drawLine(
                                        bondColor,
                                        Offset(p1.x - shiftX, p1.y - shiftY),
                                        Offset(p2.x - shiftX, p2.y - shiftY),
                                        strokeWidth = 5.5f,
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        bondColor,
                                        Offset(p1.x + shiftX, p1.y + shiftY),
                                        Offset(p2.x + shiftX, p2.y + shiftY),
                                        strokeWidth = 5.5f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }

                        // Molecule circles
                        puzzle.nodes.forEach { node ->
                            val curBonds = bondCounts[node.id] ?: 0
                            val isSelected = selectedNodeId == node.id
                            val bgColor = when {
                                isSelected -> Color(0xFFFBBF24)
                                curBonds == node.targetBonds -> Color(0xFF10B981)
                                curBonds > node.targetBonds -> MaterialTheme.colorScheme.error
                                else -> accent
                            }

                            Box(
                                modifier = Modifier
                                    .offset(x = cellDim * node.c, y = cellDim * node.r)
                                    .size(cellDim)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(bgColor)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.5.dp,
                                        color = Color.White.copy(alpha = if (isSelected) 0.95f else 0.45f),
                                        shape = CircleShape
                                    )
                                    .clickable(enabled = !finished) {
                                        val prevId = selectedNodeId
                                        if (prevId == null) {
                                            selectedNodeId = node.id
                                            tipText = "Выберите вторую молекулу по вертикали или горизонтали"
                                        } else if (prevId == node.id) {
                                            selectedNodeId = null
                                        } else {
                                            val prevNode = nodeById[prevId]
                                            if (prevNode != null && canConnectMolecules(prevNode, node, puzzle.nodes, bonds)) {
                                                val key = bondKey(prevNode.id, node.id)
                                                val cur = bonds[key] ?: 0
                                                val nextVal = (cur + 1) % 3
                                                val nextBonds = bonds.toMutableMap()
                                                if (nextVal == 0) nextBonds.remove(key) else nextBonds[key] = nextVal
                                                bonds = nextBonds
                                                selectedNodeId = null
                                                moves++
                                                tipText = when (nextVal) {
                                                    1 -> "Одинарная связь добавлена"
                                                    2 -> "Двойная связь добавлена"
                                                    else -> "Связь удалена"
                                                }

                                                val nextSatisfied = puzzle.nodes.all { n ->
                                                    val sum = nextBonds.entries.sumOf { (p, c) ->
                                                        if (p.first == n.id || p.second == n.id) c else 0
                                                    }
                                                    sum == n.targetBonds
                                                }
                                                if (nextSatisfied && allMoleculesConnected(puzzle.nodes, nextBonds)) {
                                                    finished = true
                                                    if (!resultRecorded) {
                                                        resultRecorded = true
                                                        val finalScore = (960 + level * 24 - moves * 10).coerceAtLeast(250)
                                                        score = finalScore
                                                        val s = when {
                                                            moves <= puzzle.nodes.size * 2 -> 3
                                                            moves <= puzzle.nodes.size * 3 -> 2
                                                            else -> 1
                                                        }
                                                        onResult(s, finalScore, elapsedMs)
                                                    }
                                                }
                                            } else {
                                                selectedNodeId = node.id
                                                tipText = "Нельзя провести связь — путь перекрыт или не по прямой"
                                            }
                                        }
                                    }
                                    .testTag("molecule_node_${node.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${node.targetBonds}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        bonds = emptyMap()
                        selectedNodeId = null
                        tipText = "Все связи сброшены"
                    },
                    enabled = bonds.isNotEmpty() && !finished,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("molecules_clear"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = CompactButtonPadding
                ) {
                    Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    AutoResizeText("Сбросить связи")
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
                    message = "Все молекулы соединены в единую сеть!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
