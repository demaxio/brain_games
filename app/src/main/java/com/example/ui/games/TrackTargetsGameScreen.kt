package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.components.LocalGameRestartCount
import com.example.ui.theme.NeuroAmber
import com.example.ui.theme.NeuroCyan
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroIndigo
import com.example.ui.theme.NeuroRose
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

private enum class MotPhase {
    MEMORIZE,
    TRACKING,
    SELECT,
    ROUND_FEEDBACK
}

private data class MotSphere(
    val id: Int,
    val x: Float,      // normalized 0.1..0.9
    val y: Float,      // normalized 0.1..0.9
    val vx: Float,
    val vy: Float,
    val isTarget: Boolean
)

private fun buildMotRound(level: Int, round: Int, runKey: Int): List<MotSphere> {
    val totalCount = when {
        level <= 26 -> 6 + level / 14
        level <= 54 -> 8 + (level - 27) / 10
        else -> 11 + (level - 55) / 9
    }
    val targetCount = when {
        level <= 26 -> 2
        level <= 54 -> 3
        else -> if (level <= 67) 4 else 5
    }
    val speed = when {
        level <= 26 -> 0.0085f + level * 0.00012f + round * 0.0005f
        level <= 54 -> 0.0125f + (level - 26) * 0.00014f + round * 0.0007f
        else -> (0.0170f + (level - 54) * 0.00018f + round * 0.0009f).coerceAtMost(0.025f)
    }
    val rng = Random(level * 4127 + round * 97 + runKey * 31)
    val list = mutableListOf<MotSphere>()
    repeat(totalCount) { idx ->
        var px = 0.5f
        var py = 0.5f
        for (tries in 0 until 25) {
            val candX = 0.12f + rng.nextFloat() * 0.76f
            val candY = 0.12f + rng.nextFloat() * 0.76f
            if (list.none { hypot(it.x - candX, it.y - candY) < 0.14f }) {
                px = candX
                py = candY
                break
            }
        }
        val angle = rng.nextFloat() * (Math.PI * 2.0)
        list.add(
            MotSphere(
                id = idx,
                x = px,
                y = py,
                vx = (kotlin.math.cos(angle) * speed).toFloat(),
                vy = (kotlin.math.sin(angle) * speed).toFloat(),
                isTarget = idx < targetCount
            )
        )
    }
    return list.shuffled(rng)
}

