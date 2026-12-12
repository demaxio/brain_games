package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.components.LocalGameRestartCount
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// 12. Сигнал старта (реакция на зелёный свет)
@Composable
fun ReflexSignalGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.REFLEX_SIGNAL
    val accent = game.domain.accentColor
    val totalRounds = (4 + level / 18).coerceAtMost(8)
    val maxReactionWindowMs = (950L - level * 5L).coerceAtLeast(480L)

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    var signalState by remember(level, runKey, round) { mutableIntStateOf(0) } // 0=Wait(Red), 1=Fake(Amber), 2=Go(Green)
    var goShownAtMs by remember(level, runKey, round) { mutableLongStateOf(0L) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }
    var feedback by remember(level, runKey) { mutableStateOf("Ждите ЗЕЛЁНЫЙ сигнал!") }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(40L)
            elapsedMs += 40L
        }
    }

    LaunchedEffect(level, runKey, round, finished) {
        if (finished) return@LaunchedEffect
        val rng = Random(level * 4421 + round * 37 + runKey * 13)
        signalState = 0
        delay(rng.nextLong(900L, 2100L))
        if (finished) return@LaunchedEffect
        if (level >= 12 && rng.nextFloat() < 0.45f) {
            signalState = 1 // Decoy Amber flash!
            feedback = "Осторожно, это жёлтый — ждите зелёный!"
            delay(rng.nextLong(650L, 1200L))
        }
        if (finished) return@LaunchedEffect
        signalState = 2
        goShownAtMs = elapsedMs
        feedback = "ЖМИТЕ СЕЙЧАС!"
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
        statusBadge = "Сигнал ${round + 1}/$totalRounds • Ошибки: $mistakes/3",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AutoResizeText(feedback, style = MaterialTheme.typography.titleMedium)

                val circleColor = when (signalState) {
                    0 -> Color(0xFFEF4444)
                    1 -> Color(0xFFF59E0B)
                    else -> Color(0xFF10B981)
                }

                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(CircleShape)
                        .background(circleColor.copy(alpha = 0.22f))
                        .border(4.dp, circleColor, CircleShape)
                        .clickable(enabled = !finished) {
                            if (signalState == 2) {
                                val reactMs = (elapsedMs - goShownAtMs).coerceAtLeast(40L)
                                val pts = ((maxReactionWindowMs - reactMs).coerceAtLeast(50L) / 2L).toInt() + 100
                                score += pts
                                feedback = "Отклик ${reactMs} мс (+$pts)"
                                if (round + 1 >= totalRounds) {
                                    finished = true
                                    won = true
                                    if (!resultRecorded) {
                                        resultRecorded = true
                                        val s = when (mistakes) {
                                            0 -> 3
                                            1 -> 2
                                            else -> 1
                                        }
                                        onResult(s, score, elapsedMs)
                                    }
                                } else {
                                    round++
                                }
                            } else {
                                mistakes++
                                feedback = "Фальстарт! Ждите зелёный"
                                if (mistakes >= 3) {
                                    finished = true
                                    won = false
                                    if (!resultRecorded) {
                                        resultRecorded = true
                                        onResult(0, score, elapsedMs)
                                    }
                                }
                            }
                        }
                        .testTag("reflex_circle"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (signalState) {
                            0 -> "СТОП"
                            1 -> "ЖДИ"
                            else -> "ЖМИ!"
                        },
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = circleColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Text(
                    text = "Нажмите на круг, как только он станет зелёным",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (finished) {
                LevelResultOverlay(
                    won = won,
                    stars = stars,
                    score = score,
                    durationMs = elapsedMs,
                    level = level,
                    accentColor = accent,
                    message = if (won) "Отличная реакция! Ошибок: $mistakes" else "Слишком много фальстартов",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}

// 13. Точный импульс (тайминг орбиты)
@Composable
fun OrbitTapGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.ORBIT_TAP
    val accent = game.domain.accentColor
    val targetHits = (5 + level / 12).coerceAtMost(12)
    val arcSweepDeg = (72f - level * 0.55f).coerceAtLeast(28f)
    val speedDegPerTick = (3.4f + level * 0.052f).coerceAtMost(7.6f)

    var runKey by remember(level) { mutableIntStateOf(0) }
    var angleDeg by remember(level, runKey) { mutableFloatStateOf(0f) }
    var targetStartDeg by remember(level, runKey) { mutableFloatStateOf(120f) }
    var hits by remember(level, runKey) { mutableIntStateOf(0) }
    var lives by remember(level, runKey) { mutableIntStateOf(3) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(16L)
            elapsedMs += 16L
            angleDeg = (angleDeg + speedDegPerTick) % 360f
        }
    }

    val stars = when {
        !won -> 0
        lives == 3 -> 3
        lives == 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Попадания: $hits/$targetHits • Жизни: $lives",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AutoResizeText("Попадите в зелёную дугу", style = MaterialTheme.typography.titleMedium)

                Box(
                    modifier = Modifier.size(250.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pad = 26f
                        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                        drawArc(
                            color = Color(0xFF334155),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = 18f)
                        )
                        drawArc(
                            color = Color(0xFF10B981),
                            startAngle = targetStartDeg,
                            sweepAngle = arcSweepDeg,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = 24f, cap = StrokeCap.Round)
                        )

                        val rad = (angleDeg * PI / 180.0)
                        val r = arcSize.width / 2f
                        val cx = size.width / 2f + (r * cos(rad)).toFloat()
                        val cy = size.height / 2f + (r * sin(rad)).toFloat()
                        drawCircle(color = accent, radius = 18f, center = Offset(cx, cy))
                        drawCircle(color = Color.White, radius = 7f, center = Offset(cx, cy))
                    }
                }

                Button(
                    onClick = {
                        if (finished) return@Button
                        val normAngle = ((angleDeg % 360f) + 360f) % 360f
                        val start = ((targetStartDeg % 360f) + 360f) % 360f
                        val end = start + arcSweepDeg
                        val inArc = if (end <= 360f) {
                            normAngle in start..end
                        } else {
                            normAngle >= start || normAngle <= (end - 360f)
                        }
                        if (inArc) {
                            hits++
                            score += 130 + level * 5
                            targetStartDeg = (targetStartDeg + 95f + Random.nextFloat() * 140f) % 360f
                            if (hits >= targetHits) {
                                finished = true
                                won = true
                                if (!resultRecorded) {
                                    resultRecorded = true
                                    val finalScore = score + lives * 150
                                    score = finalScore
                                    val s = when (lives) {
                                        3 -> 3
                                        2 -> 2
                                        else -> 1
                                    }
                                    onResult(s, finalScore, elapsedMs)
                                }
                            }
                        } else {
                            lives--
                            if (lives <= 0) {
                                finished = true
                                won = false
                                if (!resultRecorded) {
                                    resultRecorded = true
                                    onResult(0, score, elapsedMs)
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(60.dp).testTag("orbit_tap_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    contentPadding = CompactButtonPadding
                ) {
                    AutoResizeText("ПОПАСТЬ!", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp))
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
                    message = if (won) "Точность орбиты! Попаданий: $hits" else "Закончились жизни",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
