package com.example.ui.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.ui.theme.NeuroAmber
import com.example.ui.theme.NeuroCyan
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroRose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private data class SortRule(
    val title: String,
    val leftLabel: String,
    val rightLabel: String,
    val leftColor: Color,
    val rightColor: Color,
    val belongsLeft: (SortCardItem) -> Boolean
)

private data class SortCardItem(
    val number: Int,
    val isCoolColor: Boolean,
    val shapeIcon: ImageVector
)

private val SORT_RULES = listOf(
    SortRule(
        title = "Чётность числа",
        leftLabel = "Чётные",
        rightLabel = "Нечётные",
        leftColor = NeuroCyan,
        rightColor = NeuroAmber,
        belongsLeft = { it.number % 2 == 0 }
    ),
    SortRule(
        title = "Порог 50",
        leftLabel = "< 50",
        rightLabel = "≥ 50",
        leftColor = NeuroEmerald,
        rightColor = NeuroRose,
        belongsLeft = { it.number < 50 }
    ),
    SortRule(
        title = "Цвет карточки",
        leftLabel = "Синий / Зелён.",
        rightLabel = "Красн. / Жёлт.",
        leftColor = NeuroCyan,
        rightColor = NeuroRose,
        belongsLeft = { it.isCoolColor }
    )
)

private fun generateSortDeck(level: Int, totalCards: Int, runKey: Int): List<Pair<SortCardItem, SortRule>> {
    val rng = Random(level * 4813 + runKey * 73)
    val icons = listOf(Icons.Filled.Star, Icons.Filled.Circle, Icons.Filled.Hexagon)
    val switchEvery = when {
        level <= 13 -> totalCards + 1
        level <= 26 -> 8
        level <= 54 -> 5
        else -> 3
    }
    var ruleIdx = level % SORT_RULES.size
    return List(totalCards) { idx ->
        if (idx > 0 && idx % switchEvery == 0) {
            ruleIdx = (ruleIdx + 1 + rng.nextInt(SORT_RULES.size - 1)) % SORT_RULES.size
        }
        val num = rng.nextInt(1, 99)
        val cool = rng.nextBoolean()
        val icon = icons[rng.nextInt(icons.size)]
        SortCardItem(num, cool, icon) to SORT_RULES[ruleIdx]
    }
}

