package com.example.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class MathQuestion(
    val expression: String,
    val correctAnswer: Int,
    val options: List<Int>
)

private fun generateMathQuestion(level: Int, qIndex: Int): MathQuestion {
    val rng = Random(level * 2029 + qIndex * 53)
    val (expr, ans) = when (level) {
        in 1..16 -> {
            val a = rng.nextInt(2, 10 + level)
            val b = rng.nextInt(1, 10 + level / 2)
            if (rng.nextBoolean()) "$a + $b = ?" to (a + b)
            else {
                val big = maxOf(a, b)
                val small = minOf(a, b)
                "$big − $small = ?" to (big - small)
            }
        }
        in 17..38 -> {
            when (rng.nextInt(3)) {
                0 -> {
                    val a = rng.nextInt(12, 45 + level / 2)
                    val b = rng.nextInt(8, 35 + level / 2)
                    "$a + $b = ?" to (a + b)
                }
                1 -> {
                    val b = rng.nextInt(8, 35)
                    val a = b + rng.nextInt(5, 45)
                    "$a − $b = ?" to (a - b)
                }
                else -> {
                    val a = rng.nextInt(3, 12)
                    val b = rng.nextInt(3, 12)
                    "$a × $b = ?" to (a * b)
                }
            }
        }
        in 39..58 -> {
            when (rng.nextInt(3)) {
                0 -> {
                    val b = rng.nextInt(2, 12)
                    val q = rng.nextInt(3, 15)
                    "${b * q} ÷ $b = ?" to q
                }
                1 -> {
                    val x = rng.nextInt(5, 35)
                    val a = rng.nextInt(10, 40)
                    "$a + ? = ${a + x}" to x
                }
                else -> {
                    val a = rng.nextInt(4, 15)
                    val b = rng.nextInt(4, 14)
                    "$a × $b = ?" to (a * b)
                }
            }
        }
        else -> {
            val a = rng.nextInt(3, 12)
            val b = rng.nextInt(3, 12)
            val c = rng.nextInt(2, 18)
            if (rng.nextBoolean()) {
                "$a × $b + $c = ?" to (a * b + c)
            } else {
                val prod = a * b
                val sub = minOf(prod - 1, c)
                "$a × $b − $sub = ?" to (prod - sub)
            }
        }
    }

    val wrongSet = mutableSetOf<Int>()
    val offsets = listOf(-10, -4, -3, -2, -1, 1, 2, 3, 4, 10)
    while (wrongSet.size < 3) {
        val candidate = ans + offsets[rng.nextInt(offsets.size)]
        if (candidate != ans && candidate >= 0) wrongSet.add(candidate)
    }
    val options = (wrongSet.toList() + ans).shuffled(rng)
    return MathQuestion(expr, ans, options)
}

@Composable
fun SpeedMathGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.SPEED_MATH
    val accent = game.domain.accentColor
    val totalQuestions = (8 + level / 9).coerceAtMost(16)
    val timeLimitMs = (36_000L - level * 170L).coerceAtLeast(20_000L)

    var runKey by remember(level) { mutableIntStateOf(0) }
    var qIndex by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var streak by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val currentQuestion = remember(level, runKey, qIndex) { generateMathQuestion(level, qIndex) }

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
        mistakes == 0 && elapsedMs < timeLimitMs * 0.7 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = (timeLimitMs - elapsedMs).coerceAtLeast(0L),
        score = score,
        statusBadge = "Пример ${qIndex + 1}/$totalQuestions • Серия: ×$streak",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                LinearProgressIndicator(
                    progress = { ((timeLimitMs - elapsedMs).toFloat() / timeLimitMs).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.2f)
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 42.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AutoResizeText(
                            text = "Решите как можно быстрее",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        AutoResizeText(
                            text = currentQuestion.expression,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 38.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    for (row in 0..1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            for (col in 0..1) {
                                val optIdx = row * 2 + col
                                val option = currentQuestion.options[optIdx]
                                Button(
                                    onClick = {
                                        if (finished) return@Button
                                        if (option == currentQuestion.correctAnswer) {
                                            streak++
                                            score += 80 + streak * 15 + level * 3
                                            if (qIndex + 1 >= totalQuestions) {
                                                finished = true
                                                won = true
                                                if (!resultRecorded) {
                                                    resultRecorded = true
                                                    val timeBonus = ((timeLimitMs - elapsedMs) / 40L).toInt().coerceAtLeast(0)
                                                    val finalScore = (score + timeBonus - mistakes * 50).coerceAtLeast(200)
                                                    score = finalScore
                                                    val s = when {
                                                        mistakes == 0 && elapsedMs < timeLimitMs * 0.7 -> 3
                                                        mistakes <= 2 -> 2
                                                        else -> 1
                                                    }
                                                    onResult(s, finalScore, elapsedMs)
                                                }
                                            } else {
                                                qIndex++
                                            }
                                        } else {
                                            streak = 0
                                            mistakes++
                                            elapsedMs += 1500L
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(68.dp)
                                        .testTag("math_option_$optIdx"),
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = CompactButtonPadding,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    AutoResizeText(
                                        text = "$option",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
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
                    message = if (won) "Все $totalQuestions примеров решены! Ошибок: $mistakes" else "Время истекло",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
