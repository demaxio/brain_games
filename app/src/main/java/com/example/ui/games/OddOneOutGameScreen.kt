package com.example.ui.games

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Pentagon
import androidx.compose.material.icons.filled.Square
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameType
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class OddRound(
    val gridSize: Int,
    val oddIndex: Int,
    val normalText: String?,
    val oddText: String?,
    val normalIcon: ImageVector?,
    val oddIcon: ImageVector?,
    val normalColor: Color,
    val oddColor: Color,
    val normalRotation: Float,
    val oddRotation: Float,
    val prompt: String
)

private val LETTER_CONFUSIONS = listOf(
    'Ш' to 'Щ', 'П' to 'Л', 'О' to 'С', 'Е' to 'Ё', 'З' to 'Э',
    'В' to 'Б', 'Г' to 'Т', 'И' to 'Й', 'Р' to 'Ь', 'Н' to 'П',
    '8' to 'B', '0' to 'O', '6' to '9', '5' to 'S', '1' to '7'
)

private val SHAPE_PAIRS = listOf(
    Icons.Filled.Hexagon to Icons.Filled.Pentagon,
    Icons.Filled.Square to Icons.Filled.Diamond,
    Icons.Filled.Circle to Icons.Filled.ChangeHistory,
    Icons.Filled.Star to Icons.Filled.Hexagon
)

private val BASE_COLORS = listOf(
    Color(0xFF06B6D4), Color(0xFF6366F1), Color(0xFF10B981),
    Color(0xFFF59E0B), Color(0xFFF43F5E), Color(0xFFA855F7)
)

private fun generateOddRound(level: Int, round: Int): OddRound {
    val rng = Random(level * 997 + round * 31)
    val gridSize = when (level) {
        in 1..16 -> 3
        in 17..36 -> 4
        in 37..58 -> 5
        else -> 6
    }
    val total = gridSize * gridSize
    val oddIdx = rng.nextInt(total)
    val baseColor = BASE_COLORS[rng.nextInt(BASE_COLORS.size)]

    return when ((level + round) % 3) {
        0 -> {
            // Subtle color shade difference (tighter delta as level rises)
            val pair = SHAPE_PAIRS[rng.nextInt(SHAPE_PAIRS.size)]
            val delta = (0.36f - level * 0.0032f).coerceAtLeast(0.11f)
            val oddColor = Color(
                red = (baseColor.red + delta).coerceIn(0f, 1f),
                green = (baseColor.green - delta * 0.6f).coerceIn(0f, 1f),
                blue = (baseColor.blue + delta * 0.4f).coerceIn(0f, 1f),
                alpha = 1f
            )
            OddRound(
                gridSize = gridSize,
                oddIndex = oddIdx,
                normalText = null,
                oddText = null,
                normalIcon = pair.first,
                oddIcon = pair.first,
                normalColor = baseColor,
                oddColor = oddColor,
                normalRotation = 0f,
                oddRotation = 0f,
                prompt = "Найдите фигуру другого оттенка"
            )
        }
        1 -> {
            // Confusing character pair
            val (a, b) = LETTER_CONFUSIONS[rng.nextInt(LETTER_CONFUSIONS.size)]
            val swap = rng.nextBoolean()
            OddRound(
                gridSize = gridSize,
                oddIndex = oddIdx,
                normalText = (if (swap) b else a).toString(),
                oddText = (if (swap) a else b).toString(),
                normalIcon = null,
                oddIcon = null,
                normalColor = baseColor,
                oddColor = baseColor,
                normalRotation = 0f,
                oddRotation = 0f,
                prompt = "Найдите отличающийся символ"
            )
        }
        else -> {
            // Shape or rotation difference
            val pair = SHAPE_PAIRS[rng.nextInt(SHAPE_PAIRS.size)]
            val rotateMode = rng.nextBoolean() && level >= 16
            OddRound(
                gridSize = gridSize,
                oddIndex = oddIdx,
                normalText = null,
                oddText = null,
                normalIcon = pair.first,
                oddIcon = if (rotateMode) pair.first else pair.second,
                normalColor = baseColor,
                oddColor = baseColor,
                normalRotation = 0f,
                oddRotation = if (rotateMode) 45f else 0f,
                prompt = if (rotateMode) "Найдите повёрнутую фигуру" else "Найдите другую фигуру"
            )
        }
    }
}

