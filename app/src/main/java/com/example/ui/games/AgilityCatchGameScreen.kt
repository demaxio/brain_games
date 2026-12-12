package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.components.LocalGameRestartCount
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

private data class ReflexOrb(
    val id: Int,
    val normX: Float, // 0.12..0.88
    val normY: Float, // 0.12..0.88
    val isHazard: Boolean,
    val remainingMs: Long,
    val totalMs: Long
)

@Composable
fun AgilityCatchGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.AGILITY_CATCH
    val accent = game.domain.accentColor
    val targetGoal = (10 + level / 5).coerceAtMost(26)
    val orbLifeMs = (2400L - level * 15L).coerceAtLeast(1150L)
    val spawnIntervalMs = (950L - level * 6L).coerceAtLeast(430L)

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var orbs by remember(level, runKey) { mutableStateOf<List<ReflexOrb>>(emptyList()) }
    var caught by remember(level, runKey) { mutableIntStateOf(0) }
    var lives by remember(level, runKey) { mutableIntStateOf(3) }
    var combo by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(level, runKey, finished) {
        val rng = Random(level * 811 + runKey * 23)
        var nextId = 1
        var spawnAccum = spawnIntervalMs
        while (!finished) {
            delay(40L)
            elapsedMs += 40L
            spawnAccum += 40L

            var missedValid = 0
            val updated = orbs.mapNotNull { orb ->
                val rem = orb.remainingMs - 40L
                if (rem <= 0L) {
                    if (!orb.isHazard) missedValid++
                    null
                } else {
                    orb.copy(remainingMs = rem)
                }
            }.toMutableList()

            if (missedValid > 0) {
                combo = 0
                lives -= missedValid
                if (lives <= 0) {
                    orbs = emptyList()
                    finished = true
                    won = false
                    if (!resultRecorded) {
                        resultRecorded = true
                        onResult(0, score, elapsedMs)
                    }
                    continue
                }
            }

            if (spawnAccum >= spawnIntervalMs && updated.size < 5) {
                spawnAccum = 0L
                val isHazard = level >= 6 && rng.nextFloat() < (0.22f + level * 0.0018f).coerceAtMost(0.36f)
                updated.add(
                    ReflexOrb(
                        id = nextId++,
                        normX = 0.14f + rng.nextFloat() * 0.72f,
                        normY = 0.14f + rng.nextFloat() * 0.72f,
                        isHazard = isHazard,
                        remainingMs = orbLifeMs,
                        totalMs = orbLifeMs
                    )
                )
            }
            orbs = updated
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
        statusBadge = "Сферы: $caught/$targetGoal",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LinearProgressIndicator(
                        progress = { (caught.toFloat() / targetGoal).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = Color(0xFF10B981),
                        trackColor = Color(0xFF10B981).copy(alpha = 0.2f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(3) { idx ->
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = if (idx < lives) accent else Color.Gray.copy(alpha = 0.3f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Нажимайте на голубые сферы, не трогайте красные!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0A0F1F))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(level, runKey, finished) {
                            if (finished) return@pointerInput
                            detectTapGestures { tapOffset ->
                                val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                val hitRadius = minOf(w, h) * 0.11f
                                val hit = orbs.lastOrNull { orb ->
                                    val cx = orb.normX * w
                                    val cy = orb.normY * h
                                    hypot(tapOffset.x - cx, tapOffset.y - cy) <= hitRadius
                                }
                                if (hit != null) {
                                    orbs = orbs.filterNot { it.id == hit.id }
                                    if (hit.isHazard) {
                                        combo = 0
                                        lives--
                                        if (lives <= 0) {
                                            finished = true
                                            won = false
                                            if (!resultRecorded) {
                                                resultRecorded = true
                                                onResult(0, score, elapsedMs)
                                            }
                                        }
                                    } else {
                                        combo++
                                        caught++
                                        score += 75 + combo * 15 + level * 3
                                        if (caught >= targetGoal) {
                                            finished = true
                                            won = true
                                            if (!resultRecorded) {
                                                resultRecorded = true
                                                val finalScore = (score + lives * 180).coerceAtLeast(200)
                                                score = finalScore
                                                val s = when {
                                                    lives == 3 -> 3
                                                    lives == 2 -> 2
                                                    else -> 1
                                                }
                                                onResult(s, finalScore, elapsedMs)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        .testTag("agility_catch_arena")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val baseR = minOf(size.width, size.height) * 0.075f
                        for (orb in orbs) {
                            val center = Offset(orb.normX * size.width, orb.normY * size.height)
                            val lifeFrac = (orb.remainingMs.toFloat() / orb.totalMs).coerceIn(0f, 1f)
                            val col = if (orb.isHazard) Color(0xFFF43F5E) else Color(0xFF06B6D4)

                            drawCircle(
                                color = col.copy(alpha = 0.25f),
                                radius = baseR * (1f + lifeFrac * 0.55f),
                                center = center,
                                style = Stroke(width = 4f)
                            )
                            drawCircle(
                                color = col,
                                radius = baseR,
                                center = center
                            )
                            drawCircle(
                                color = Color.White,
                                radius = baseR * 0.35f,
                                center = center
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
                    message = if (won) "Отличная реакция! Серия: $combo" else "Закончились жизни",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
