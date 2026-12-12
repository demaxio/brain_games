package com.example.ui.games

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.random.Random

private val PAIR_ICONS: List<Pair<ImageVector, Color>> = listOf(
    Icons.Filled.Star to Color(0xFFFBBF24),
    Icons.Filled.Favorite to Color(0xFFF43F5E),
    Icons.Filled.Bolt to Color(0xFFF59E0B),
    Icons.Filled.Eco to Color(0xFF10B981),
    Icons.Filled.AcUnit to Color(0xFF38BDF8),
    Icons.Filled.Diamond to Color(0xFFA855F7),
    Icons.Filled.LocalFireDepartment to Color(0xFFFB7185),
    Icons.Filled.NightsStay to Color(0xFF818CF8),
    Icons.Filled.WbSunny to Color(0xFFFB923C),
    Icons.Filled.MusicNote to Color(0xFF14B8A6),
    Icons.Filled.Pets to Color(0xFFEC4899),
    Icons.Filled.RocketLaunch to Color(0xFF6366F1),
    Icons.Filled.Anchor to Color(0xFF0EA5E9),
    Icons.Filled.Key to Color(0xFFEAB308),
    Icons.Filled.Spa to Color(0xFF22C55E),
    Icons.Filled.Flight to Color(0xFF60A5FA),
    Icons.Filled.AutoAwesome to Color(0xFFC084FC),
    Icons.Filled.Cake to Color(0xFFF472B6),
    Icons.Filled.BugReport to Color(0xFF34D399),
    Icons.Filled.Hexagon to Color(0xFF2DD4BF)
)

private data class MemoryCard(
    val uid: Int,
    val pairId: Int,
    val matched: Boolean = false
)

private fun buildPairDeck(level: Int): Triple<Int, Int, List<MemoryCard>> {
    val (cols, rows) = when (level) {
        in 1..10 -> 3 to 2
        in 11..24 -> 4 to 3
        in 25..44 -> 4 to 4
        in 45..62 -> 5 to 4
        else -> 6 to 6
    }
    val pairCount = (cols * rows) / 2
    val rng = Random(level * 3571 + 29)
    val iconOrder = PAIR_ICONS.indices.shuffled(rng).take(pairCount)
    val cardPairIds = (iconOrder + iconOrder).shuffled(rng)
    val cards = cardPairIds.mapIndexed { idx, pid -> MemoryCard(uid = idx, pairId = pid) }
    return Triple(cols, rows, cards)
}

