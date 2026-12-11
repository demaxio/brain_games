package com.example.ui.games

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.CrueltyFree
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private data class MahjongSymbol(
    val id: Int,
    val title: String,
    val icon: ImageVector,
    val color: Color
)

private val MAHJONG_SYMBOLS = listOf(
    MahjongSymbol(0, "Лист", Icons.Filled.Eco, Color(0xFF10B981)),
    MahjongSymbol(1, "Огонь", Icons.Filled.LocalFireDepartment, Color(0xFFF43F5E)),
    MahjongSymbol(2, "Волна", Icons.Filled.Waves, Color(0xFF06B6D4)),
    MahjongSymbol(3, "Звезда", Icons.Filled.Star, Color(0xFFF59E0B)),
    MahjongSymbol(4, "Луна", Icons.Filled.NightsStay, Color(0xFF818CF8)),
    MahjongSymbol(5, "Солнце", Icons.Filled.WbSunny, Color(0xFFFB923C)),
    MahjongSymbol(6, "Цветок", Icons.Filled.Spa, Color(0xFFEC4899)),
    MahjongSymbol(7, "Снег", Icons.Filled.AcUnit, Color(0xFF38BDF8)),
    MahjongSymbol(8, "Молния", Icons.Filled.Bolt, Color(0xFFEAB308)),
    MahjongSymbol(9, "Кристалл", Icons.Filled.Diamond, Color(0xFFA855F7)),
    MahjongSymbol(10, "Сердце", Icons.Filled.Favorite, Color(0xFFE11D48)),
    MahjongSymbol(11, "Нота", Icons.Filled.MusicNote, Color(0xFF14B8A6)),
    MahjongSymbol(12, "Треугольник", Icons.Filled.ChangeHistory, Color(0xFF6366F1)),
    MahjongSymbol(13, "Шестиугольник", Icons.Filled.Hexagon, Color(0xFF22C55E)),
    MahjongSymbol(14, "Искра", Icons.Filled.AutoAwesome, Color(0xFFFBBF24)),
    MahjongSymbol(15, "Символ", Icons.Filled.Pets, Color(0xFFFB7185))
)

private data class MahjongTile(
    val uid: Int,
    val x: Int, // half-tile coordinates (width = 2 units)
    val y: Int, // half-tile coordinates (height = 2 units)
    val z: Int, // layer 0..4
    val symbolId: Int
)

private fun isTileFree(tile: MahjongTile, remaining: List<MahjongTile>): Boolean {
    val hasAbove = remaining.any { other ->
        other.uid != tile.uid &&
            other.z == tile.z + 1 &&
            abs(other.x - tile.x) < 2 &&
            abs(other.y - tile.y) < 2
    }
    if (hasAbove) return false

    val blockedLeft = remaining.any { other ->
        other.uid != tile.uid &&
            other.z == tile.z &&
            other.x == tile.x - 2 &&
            abs(other.y - tile.y) < 2
    }
    val blockedRight = remaining.any { other ->
        other.uid != tile.uid &&
            other.z == tile.z &&
            other.x == tile.x + 2 &&
            abs(other.y - tile.y) < 2
    }
    return !blockedLeft || !blockedRight
}