@Composable
fun SorterGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.SORTER
    val accent = game.domain.accentColor
    val totalCards = when {
        level <= 26 -> 12 + level / 6
        level <= 54 -> 16 + (level - 26) / 6
        else -> 22 + (level - 54) / 6
    }
    val timeLimitMs = when {
        level <= 26 -> 34_000L - level * 140L
        level <= 54 -> 30_000L - (level - 26) * 180L
        else -> (25_000L - (level - 54) * 150L).coerceAtLeast(21_000L)
    }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    val deck = remember(level, runKey) { generateSortDeck(level, totalCards, runKey) }
    var index by remember(level, runKey) { mutableIntStateOf(0) }
    var correctCount by remember(level, runKey) { mutableIntStateOf(0) }
    var combo by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var remainingMs by remember(level, runKey) { mutableLongStateOf(timeLimitMs) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var flashState by remember(level, runKey) { mutableStateOf<Boolean?>(null) } // true=ok, false=err
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val dragOffsetX = remember(level, runKey, index) { Animatable(0f) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished && remainingMs > 0L) {
            delay(100L)
            remainingMs = (remainingMs - 100L).coerceAtLeast(0L)
            elapsedMs += 100L
        }
        if (!finished && remainingMs <= 0L) {
            finished = true
            if (!resultRecorded) {
                resultRecorded = true
                onResult(0, score, elapsedMs)
            }
        }
    }

    LaunchedEffect(flashState) {
        if (flashState != null) {
            delay(240L)
            flashState = null
        }
    }

    fun submitChoice(choseLeft: Boolean) {
        if (finished || index >= deck.size) return
        val (card, rule) = deck[index]
        val isCorrect = (choseLeft == rule.belongsLeft(card))
        if (isCorrect) {
            combo++
            correctCount++
            score += 70 + combo * 15
            flashState = true
        } else {
            combo = 0
            score = (score - 35).coerceAtLeast(0)
            flashState = false
        }

        if (index + 1 >= deck.size) {
            finished = true
            if (!resultRecorded) {
                resultRecorded = true
                val ratio = correctCount.toFloat() / totalCards
                val finalScore = if (ratio >= 0.6f) {
                    score + (remainingMs / 60L).toInt() + level * 15
                } else score
                score = finalScore
                val s = when {
                    ratio >= 0.94f && remainingMs >= 6_000L -> 3
                    ratio >= 0.78f -> 2
                    ratio >= 0.6f -> 1
                    else -> 0
                }
                onResult(s, finalScore, elapsedMs)
            }
        } else {
            index++
        }
    }

    val currentPair = deck.getOrNull(index) ?: deck.last()
    val currentCard = currentPair.first
    val currentRule = currentPair.second
    val ratio = correctCount.toFloat() / totalCards
    val won = finished && remainingMs > 0L && ratio >= 0.6f
    val stars = when {
        !won -> 0
        ratio >= 0.94f && remainingMs >= 6_000L -> 3
        ratio >= 0.78f -> 2
        else -> 1
    }

    val cardToneColor by animateColorAsState(
        targetValue = when (flashState) {
            true -> NeuroEmerald
            false -> NeuroRose
            null -> if (currentCard.isCoolColor) NeuroCyan else NeuroRose
        },
        animationSpec = tween(160),
        label = "sorter_card_tone"
    )

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Карта ${index.coerceAtMost(totalCards)}/$totalCards • Серия ×$combo",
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
                        progress = { (remainingMs.toFloat() / timeLimitMs).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (remainingMs < 6_000L) NeuroRose else accent,
                        trackColor = accent.copy(alpha = 0.2f)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AutoResizeText(
                                text = "Правило: ${currentRule.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Swipeable Card Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = index,
                        transitionSpec = {
                            fadeIn(tween(140, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(90))
                        },
                        label = "sort_card_transition"
                    ) { _ ->
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(width = 210.dp, height = 220.dp)
                                .graphicsLayer {
                                    translationX = dragOffsetX.value
                                    rotationZ = (dragOffsetX.value / 18f).coerceIn(-14f, 14f)
                                }
                                .border(2.5.dp, cardToneColor, RoundedCornerShape(26.dp))
                                .pointerInput(level, runKey, index, finished) {
                                    if (finished) return@pointerInput
                                    detectHorizontalDragGestures(
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            scope.launch {
                                                dragOffsetX.snapTo((dragOffsetX.value + dragAmount).coerceIn(-220f, 220f))
                                            }
                                        },
                                        onDragEnd = {
                                            val x = dragOffsetX.value
                                            scope.launch {
                                                if (x <= -75f) {
                                                    submitChoice(true)
                                                } else if (x >= 75f) {
                                                    submitChoice(false)
                                                }
                                                dragOffsetX.animateTo(0f, tween(160))
                                            }
                                        },
                                        onDragCancel = {
                                            scope.launch { dragOffsetX.animateTo(0f, tween(160)) }
                                        }
                                    )
                                }
                                .testTag("sorter_active_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(cardToneColor.copy(alpha = 0.14f))
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = currentCard.shapeIcon,
                                    contentDescription = null,
                                    tint = cardToneColor,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "${currentCard.number}",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 48.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(Modifier.height(6.dp))
                                AutoResizeText(
                                    text = "Свайпните или нажмите",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Left / Right Sorting Bins
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { submitChoice(true) },
                        enabled = !finished,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .testTag("sorter_left_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = currentRule.leftColor),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText(currentRule.leftLabel, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { submitChoice(false) },
                        enabled = !finished,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .testTag("sorter_right_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = currentRule.rightColor),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        AutoResizeText(currentRule.rightLabel, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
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
                    message = if (won) "Верно: $correctCount из $totalCards" else "Время вышло или много ошибок",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
