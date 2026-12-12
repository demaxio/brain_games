package com.example.ui.games

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.components.LocalGameRestartCount
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

private val TILE_PALETTE = listOf(
    Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFF6366F1),
    Color(0xFFF59E0B), Color(0xFFF43F5E), Color(0xFFA855F7)
)

@Composable
fun SequenceMemoryGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.SEQUENCE_MEMORY
    val accent = game.domain.accentColor

    val gridSize = when (level) {
        in 1..26 -> 3
        in 27..54 -> 4
        else -> 5
    }
    val roundsInLevel = if (level <= 26) 2 else 3
    val baseSeqLength = (3 + level / 10).coerceAtMost(10)
    val flashMs = (560L - level * 4L).coerceAtLeast(250L)

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(1) }
    var sequence by remember(level, runKey, round) {
        mutableStateOf(
            List(baseSeqLength + (round - 1)) {
                Random(level * 1009 + runKey * 37 + round * 19 + it * 7).nextInt(gridSize * gridSize)
            }
        )
    }
    var activeTile by remember(level, runKey, round) { mutableIntStateOf(-1) }
    var isPlayingBack by remember(level, runKey, round) { mutableStateOf(true) }
    var inputStep by remember(level, runKey, round) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    LaunchedEffect(level, runKey, round) {
        isPlayingBack = true
        activeTile = -1
        delay(450L)
        for (cellIdx in sequence) {
            activeTile = cellIdx
            delay(flashMs)
            activeTile = -1
            delay(160L)
        }
        isPlayingBack = false
    }

    val stars = when {
        !won -> 0
        mistakes == 0 -> 3
        mistakes == 1 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Раунд $round/$roundsInLevel • Ошибки: $mistakes/3",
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
                Surface(
                    color = if (isPlayingBack) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (isPlayingBack) {
                            "Запоминайте последовательность (${sequence.size})..."
                        } else {
                            "Повторите: шаг ${inputStep + 1} из ${sequence.size}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isPlayingBack) accent else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                Spacer(Modifier.height(24.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val boardDim = minOf(maxWidth, maxHeight, 380.dp)
                    Column(
                        modifier = Modifier.size(boardDim),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (r in 0 until gridSize) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                for (c in 0 until gridSize) {
                                    val idx = r * gridSize + c
                                    val isLit = idx == activeTile
                                    val tileAccent = TILE_PALETTE[idx % TILE_PALETTE.size]
                                    val bg by animateColorAsState(
                                        targetValue = if (isLit) tileAccent else MaterialTheme.colorScheme.surface,
                                        label = "seq_tile"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(bg)
                                            .border(
                                                width = if (isLit) 3.dp else 1.dp,
                                                color = if (isLit) Color.White else tileAccent.copy(alpha = 0.4f),
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clickable(enabled = !isPlayingBack && !finished) {
                                                activeTile = idx
                                                if (sequence[inputStep] == idx) {
                                                    score += 50 + level * 4
                                                    if (inputStep + 1 >= sequence.size) {
                                                        if (round >= roundsInLevel) {
                                                            finished = true
                                                            won = true
                                                            if (!resultRecorded) {
                                                                resultRecorded = true
                                                                val s = when (mistakes) {
                                                                    0 -> 3
                                                                    1 -> 2
                                                                    else -> 1
                                                                }
                                                                val finalScore = (score + s * 150).coerceAtLeast(200)
                                                                score = finalScore
                                                                onResult(s, finalScore, elapsedMs)
                                                            }
                                                        } else {
                                                            round++
                                                        }
                                                    } else {
                                                        inputStep++
                                                    }
                                                } else {
                                                    mistakes++
                                                    if (mistakes >= 3) {
                                                        finished = true
                                                        won = false
                                                        if (!resultRecorded) {
                                                            resultRecorded = true
                                                            onResult(0, score, elapsedMs)
                                                        }
                                                    } else {
                                                        // Replay current round
                                                        inputStep = 0
                                                        runKey++
                                                    }
                                                }
                                            }
                                            .testTag("seq_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isLit) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        )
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
                    message = if (won) "Цепочки воспроизведены точно!" else "Слишком много ошибок",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