@Composable
fun PairMatchGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.PAIR_MATCH
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val (cols, rows, initialCards) = remember(level, runKey) { buildPairDeck(level) }

    var cards by remember(level, runKey) { mutableStateOf(initialCards) }
    var flippedIndices by remember(level, runKey) { mutableStateOf<List<Int>>(emptyList()) }
    var isPeeking by remember(level, runKey) { mutableStateOf(level <= 26) }
    var isResolving by remember(level, runKey) { mutableStateOf(false) }
    var moves by remember(level, runKey) { mutableIntStateOf(0) }
    var combo by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    // Initial short peek on early levels
    LaunchedEffect(level, runKey) {
        if (level <= 26) {
            isPeeking = true
            delay((1500L - level * 32L).coerceAtLeast(700L))
            isPeeking = false
        }
    }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            if (!isPeeking) elapsedMs += 250L
        }
    }

    // Resolve pair mismatch delay
    LaunchedEffect(level, runKey, flippedIndices) {
        if (flippedIndices.size == 2) {
            isResolving = true
            val first = cards[flippedIndices[0]]
            val second = cards[flippedIndices[1]]
            if (first.pairId == second.pairId) {
                delay(240L)
                val updated = cards.mapIndexed { idx, c ->
                    if (idx == flippedIndices[0] || idx == flippedIndices[1]) c.copy(matched = true) else c
                }
                cards = updated
                combo++
                score += 100 + combo * 30
                flippedIndices = emptyList()
                isResolving = false
                if (updated.all { it.matched }) {
                    finished = true
                    if (!resultRecorded) {
                        resultRecorded = true
                        val totalPairs = updated.size / 2
                        val idealMoves = totalPairs + totalPairs / 2
                        val finalScore = (score + (500 - (moves - totalPairs).coerceAtLeast(0) * 15)).coerceAtLeast(200)
                        score = finalScore
                        val stars = when {
                            moves <= idealMoves + 2 -> 3
                            moves <= idealMoves * 2 -> 2
                            else -> 1
                        }
                        onResult(stars, finalScore, elapsedMs)
                    }
                }
            } else {
                delay(650L)
                combo = 0
                flippedIndices = emptyList()
                isResolving = false
            }
        }
    }

    val totalPairs = cards.size / 2
    val matchedPairs = cards.count { it.matched } / 2
    val won = finished && cards.all { it.matched }
    val stars = when {
        !won -> 0
        moves <= totalPairs + totalPairs / 2 + 2 -> 3
        moves <= (totalPairs + totalPairs / 2) * 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Пары: $matchedPairs/$totalPairs • Ходы: $moves",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (isPeeking) {
                    Text(
                        text = "Запоминайте расположение карт...",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val cellSize = minOf(
                        (maxWidth - 8.dp * (cols - 1)) / cols,
                        (maxHeight - 8.dp * (rows - 1)) / rows,
                        86.dp
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (r in 0 until rows) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (c in 0 until cols) {
                                    val idx = r * cols + c
                                    val card = cards[idx]
                                    val isFaceUp = isPeeking || card.matched || idx in flippedIndices
                                    val rotation by animateFloatAsState(
                                        targetValue = if (isFaceUp) 180f else 0f,
                                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                        label = "card_flip_rotation"
                                    )
                                    val cardScale by animateFloatAsState(
                                        targetValue = when {
                                            card.matched -> 0.96f
                                            idx in flippedIndices -> 1.04f
                                            else -> 1f
                                        },
                                        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                                        label = "card_scale"
                                    )
                                    val showFront = rotation > 90f
                                    val (icon, color) = PAIR_ICONS[card.pairId % PAIR_ICONS.size]

                                    Box(
                                        modifier = Modifier
                                            .size(cellSize)
                                            .graphicsLayer {
                                                rotationY = rotation
                                                cameraDistance = 12f * density
                                                scaleX = cardScale
                                                scaleY = cardScale
                                            }
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                when {
                                                    card.matched -> accent.copy(alpha = 0.22f)
                                                    showFront -> MaterialTheme.colorScheme.surface
                                                    else -> accent.copy(alpha = 0.14f)
                                                }
                                            )
                                            .border(
                                                width = if (idx in flippedIndices) 2.dp else 1.dp,
                                                color = when {
                                                    card.matched -> accent.copy(alpha = 0.65f)
                                                    showFront -> color.copy(alpha = 0.7f)
                                                    else -> accent.copy(alpha = 0.35f)
                                                },
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable(
                                                enabled = !finished && !isPeeking && !isResolving && !card.matched && idx !in flippedIndices
                                            ) {
                                                val nextFlipped = flippedIndices + idx
                                                flippedIndices = nextFlipped
                                                if (nextFlipped.size == 2) {
                                                    moves++
                                                }
                                            }
                                            .testTag("pair_card_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (showFront) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = color,
                                                modifier = Modifier
                                                    .size(cellSize * 0.52f)
                                                    .graphicsLayer { rotationY = 180f }
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.QuestionMark,
                                                contentDescription = "Закрытая карта",
                                                tint = accent.copy(alpha = 0.55f),
                                                modifier = Modifier.size(cellSize * 0.36f)
                                            )
                                        }
                                    }
                                }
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
                    message = "Все $totalPairs пар найдены за $moves ходов!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
