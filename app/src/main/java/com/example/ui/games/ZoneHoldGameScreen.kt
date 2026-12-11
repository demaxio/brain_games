package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameType
import com.example.ui.components.AlignedDPad
import com.example.ui.components.AutoResizeText
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.NeuroCyan
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroRose
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun ZoneHoldGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.ZONE_HOLD
    val accent = game.domain.accentColor

    val zoneRadiusNorm = when {
        level <= 26 -> 0.21f - level * 0.0012f
        level <= 54 -> 0.165f - (level - 26) * 0.0011f
        else -> (0.125f - (level - 54) * 0.0009f).coerceAtLeast(0.10f)
    }
    val freqX = when {
        level <= 26 -> 0.75f + level * 0.012f
        level <= 54 -> 1.25f + (level - 26) * 0.018f
        else -> (1.90f + (level - 54) * 0.022f).coerceAtMost(2.55f)
    }
    val freqY = when {
        level <= 26 -> 1.00f + level * 0.013f
        level <= 54 -> 1.55f + (level - 26) * 0.020f
        else -> (2.30f + (level - 54) * 0.025f).coerceAtMost(3.05f)
    }
    val timeLimitMs = when {
        level <= 26 -> 24_000L
        level <= 54 -> 28_000L
        else -> 32_000L
    }

    var runKey by remember(level) { mutableIntStateOf(0) }
    var zoneX by remember(level, runKey) { mutableFloatStateOf(0.5f) }
    var zoneY by remember(level, runKey) { mutableFloatStateOf(0.5f) }
    var playerX by remember(level, runKey) { mutableFloatStateOf(0.5f) }
    var playerY by remember(level, runKey) { mutableFloatStateOf(0.5f) }
    var dirX by remember(level, runKey) { mutableFloatStateOf(0f) }
    var dirY by remember(level, runKey) { mutableFloatStateOf(0f) }
    var charge by remember(level, runKey) { mutableFloatStateOf(0f) }
    var insideNow by remember(level, runKey) { mutableStateOf(true) }
    var outOfZoneMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var remainingMs by remember(level, runKey) { mutableLongStateOf(timeLimitMs) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    LaunchedEffect(level, runKey, finished) {
        val tickMs = 30L
        var t = 0f
        val playerSpeed = 0.015f
        while (!finished) {
            delay(tickMs)
            elapsedMs += tickMs
            remainingMs = (remainingMs - tickMs).coerceAtLeast(0L)
            t += tickMs / 1000f

            // Lissajous smooth target zone trajectory
            val ampX = (0.28f + (level * 0.002f)).coerceAtMost(0.36f)
            val ampY = (0.26f + (level * 0.002f)).coerceAtMost(0.35f)
            val zx = 0.5f + ampX * sin(t * freqX + level * 0.3f)
            val zy = 0.5f + ampY * cos(t * freqY + level * 0.7f)
            zoneX = zx
            zoneY = zy

            // Move player via joystick direction if active
            if (dirX != 0f || dirY != 0f) {
                playerX = (playerX + dirX * playerSpeed).coerceIn(0.06f, 0.94f)
                playerY = (playerY + dirY * playerSpeed).coerceIn(0.06f, 0.94f)
            }

            val dist = hypot(playerX - zx, playerY - zy)
            val isInside = dist <= zoneRadiusNorm
            insideNow = isInside

            val chargeRate = when {
                level <= 26 -> 0.0095f
                level <= 54 -> 0.0075f
                else -> 0.0058f
            }
            val drainRate = when {
                level <= 26 -> 0.0015f
                level <= 54 -> 0.0024f
                else -> 0.0034f
            }
            if (isInside) {
                charge = (charge + chargeRate).coerceIn(0f, 1f)
                score += 6
            } else {
                outOfZoneMs += tickMs
                charge = (charge - drainRate).coerceIn(0f, 1f)
            }

            if (charge >= 1f) {
                finished = true
                won = true
                if (!resultRecorded) {
                    resultRecorded = true
                    val finalScore = (score + (remainingMs / 30L).toInt() + level * 20).coerceAtLeast(300)
                    score = finalScore
                    val s = when {
                        outOfZoneMs <= 2_500L -> 3
                        outOfZoneMs <= 6_000L -> 2
                        else -> 1
                    }
                    onResult(s, finalScore, elapsedMs)
                }
            } else if (remainingMs <= 0L) {
                finished = true
                won = false
                if (!resultRecorded) {
                    resultRecorded = true
                    onResult(0, score, elapsedMs)
                }
            }
        }
    }

    val chargePct = (charge * 100f).toInt().coerceIn(0, 100)
    val stars = when {
        !won -> 0
        outOfZoneMs <= 2_500L -> 3
        outOfZoneMs <= 6_000L -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Заряд: $chargePct% • Время: ${remainingMs / 1000}с",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AutoResizeText(
                            text = "Заряд: $chargePct%",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (insideNow) NeuroEmerald else NeuroRose
                        )
                        LinearProgressIndicator(
                            progress = { charge },
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = if (insideNow) NeuroEmerald else NeuroRose,
                            trackColor = accent.copy(alpha = 0.2f)
                        )
                    }
                    AutoResizeText(
                        text = "Ведите маркер пальцем по полю или крестовиной, удерживая его в кольце",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val arenaSide = minOf(maxWidth, maxHeight, 340.dp)
                    Canvas(
                        modifier = Modifier
                            .size(arenaSide)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF0A0F1F))
                            .border(
                                width = 2.dp,
                                color = if (insideNow) NeuroEmerald.copy(alpha = 0.7f) else NeuroRose.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .pointerInput(level, runKey, finished) {
                                if (finished) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { start ->
                                        dirX = 0f; dirY = 0f
                                        playerX = (start.x / size.width).coerceIn(0.06f, 0.94f)
                                        playerY = (start.y / size.height).coerceIn(0.06f, 0.94f)
                                    },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        playerX = (playerX + drag.x / size.width).coerceIn(0.06f, 0.94f)
                                        playerY = (playerY + drag.y / size.height).coerceIn(0.06f, 0.94f)
                                    }
                                )
                            }
                            .testTag("zone_hold_arena")
                    ) {
                        val zoneCenter = Offset(zoneX * size.width, zoneY * size.height)
                        val zoneRadPx = zoneRadiusNorm * size.minDimension
                        val zoneColor = if (insideNow) NeuroEmerald else NeuroCyan

                        // Target holding zone
                        drawCircle(
                            color = zoneColor.copy(alpha = 0.20f),
                            radius = zoneRadPx,
                            center = zoneCenter
                        )
                        drawCircle(
                            color = zoneColor,
                            radius = zoneRadPx,
                            center = zoneCenter,
                            style = Stroke(width = 4.dp.toPx())
                        )
                        drawCircle(
                            color = zoneColor.copy(alpha = 0.55f),
                            radius = 5.dp.toPx(),
                            center = zoneCenter
                        )

                        // Player marker
                        val playerCenter = Offset(playerX * size.width, playerY * size.height)
                        val markerColor = if (insideNow) Color(0xFFFBBF24) else NeuroRose
                        drawCircle(
                            color = markerColor.copy(alpha = 0.28f),
                            radius = 18.dp.toPx(),
                            center = playerCenter
                        )
                        drawCircle(
                            color = markerColor,
                            radius = 10.dp.toPx(),
                            center = playerCenter
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 4.dp.toPx(),
                            center = playerCenter
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                AlignedDPad(
                    accentColor = accent,
                    onUp = { dirX = 0f; dirY = -1f },
                    onDown = { dirX = 0f; dirY = 1f },
                    onLeft = { dirX = -1f; dirY = 0f },
                    onRight = { dirX = 1f; dirY = 0f },
                    buttonSize = 48.dp,
                    gap = 10.dp,
                    tagPrefix = "zone_hold"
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
                    message = if (won) "Зона удержана на 100%!" else "Не хватило заряда — удерживайте точнее",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