@Composable
fun OddOneOutGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.ODD_ONE_OUT
    val accent = game.domain.accentColor
    val totalRounds = (5 + level / 13).coerceAtMost(10)
    val timeLimitMs = (35_000L - level * 170L).coerceAtLeast(18_000L)

    var runKey by remember(level) { mutableIntStateOf(0) }
    var round by remember(level, runKey) { mutableIntStateOf(1) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val currentRound = remember(level, runKey, round) { generateOddRound(level, round) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(100L)
            elapsedMs += 100L
            if (elapsedMs >= timeLimitMs) {
                finished = true
                won = false
                if (!resultRecorded) {
                    resultRecorded = true
                    onResult(0, score, elapsedMs)
                }
            }
        }
    }

    val stars = when {
        !won -> 0
        mistakes == 0 && elapsedMs < timeLimitMs * 0.65 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = (timeLimitMs - elapsedMs).coerceAtLeast(0L),
        score = score,
        statusBadge = "Раунд $round/$totalRounds",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LinearProgressIndicator(
                    progress = { ((timeLimitMs - elapsedMs).toFloat() / timeLimitMs).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.2f)
                )

                Text(
                    text = currentRound.prompt,
                    style = MaterialTheme.typography.titleMedium
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val gridDim = minOf(maxWidth, maxHeight, 400.dp)
                    val g = currentRound.gridSize
                    Column(
                        modifier = Modifier.size(gridDim),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (r in 0 until g) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (c in 0 until g) {
                                    val idx = r * g + c
                                    val isOdd = idx == currentRound.oddIndex
                                    val color = if (isOdd) currentRound.oddColor else currentRound.normalColor
                                    val rot = if (isOdd) currentRound.oddRotation else currentRound.normalRotation

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable(enabled = !finished) {
                                                if (isOdd) {
                                                    score += 120 + level * 8
                                                    if (round >= totalRounds) {
                                                        finished = true
                                                        won = true
                                                        if (!resultRecorded) {
                                                            resultRecorded = true
                                                            val timeBonus = ((timeLimitMs - elapsedMs) / 50L).toInt().coerceAtLeast(0)
                                                            val finalScore = (score + timeBonus - mistakes * 40).coerceAtLeast(150)
                                                            score = finalScore
                                                            val s = when {
                                                                mistakes == 0 && elapsedMs < timeLimitMs * 0.65 -> 3
                                                                mistakes <= 2 -> 2
                                                                else -> 1
                                                            }
                                                            onResult(s, finalScore, elapsedMs)
                                                        }
                                                    } else {
                                                        round++
                                                    }
                                                } else {
                                                    mistakes++
                                                    elapsedMs += 1500L
                                                }
                                            }
                                            .testTag("odd_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val txt = if (isOdd) currentRound.oddText else currentRound.normalText
                                        val ico = if (isOdd) currentRound.oddIcon else currentRound.normalIcon
                                        if (txt != null) {
                                            Text(
                                                text = txt,
                                                fontSize = when (g) {
                                                    3 -> 34.sp
                                                    4 -> 26.sp
                                                    5 -> 22.sp
                                                    else -> 18.sp
                                                },
                                                fontWeight = FontWeight.Bold,
                                                color = color
                                            )
                                        } else if (ico != null) {
                                            Icon(
                                                imageVector = ico,
                                                contentDescription = null,
                                                tint = color,
                                                modifier = Modifier
                                                    .size(
                                                        when (g) {
                                                            3 -> 46.dp
                                                            4 -> 36.dp
                                                            5 -> 28.dp
                                                            else -> 22.dp
                                                        }
                                                    )
                                                    .rotate(rot)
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
                    message = if (won) "Найдены все отличия! Ошибок: $mistakes" else "Время вышло",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
