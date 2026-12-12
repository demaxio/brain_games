package com.example.ui.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.LocalGameRestartCount
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroRose
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class ChainRound(
    val startNumber: Int,
    val operations: List<String>,
    val answer: Int,
    val options: List<Int>
)

private fun buildChainRound(level: Int, roundIdx: Int, runKey: Int): ChainRound {
    val stepsCount = when {
        level <= 13 -> 3
        level <= 26 -> 4
        level <= 54 -> 5
        else -> 6 + (level - 55) / 10
    }
    val rng = Random(level * 6101 + roundIdx * 139 + runKey * 41)
    var value = rng.nextInt(5, 16 + level / 3)
    val start = value
    val ops = mutableListOf<String>()

    repeat(stepsCount) { step ->
        val mulChance = if (level >= 55) 3 else 4
        val allowMul = level >= 10 && step > 0 && value in 2..16 && rng.nextInt(mulChance) == 0
        val allowDiv = level >= 20 && value >= 8 && listOf(2, 3, 4).any { value % it == 0 } && rng.nextInt(mulChance) == 0
        when {
            allowDiv -> {
                val divisors = listOf(2, 3, 4).filter { value % it == 0 }
                val d = divisors[rng.nextInt(divisors.size)]
                value /= d
                ops.add("÷ $d")
            }
            allowMul -> {
                val m = if (value <= 10) rng.nextInt(2, 4) else 2
                value *= m
                ops.add("× $m")
            }
            rng.nextBoolean() || value <= 6 -> {
                val add = rng.nextInt(3, 12 + level / 3)
                value += add
                ops.add("+ $add")
            }
            else -> {
                val sub = rng.nextInt(2, (value - 1).coerceIn(3, 14 + level / 4))
                value -= sub
                ops.add("− $sub")
            }
        }
    }

    val distractors = mutableSetOf<Int>()
    val offsets = listOf(-4, -3, -2, -1, 1, 2, 3, 4, 6, -6, 10, -10).shuffled(rng)
    for (off in offsets) {
        if (distractors.size >= 3) break
        val cand = value + off
        if (cand >= 0 && cand != value) distractors.add(cand)
    }
    while (distractors.size < 3) {
        distractors.add(value + distractors.size + 5)
    }
    val options = (distractors.toList() + value).shuffled(rng)
    return ChainRound(start, ops, value, options)
}

@Composable
fun MentalChainGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.MENTAL_CHAIN
    val accent = game.domain.accentColor
    val totalChains = when {
        level <= 26 -> 3
        level <= 54 -> 4
        else -> 5
    }
    val stepDelayMs = when {
        level <= 26 -> 1_500L - level * 10L
        level <= 54 -> 1_220L - (level - 26) * 10L
        else -> (920L - (level - 54) * 9L).coerceAtLeast(680L)
    }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var chainIdx by remember(level, runKey) { mutableIntStateOf(1) }
    var roundData by remember(level, runKey) { mutableStateOf(buildChainRound(level, 1, runKey)) }
    // stepIndex: 0 = start number, 1..ops.size = operation step, ops.size+1 = answer question
    var stepIndex by remember(level, runKey) { mutableIntStateOf(0) }
    var answeredCorrect by remember(level, runKey) { mutableStateOf<Boolean?>(null) }
    var correctTotal by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val questionStep = roundData.operations.size + 1

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(200L)
            elapsedMs += 200L
        }
    }

    LaunchedEffect(level, runKey, chainIdx, roundData) {
        stepIndex = 0
        answeredCorrect = null
        delay(1_350L)
        for (i in 1..roundData.operations.size) {
            stepIndex = i
            delay(stepDelayMs)
        }
        stepIndex = questionStep
    }

    fun pickOption(option: Int) {
        if (finished || stepIndex != questionStep || answeredCorrect != null) return
        val ok = option == roundData.answer
        answeredCorrect = ok
        if (ok) {
            correctTotal++
            score += 240 + level * 12
        }
    }

    LaunchedEffect(answeredCorrect) {
        val res = answeredCorrect ?: return@LaunchedEffect
        delay(850L)
        if (chainIdx >= totalChains) {
            finished = true
            if (!resultRecorded) {
                resultRecorded = true
                val finalScore = score.coerceAtLeast(120)
                score = finalScore
                val s = when {
                    correctTotal == totalChains -> 3
                    correctTotal >= totalChains - 1 -> 2
                    correctTotal >= 1 -> 1
                    else -> 0
                }
                onResult(s, finalScore, elapsedMs)
            }
        } else {
            val next = chainIdx + 1
            chainIdx = next
            roundData = buildChainRound(level, next, runKey)
        }
    }

    val won = finished && correctTotal >= (totalChains + 1) / 2
    val stars = when {
        !won -> 0
        correctTotal == totalChains -> 3
        correctTotal >= totalChains - 1 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Цепочка $chainIdx/$totalChains • Верно: $correctTotal",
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
                        progress = { ((chainIdx - 1).toFloat() / totalChains).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.2f)
                    )
                    // Step indicator dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (s in 0..roundData.operations.size) {
                            val active = s == stepIndex
                            val passed = s < stepIndex
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(if (active) 12.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            active -> accent
                                            passed -> accent.copy(alpha = 0.45f)
                                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        }
                                    )
                            )
                        }
                    }
                }

                // Center Display Card
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .border(2.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        AnimatedContent(
                            targetState = stepIndex,
                            transitionSpec = {
                                (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.88f, animationSpec = tween(180))) togetherWith
                                    fadeOut(tween(120))
                            },
                            label = "mental_chain_step"
                        ) { st ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                when {
                                    st == 0 -> {
                                        AutoResizeText(
                                            text = "Стартовое число",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = accent
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "${roundData.startNumber}",
                                            style = MaterialTheme.typography.displayLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 54.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    st in 1..roundData.operations.size -> {
                                        AutoResizeText(
                                            text = "Шаг $st из ${roundData.operations.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = roundData.operations[st - 1],
                                            style = MaterialTheme.typography.displayLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 52.sp
                                            ),
                                            color = accent,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    else -> {
                                        val label = when (answeredCorrect) {
                                            true -> "Верно! Ответ: ${roundData.answer}"
                                            false -> "Ошибка • Ответ: ${roundData.answer}"
                                            null -> "Какой итог получился?"
                                        }
                                        AutoResizeText(
                                            text = label,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = when (answeredCorrect) {
                                                true -> NeuroEmerald
                                                false -> NeuroRose
                                                null -> MaterialTheme.colorScheme.onSurface
                                            },
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Answer choices
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isQuestion = stepIndex == questionStep
                    val pairs = roundData.options.chunked(2)
                    pairs.forEach { rowOpts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowOpts.forEach { opt ->
                                val bg = when {
                                    answeredCorrect != null && opt == roundData.answer -> NeuroEmerald
                                    answeredCorrect == false && opt != roundData.answer -> MaterialTheme.colorScheme.surfaceVariant
                                    isQuestion -> accent
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                }
                                Button(
                                    onClick = { pickOption(opt) },
                                    enabled = isQuestion && answeredCorrect == null && !finished,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .testTag("chain_opt_$opt"),
                                    colors = ButtonDefaults.buttonColors(containerColor = bg),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = CompactButtonPadding
                                ) {
                                    Text(
                                        text = if (isQuestion) "$opt" else "•••",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        softWrap = false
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
                    message = "Решено цепочек: $correctTotal из $totalChains",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