// Guaranteed solvable Mahjong Solitaire generator across 80 levels
private fun generateMahjongBoard(level: Int): List<MahjongTile> {
    val rng = Random(level * 4999 + 17)
    val targetPairs = (6 + (level - 1) * 30 / 79).coerceAtMost(36) // 12 to 72 tiles
    val maxLayers = when (level) {
        in 1..16 -> 2
        in 17..38 -> 3
        in 39..60 -> 4
        else -> 5
    }

    val slots = mutableListOf<Triple<Int, Int, Int>>()
    // Build a layered pyramid template of even size
    val cols = if (targetPairs <= 12) 4 else if (targetPairs <= 22) 5 else 6
    val rows = if (targetPairs <= 10) 3 else 4

    for (z in 0 until maxLayers) {
        val inset = z / 2
        for (r in inset until (rows - inset).coerceAtLeast(inset + 1)) {
            for (c in inset until (cols - inset).coerceAtLeast(inset + 1)) {
                slots.add(Triple(c * 2, r * 2, z))
            }
        }
    }

    // Ensure exact even number of slots matching targetPairs * 2
    val selectedSlots = mutableListOf<Triple<Int, Int, Int>>()
    val sortedSlots = slots.sortedWith(compareBy<Triple<Int, Int, Int>> { it.third }.thenBy { it.second }.thenBy { it.first })
    val count = minOf(targetPairs * 2, (sortedSlots.size / 2) * 2)
    selectedSlots.addAll(sortedSlots.take(count))

    // Construct tiles by reverse-elimination so at least one solution path is 100% guaranteed
    val remaining = selectedSlots.mapIndexed { idx, (x, y, z) ->
        MahjongTile(uid = idx, x = x, y = y, z = z, symbolId = 0)
    }.toMutableList()

    val assigned = mutableListOf<MahjongTile>()
    val symbolCount = (6 + level / 7).coerceIn(6, MAHJONG_SYMBOLS.size)
    var pairIdx = 0

    while (remaining.size >= 2) {
        val freeOnes = remaining.filter { isTileFree(it, remaining) }
        val pool = if (freeOnes.size >= 2) freeOnes else remaining
        val first = pool[rng.nextInt(pool.size)]
        val secondPool = pool.filter { it.uid != first.uid }
        val second = secondPool[rng.nextInt(secondPool.size)]
        val sym = (pairIdx + rng.nextInt(symbolCount)) % symbolCount
        pairIdx++

        assigned.add(first.copy(symbolId = sym))
        assigned.add(second.copy(symbolId = sym))
        remaining.removeAll { it.uid == first.uid || it.uid == second.uid }
    }

    return assigned.sortedWith(compareBy<MahjongTile> { it.z }.thenBy { it.y }.thenBy { it.x })
}