@Composable
fun TrackTargetsGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.TRACK_TARGETS
    val accent = game.domain.accentColor
    val totalRounds = when {
        level <= 26 -> 3
        level <= 54 -> 4
        else -> 5
    }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(1) }
    var phase by remember(level, runKey) { mutableStateOf(MotPhase.MEMORIZE) }
    var spheres by remember(level, runKey) { mutableStateOf(buildMotRound(level, 1, runKey)) }
    var selectedIds by remember(level, runKey) { mutableStateOf<Set<Int>>(emptySet()) }
    var correctTotal by remember(level, runKey) { mutableIntStateOf(0) }
    var wrongTotal by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val targetIds = remember(spheres) { spheres.filter { it.isTarget }.map { it.id }.toSet() }
    val targetCount = targetIds.size

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(200L)
            elapsedMs += 200L
        }
    }

    LaunchedEffect(level, runKey, round, phase) {
        if (finished) return@LaunchedEffect
        when (phase) {
            MotPhase.MEMORIZE -> {
                delay(2_100L)
                phase = MotPhase.TRACKING
            }

            MotPhase.TRACKING -> {
                val trackDurationMs = (4_200L + level * 45L).coerceAtMost(6_400L)
                var acc = 0L
                val tick = 25L
                while (acc < trackDurationMs && phase == MotPhase.TRACKING) {
                    delay(tick)
                    acc += tick
                    spheres = spheres.map { s ->
                        var nx = s.x + s.vx
                        var ny = s.y + s.vy
                        var nvx = s.vx
                        var nvy = s.vy
                        if (nx < 0.09f) {
                            nx = 0.09f; nvx = -nvx
                        } else if (nx > 0.91f) {
                            nx = 0.91f; nvx = -nvx
                        }
                        if (ny < 0.09f) {
                            ny = 0.09f; nvy = -nvy
                        } else if (ny > 0.91f) {
                            ny = 0.91f; nvy = -nvy
                        }
                        s.copy(x = nx, y = ny, vx = nvx, vy = nvy)
                    }
                }
                if (phase == MotPhase.TRACKING) {
                    phase = MotPhase.SELECT
                }
            }

            MotPhase.SELECT -> Unit

            MotPhase.ROUND_FEEDBACK -> {
                delay(1_150L)
                if (round >= totalRounds) {
                    finished = true
                    if (!resultRecorded) {
                        resultRecorded = true
                        val totalTargetsOverall = totalRounds * targetCount
                        val accRatio = if (totalTargetsOverall > 0) correctTotal.toFloat() / totalTargetsOverall else 1f
                        val finalScore = (score + level * 20).coerceAtLeast(150)
                        score = finalScore
                        val s = when {
                            accRatio >= 0.95f && wrongTotal == 0 -> 3
                            accRatio >= 0.72f -> 2
                            accRatio >= 0.5f -> 1
                            else -> 0
                        }
                        onResult(s, finalScore, elapsedMs)
                    }
                } else {
                    val nextR = round + 1
                    round = nextR
                    selectedIds = emptySet()
                    spheres = buildMotRound(level, nextR, runKey)
                    phase = MotPhase.MEMORIZE
                }
            }
        }
    }

    val totalTargetsOverall = totalRounds * targetCount
    val won = finished && correctTotal >= (totalTargetsOverall + 1) / 2
    val stars = when {
        !won -> 0
        correctTotal == totalTargetsOverall && wrongTotal == 0 -> 3
        correctTotal >= (totalTargetsOverall * 0.72f).toInt() -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Раунд $round/$totalRounds • Целей: $targetCount",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { ((round - 1).toFloat() / totalRounds).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.2f)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AutoResizeText(
                            text = when (phase) {
                                MotPhase.MEMORIZE -> "Запомните подсвеченные цели ($targetCount)"
                                MotPhase.TRACKING -> "Следите глазами за движением целей..."
                                MotPhase.SELECT -> "Нажмите на $targetCount цели (${selectedIds.size}/$targetCount)"
                                MotPhase.ROUND_FEEDBACK -> "Раунд завершён! Проверяем..."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = when (phase) {
                                MotPhase.MEMORIZE -> NeuroAmber
                                MotPhase.TRACKING -> accent
                                MotPhase.SELECT -> NeuroEmerald
                                MotPhase.ROUND_FEEDBACK -> accent
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val arenaSide = minOf(maxWidth, maxHeight, 390.dp)
                    Canvas(
                        modifier = Modifier
                            .size(arenaSide)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF0B1124))
                            .border(2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                            .pointerInput(phase, spheres, finished) {
                                if (finished || phase != MotPhase.SELECT) return@pointerInput
                                detectTapGestures { tap ->
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    val hitRadiusPx = minOf(w, h) * 0.085f
                                    val hit = spheres.minByOrNull { s ->
                                        hypot(s.x * w - tap.x, s.y * h - tap.y)
                                    } ?: return@detectTapGestures
                                    if (hypot(hit.x * w - tap.x, hit.y * h - tap.y) <= hitRadiusPx * 1.35f) {
                                        if (hit.id !in selectedIds) {
                                            val nextSel = selectedIds + hit.id
                                            selectedIds = nextSel
                                            if (hit.isTarget) {
                                                correctTotal++
                                                score += 110
                                            } else {
                                                wrongTotal++
                                                score = (score - 40).coerceAtLeast(0)
                                            }
                                            if (nextSel.size >= targetCount) {
                                                phase = MotPhase.ROUND_FEEDBACK
                                            }
                                        }
                                    }
                                }
                            }
                            .testTag("track_targets_arena")
                    ) {
                        val radius = size.minDimension * 0.056f
                        // Subtle coordinate grid
                        val gridCol = Color(0xFF334155).copy(alpha = 0.28f)
                        for (i in 1..3) {
                            val pos = size.width * (i / 4f)
                            drawLine(gridCol, Offset(pos, 0f), Offset(pos, size.height), strokeWidth = 1.5f)
                            drawLine(gridCol, Offset(0f, pos), Offset(size.width, pos), strokeWidth = 1.5f)
                        }

                        spheres.forEach { s ->
                            val center = Offset(s.x * size.width, s.y * size.height)
                            val isSelected = s.id in selectedIds
                            val showTargetHalo = (phase == MotPhase.MEMORIZE && s.isTarget) ||
                                (phase == MotPhase.ROUND_FEEDBACK && s.isTarget)

                            val fillColor = when {
                                phase == MotPhase.MEMORIZE && s.isTarget -> NeuroAmber
                                isSelected && s.isTarget -> NeuroEmerald
                                isSelected && !s.isTarget -> NeuroRose
                                phase == MotPhase.ROUND_FEEDBACK && s.isTarget -> NeuroCyan
                                else -> NeuroIndigo
                            }

                            if (showTargetHalo || isSelected) {
                                drawCircle(
                                    color = fillColor.copy(alpha = 0.30f),
                                    radius = radius * 1.48f,
                                    center = center
                                )
                                drawCircle(
                                    color = fillColor,
                                    radius = radius * 1.25f,
                                    center = center,
                                    style = Stroke(width = 3f)
                                )
                            }

                            drawCircle(color = fillColor, radius = radius, center = center)
                            drawCircle(
                                color = Color.White.copy(alpha = 0.72f),
                                radius = radius * 0.28f,
                                center = Offset(center.x - radius * 0.24f, center.y - radius * 0.24f)
                            )
                        }
                    }
                }

                AutoResizeText(
                    text = "Верных: $correctTotal • Ошибок: $wrongTotal",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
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
                    message = "Отслежено $correctTotal из $totalTargetsOverall целей",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
