package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private val BALL_COLORS = listOf(
    Color(0xFFF43F5E),
    Color(0xFF3B82F6),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFA855F7),
    Color(0xFF06B6D4)
)

private data class BouncingBallSpec(
    val index: Int,
    val color: Color,
    val maxBounceFraction: Float, // 0.25..0.92 of arena height
    val phaseOffset: Float,
    val speedMult: Float
)

private data class BouncingRound(
    val askHighest: Boolean,
    val balls: List<BouncingBallSpec>,
    val answerIndex: Int
)

private fun generateBouncingRound(level: Int, round: Int): BouncingRound {
    val rng = Random(level * 1777 + round * 47)
    val ballCount = when (level) {
        in 1..10 -> 3
        in 11..25 -> 4
        in 26..40 -> 5
        else -> 6
    }
    val askHighest = rng.nextBoolean()
    val minGap = (0.14f - level * 0.0018f).coerceAtLeast(0.055f)
    val baseHeights = MutableList(ballCount) { i ->
        (0.28f + i * minGap).coerceAtMost(0.92f)
    }.shuffled(rng)

    val balls = (0 until ballCount).map { i ->
        BouncingBallSpec(
            index = i,
            color = BALL_COLORS[i % BALL_COLORS.size],
            maxBounceFraction = baseHeights[i],
            phaseOffset = rng.nextFloat() * PI.toFloat(),
            speedMult = 0.85f + rng.nextFloat() * 0.35f + level * 0.006f
        )
    }
    val target = if (askHighest) {
        balls.maxBy { it.maxBounceFraction }.index
    } else {
        balls.minBy { it.maxBounceFraction }.index
    }
    return BouncingRound(askHighest, balls, target)
}

@Composable
fun BouncingBallsGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.BOUNCING_BALLS
    val accent = game.domain.accentColor
    val totalRounds = (6 + level / 8).coerceAtMost(12)
    val timeLimitMs = (36_000L - level * 220L).coerceAtLeast(22_000L)

    var runKey by remember(level) { mutableIntStateOf(0) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var animTime by remember(level, runKey) { mutableFloatStateOf(0f) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val currentRound = remember(level, runKey, round) { generateBouncingRound(level, round) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(16L)
            elapsedMs += 16L
            animTime += 0.038f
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
        mistakes == 0 && elapsedMs < timeLimitMs * 0.7 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = (timeLimitMs - elapsedMs).coerceAtLeast(0L),
        score = score,
        statusBadge = "Раунд ${round + 1}/$totalRounds",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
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

                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (currentRound.askHighest) {
                            "Какой шар прыгает ВЫШЕ всех?"
                        } else {
                            "Какой шар прыгает НИЖЕ всех?"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                // Bouncing Arena
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF0A0F1F))
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        .padding(12.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val floorY = size.height * 0.88f
                        val topLimit = size.height * 0.12f
                        val usableH = floorY - topLimit
                        val count = currentRound.balls.size
                        val slotW = size.width / count
                        val radius = minOf(slotW * 0.28f, 34f)

                        // Floor line
                        drawLine(
                            color = Color(0xFF334155),
                            start = Offset(0f, floorY),
                            end = Offset(size.width, floorY),
                            strokeWidth = 4f
                        )

                        // Subtle guide lines
                        for (g in 1..3) {
                            val gy = floorY - usableH * (g / 4f)
                            drawLine(
                                color = Color(0xFF1E293B),
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 1.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                            )
                        }

                        currentRound.balls.forEach { ball ->
                            val cx = slotW * (ball.index + 0.5f)
                            val bounceWave = abs(sin(animTime * ball.speedMult + ball.phaseOffset))
                            val peakY = floorY - radius - usableH * ball.maxBounceFraction * bounceWave
                            drawCircle(
                                color = ball.color.copy(alpha = 0.25f),
                                radius = radius * 1.25f,
                                center = Offset(cx, peakY)
                            )
                            drawCircle(
                                color = ball.color,
                                radius = radius,
                                center = Offset(cx, peakY)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.7f),
                                radius = radius * 0.28f,
                                center = Offset(cx - radius * 0.25f, peakY - radius * 0.25f)
                            )
                        }
                    }
                }

                // Numbered colored ball choice buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    currentRound.balls.forEach { ball ->
                        Button(
                            onClick = {
                                if (finished) return@Button
                                if (ball.index == currentRound.answerIndex) {
                                    score += 110 + level * 4
                                    if (round + 1 >= totalRounds) {
                                        finished = true
                                        won = true
                                        if (!resultRecorded) {
                                            resultRecorded = true
                                            val bonus = ((timeLimitMs - elapsedMs) / 45L).toInt().coerceAtLeast(0)
                                            val finalScore = (score + bonus - mistakes * 50).coerceAtLeast(200)
                                            score = finalScore
                                            val s = when {
                                                mistakes == 0 && elapsedMs < timeLimitMs * 0.7 -> 3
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
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("bouncing_ball_btn_${ball.index}"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ball.color),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${ball.index + 1}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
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
                    message = if (won) "Наблюдательность на высоте! Ошибок: $mistakes" else "Время вышло",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