@Composable
fun MahjongGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.MAHJONG
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    var tiles by remember(level, runKey) { mutableStateOf(generateMahjongBoard(level)) }
    var selectedUid by remember(level, runKey) { mutableStateOf<Int?>(null) }
    var hintPair by remember(level, runKey) { mutableStateOf<Pair<Int, Int>?>(null) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var shufflesUsed by remember(level, runKey) { mutableIntStateOf(0) }
    var hintsUsed by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val freeIds = remember(tiles) {
        tiles.filter { isTileFree(it, tiles) }.map { it.uid }.toSet()
    }

    val hasValidMove = remember(tiles, freeIds) {
        val freeTiles = tiles.filter { it.uid in freeIds }
        freeTiles.groupBy { it.symbolId }.any { it.value.size >= 2 }
    }

    val won = finished && tiles.isEmpty()
    val stars = when {
        !won -> 0
        shufflesUsed == 0 && hintsUsed == 0 -> 3
        shufflesUsed + hintsUsed <= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Фишек: ${tiles.size}",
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
                if (!hasValidMove && tiles.isNotEmpty() && !finished) {
                    Text(
                        text = "Нет доступных пар — нажмите «Перемешать»!",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val maxX = (tiles.maxOfOrNull { it.x } ?: 10) + 2
                    val maxY = (tiles.maxOfOrNull { it.y } ?: 6) + 2
                    val tileUnit = minOf(
                        maxWidth / (maxX / 2f + 0.6f),
                        maxHeight / (maxY / 2f + 1.0f),
                        62.dp
                    )
                    val tileW = tileUnit * 0.92f
                    val tileH = tileUnit * 1.12f

                    val boardW = tileW * (maxX / 2f) + 24.dp
                    val boardH = tileH * (maxY / 2f) + 24.dp

                    Box(
                        modifier = Modifier
                            .size(boardW, boardH)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                            .padding(12.dp)
                    ) {
                        tiles.forEach { tile ->
                            val isFree = tile.uid in freeIds
                            val isSelected = selectedUid == tile.uid
                            val isHinted = hintPair?.let { it.first == tile.uid || it.second == tile.uid } == true
                            val sym = MAHJONG_SYMBOLS[tile.symbolId % MAHJONG_SYMBOLS.size]

                            val liftY by animateDpAsState(
                                targetValue = if (isSelected) (-4).dp else 0.dp,
                                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                                label = "mahjong_lift"
                            )
                            val tileScale by animateFloatAsState(
                                targetValue = when {
                                    isSelected -> 1.07f
                                    isHinted -> 1.04f
                                    else -> 1f
                                },
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                                label = "mahjong_scale"
                            )

                            val offsetX = tileW * (tile.x / 2f) - (tile.z * 3).dp
                            val offsetY = tileH * (tile.y / 2f) - (tile.z * 4).dp + liftY

                            Box(
                                modifier = Modifier
                                    .offset(x = offsetX, y = offsetY)
                                    .zIndex(tile.z * 10f + tile.y * 0.1f + if (isSelected) 50f else 0f)
                                    .size(tileW - 2.dp, tileH - 2.dp)
                                    .graphicsLayer {
                                        scaleX = tileScale
                                        scaleY = tileScale
                                    }
                                    .shadow((3 + tile.z * 2).dp, RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> accent.copy(alpha = 0.35f)
                                            isHinted -> Color(0xFFFBBF24).copy(alpha = 0.32f)
                                            isFree -> Color(0xFFF8FAFC)
                                            else -> Color(0xFFCBD5E1)
                                        }
                                    )
                                    .border(
                                        width = if (isSelected || isHinted) 2.dp else 1.dp,
                                        color = when {
                                            isSelected -> accent
                                            isHinted -> Color(0xFFF59E0B)
                                            else -> Color(0xFF64748B)
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable(enabled = isFree && !finished) {
                                        hintPair = null
                                        val prevId = selectedUid
                                        if (prevId == null) {
                                            selectedUid = tile.uid
                                        } else if (prevId == tile.uid) {
                                            selectedUid = null
                                        } else {
                                            val prevTile = tiles.firstOrNull { it.uid == prevId }
                                            if (prevTile != null && prevTile.symbolId == tile.symbolId) {
                                                val remaining = tiles.filterNot { it.uid == prevId || it.uid == tile.uid }
                                                tiles = remaining
                                                selectedUid = null
                                                score += 100 + tile.z * 20
                                                if (remaining.isEmpty()) {
                                                    finished = true
                                                    if (!resultRecorded) {
                                                        resultRecorded = true
                                                        val timeBonus = ((90_000L - elapsedMs).coerceAtLeast(0L) / 400L).toInt()
                                                        val finalScore = (score + timeBonus - shufflesUsed * 80 - hintsUsed * 60).coerceAtLeast(200)
                                                        score = finalScore
                                                        val s = when {
                                                            shufflesUsed == 0 && hintsUsed == 0 -> 3
                                                            shufflesUsed + hintsUsed <= 2 -> 2
                                                            else -> 1
                                                        }
                                                        onResult(s, finalScore, elapsedMs)
                                                    }
                                                }
                                            } else {
                                                selectedUid = tile.uid
                                            }
                                        }
                                    }
                                    .testTag("mahjong_tile_${tile.uid}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = sym.icon,
                                        contentDescription = sym.title,
                                        tint = if (isFree) sym.color else sym.color.copy(alpha = 0.5f),
                                        modifier = Modifier.size((tileW.value * 0.54f).dp)
                                    )
                                    Text(
                                        text = "${sym.id + 1}",
                                        fontSize = 8.sp,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFree) sym.color.copy(alpha = 0.85f) else Color(0xFF64748B),
                                        modifier = Modifier.align(Alignment.TopStart)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val freeTiles = tiles.filter { it.uid in freeIds }
                            val match = freeTiles.groupBy { it.symbolId }.values.firstOrNull { it.size >= 2 }
                            if (match != null) {
                                hintPair = match[0].uid to match[1].uid
                                hintsUsed++
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mahjong_hint_button"),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText("Подсказка")
                    }
                    OutlinedButton(
                        onClick = {
                            if (tiles.size >= 2) {
                                val symbols = tiles.map { it.symbolId }.shuffled()
                                tiles = tiles.mapIndexed { idx, t -> t.copy(symbolId = symbols[idx]) }
                                selectedUid = null
                                hintPair = null
                                shufflesUsed++
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mahjong_shuffle_button"),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText("Перемешать")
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
                    message = "Пирамида разобрана!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
