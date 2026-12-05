package com.example.ui.games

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class StroopColor(
    val id: Int,
    val nameRu: String,
    val color: Color
)

private val STROOP_COLORS = listOf(
    StroopColor(0, "КРАСНЫЙ", Color(0xFFEF4444)),
    StroopColor(1, "СИНИЙ", Color(0xFF3B82F6)),
    StroopColor(2, "ЗЕЛЁНЫЙ", Color(0xFF10B981)),
    StroopColor(3, "ЖЁЛТЫЙ", Color(0xFFFACC15)),
    StroopColor(4, "ФИОЛЕТОВЫЙ", Color(0xFFA855F7)),
    StroopColor(5, "ОРАНЖЕВЫЙ", Color(0xFFF97316))
)

private data class StroopPrompt(
    val wordColor: StroopColor,
    val inkColor: StroopColor,
    val choices: List<StroopColor>
)

private fun generateStroopPrompt(level: Int, round: Int): StroopPrompt {
    val rng = Random(level * 4099 + round * 79)
    val poolSize = when (level) {
        in 1..12 -> 3
        in 13..28 -> 4
        else -> 6
    }
    val pool = STROOP_COLORS.take(poolSize)
    val ink = pool[rng.nextInt(pool.size)]
    val distractors = pool.filter { it.id != ink.id }
    val word = if (rng.nextFloat() < 0.8f && distractors.isNotEmpty()) {
        distractors[rng.nextInt(distractors.size)]
    } else {
        ink
    }
    return StroopPrompt(word, ink, pool.shuffled(rng))
}

@Composable
fun StroopSprintGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.STROOP_SPRINT
    val accent = game.domain.accentColor
    val totalRounds = (10 + level / 5).coerceAtMost(20)
    val timeLimitMs = (32_000L - level * 220L).coerceAtLeast(18_000L)

    var runKey by remember(level) { mutableIntStateOf(0) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val prompt = remember(level, runKey, round) { generateStroopPrompt(level, round) }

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
        statusBadge = "Раунд ${round + 1}/$totalRounds • Ошибки: $mistakes",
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
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 44.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AutoResizeText(
                            text = "Выберите ЦВЕТ букв (не слово!)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        AutoResizeText(
                            text = prompt.wordColor.nameRu,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = prompt.inkColor.color
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    prompt.choices.chunked(2).forEach { rowChoices ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowChoices.forEach { choice ->
                                Button(
                                    onClick = {
                                        if (finished) return@Button
                                        if (choice.id == prompt.inkColor.id) {
                                            score += 85 + level * 3
                                            if (round + 1 >= totalRounds) {
                                                finished = true
                                                won = true
                                                if (!resultRecorded) {
                                                    resultRecorded = true
                                                    val timeBonus = ((timeLimitMs - elapsedMs) / 45L).toInt().coerceAtLeast(0)
                                                    val finalScore = (score + timeBonus - mistakes * 40).coerceAtLeast(200)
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
                                        .height(60.dp)
                                        .testTag("stroop_btn_${choice.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = CompactButtonPadding,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = choice.color,
                                        contentColor = if (choice.id == 3) Color.Black else Color.White
                                    )
                                ) {
                                    AutoResizeText(
                                        text = choice.nameRu,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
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
                    message = if (won) "Молниеносное переключение! Ошибок: $mistakes" else "Время вышло",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
