package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.domain.model.BlitzDailyLeaderboardRow
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.formatDuration
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeuroAmber
import com.example.ui.theme.NeuroCyan
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroIndigo
import com.example.ui.theme.NeuroRose
import com.example.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlin.random.Random

private sealed interface BlitzChallenge {
    val categoryLabel: String
    val timeLimitMs: Long

    data class OptionsPrompt(
        override val categoryLabel: String,
        override val timeLimitMs: Long,
        val prompt: String,
        val promptColor: Color? = null,
        val options: List<Pair<String, Color?>>,
        val correctIndex: Int
    ) : BlitzChallenge

    data class OddTileGrid(
        override val categoryLabel: String,
        override val timeLimitMs: Long,
        val prompt: String,
        val gridSize: Int,
        val items: List<String>,
        val oddIndex: Int
    ) : BlitzChallenge
}

private fun buildBlitzChallenge(round: Int, runKey: Int): BlitzChallenge {
    val rng = Random(round * 3137 + runKey * 911 + System.nanoTime().toInt() and 0xFFFF)
    val baseLimit = (9_600L - round * 230L).coerceAtLeast(4_200L)
    val kind = (round + rng.nextInt(5)) % 5

    return when (kind) {
        0 -> { // Quick arithmetic
            val maxVal = (12 + round * 2).coerceAtMost(65)
            val useMul = round >= 4 && rng.nextInt(3) == 0
            val a: Int
            val b: Int
            val op: String
            val ans: Int
            if (useMul) {
                a = rng.nextInt(3, 13)
                b = rng.nextInt(2, 10)
                op = "×"
                ans = a * b
            } else if (rng.nextBoolean()) {
                a = rng.nextInt(4, maxVal)
                b = rng.nextInt(4, maxVal)
                op = "+"
                ans = a + b
            } else {
                a = rng.nextInt(14, maxVal + 14)
                b = rng.nextInt(3, a)
                op = "−"
                ans = a - b
            }
            val wrongs = mutableSetOf<Int>()
            val offsets = listOf(-4, -3, -2, -1, 1, 2, 3, 4, 10, -10).shuffled(rng)
            for (d in offsets) {
                if (wrongs.size >= 3) break
                if (ans + d >= 0) wrongs.add(ans + d)
            }
            while (wrongs.size < 3) wrongs.add(ans + wrongs.size + 5)
            val all = (wrongs.toList() + ans).shuffled(rng)
            BlitzChallenge.OptionsPrompt(
                categoryLabel = "Быстрый счёт",
                timeLimitMs = baseLimit,
                prompt = "$a $op $b = ?",
                options = all.map { "$it" to null },
                correctIndex = all.indexOf(ans)
            )
        }

        1 -> { // Stroop color ink trap
            val colors = listOf(
                "СИНИЙ" to NeuroCyan,
                "КРАСНЫЙ" to NeuroRose,
                "ЗЕЛЁНЫЙ" to NeuroEmerald,
                "ЖЁЛТЫЙ" to NeuroAmber
            )
            val wordIdx = rng.nextInt(colors.size)
            val inkIdx = rng.nextInt(colors.size)
            val inkName = colors[inkIdx].first
            val opts = colors.shuffled(rng)
            BlitzChallenge.OptionsPrompt(
                categoryLabel = "Ловушка цвета • Цвет текста?",
                timeLimitMs = baseLimit,
                prompt = colors[wordIdx].first,
                promptColor = colors[inkIdx].second,
                options = opts.map { it.first to it.second },
                correctIndex = opts.indexOfFirst { it.first == inkName }
            )
        }

        2 -> { // Comparison < = >
            val a1 = rng.nextInt(5, 18 + round)
            val a2 = rng.nextInt(4, 18 + round)
            val left = a1 + a2
            val delta = listOf(-3, -2, -1, 0, 1, 2, 3)[rng.nextInt(7)]
            val right = (left + delta).coerceAtLeast(3)
            val b1 = rng.nextInt(2, right - 1)
            val b2 = right - b1
            val ansSymbol = when {
                left < right -> "<"
                left > right -> ">"
                else -> "="
            }
            val signs = listOf("<", "=", ">")
            BlitzChallenge.OptionsPrompt(
                categoryLabel = "Что больше?",
                timeLimitMs = baseLimit,
                prompt = "$a1 + $a2   ?   $b1 + $b2",
                options = signs.map { it to null },
                correctIndex = signs.indexOf(ansSymbol)
            )
        }

        3 -> { // Sequence next number
            val start = rng.nextInt(2, 15)
            val step = rng.nextInt(2, 6 + round / 3)
            val seq = listOf(start, start + step, start + step * 2, start + step * 3)
            val ans = start + step * 4
            val wrongs = mutableSetOf<Int>()
            listOf(-step, -2, -1, 1, 2, step, step + 2).shuffled(rng).forEach { off ->
                if (wrongs.size < 3 && ans + off != ans && ans + off > 0) wrongs.add(ans + off)
            }
            while (wrongs.size < 3) wrongs.add(ans + wrongs.size + 3)
            val all = (wrongs.toList() + ans).shuffled(rng)
            BlitzChallenge.OptionsPrompt(
                categoryLabel = "Продолжи ряд",
                timeLimitMs = baseLimit,
                prompt = "${seq.joinToString(" • ")} • ?",
                options = all.map { "$it" to null },
                correctIndex = all.indexOf(ans)
            )
        }

        else -> { // Odd symbol out grid
            val gridSize = if (round <= 6) 3 else 4
            val pairs = listOf(
                "◆" to "◈",
                "●" to "◎",
                "▲" to "△",
                "★" to "☆",
                "■" to "□",
                "8" to "B",
                "6" to "9",
                "М" to "Н"
            )
            val (common, odd) = pairs[rng.nextInt(pairs.size)]
            val total = gridSize * gridSize
            val oddIdx = rng.nextInt(total)
            val items = List(total) { i -> if (i == oddIdx) odd else common }
            BlitzChallenge.OddTileGrid(
                categoryLabel = "Зоркий глаз",
                timeLimitMs = baseLimit,
                prompt = "Найдите лишний символ!",
                gridSize = gridSize,
                items = items,
                oddIndex = oddIdx
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlitzSurvivalScreen(
    leaderboard: List<BlitzDailyLeaderboardRow>,
    onBack: () -> Unit,
    onBlitzFinished: (score: Int, roundsSurvived: Int, bestCombo: Int, durationMs: Long) -> Unit
) {
    BackHandler(onBack = onBack)

    var runKey by remember { mutableIntStateOf(0) }
    var round by remember(runKey) { mutableIntStateOf(1) }
    var lives by remember(runKey) { mutableIntStateOf(3) }
    var combo by remember(runKey) { mutableIntStateOf(0) }
    var bestCombo by remember(runKey) { mutableIntStateOf(0) }
    var roundsSurvived by remember(runKey) { mutableIntStateOf(0) }
    var score by remember(runKey) { mutableIntStateOf(0) }
    var totalElapsedMs by remember(runKey) { mutableLongStateOf(0L) }
    var challenge by remember(runKey, round) { mutableStateOf(buildBlitzChallenge(round, runKey)) }
    var roundRemainingMs by remember(runKey, round) { mutableLongStateOf(challenge.timeLimitMs) }
    var feedbackGood by remember(runKey) { mutableStateOf<Boolean?>(null) }
    var gameOver by remember(runKey) { mutableStateOf(false) }
    var resultSaved by remember(runKey) { mutableStateOf(false) }

    val previousBest = remember(leaderboard) { leaderboard.maxOfOrNull { it.bestScore } ?: 0 }

    fun finishBlitzRun() {
        gameOver = true
        if (!resultSaved) {
            resultSaved = true
            onBlitzFinished(score, roundsSurvived, bestCombo, totalElapsedMs)
        }
    }

    fun handleAnswer(correct: Boolean) {
        if (gameOver) return
        if (correct) {
            combo++
            if (combo > bestCombo) bestCombo = combo
            roundsSurvived++
            val speedBonus = (roundRemainingMs / 100L).toInt()
            score += 100 + round * 15 + combo * 25 + speedBonus
            feedbackGood = true
            round++
        } else {
            combo = 0
            lives = (lives - 1).coerceAtLeast(0)
            feedbackGood = false
            if (lives <= 0) {
                finishBlitzRun()
            } else {
                round++
            }
        }
    }

    LaunchedEffect(runKey, round, gameOver) {
        if (gameOver) return@LaunchedEffect
        val tick = 50L
        while (!gameOver && roundRemainingMs > 0L) {
            delay(tick)
            totalElapsedMs += tick
            roundRemainingMs = (roundRemainingMs - tick).coerceAtLeast(0L)
        }
        if (!gameOver && roundRemainingMs <= 0L) {
            handleAnswer(false)
        }
    }

    LaunchedEffect(feedbackGood) {
        if (feedbackGood != null) {
            delay(260L)
            feedbackGood = null
        }
    }

    val flashColor = when (feedbackGood) {
        true -> NeuroEmerald
        false -> NeuroRose
        null -> NeuroAmber
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("blitz_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                title = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = NeuroAmber, modifier = Modifier.size(18.dp))
                            AutoResizeText(
                                text = "Блиц-выживание",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                color = NeuroAmber.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Р.$round",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = NeuroAmber,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Счёт: $score",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "Серия: ×$combo",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = NeuroAmber,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                },
                actions = {
                    Row(
                        modifier = Modifier.padding(end = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..3) {
                            Icon(
                                imageVector = if (i <= lives) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                tint = if (i <= lives) NeuroRose else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { runKey++ },
                        modifier = Modifier.testTag("blitz_restart_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Заново")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { (roundRemainingMs.toFloat() / challenge.timeLimitMs).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = if (roundRemainingMs < 2_200L) NeuroRose else flashColor,
                        trackColor = NeuroAmber.copy(alpha = 0.2f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AutoResizeText(
                            text = challenge.categoryLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = flashColor,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "${"%.1f".format(roundRemainingMs / 1000f)}с",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (roundRemainingMs < 2_200L) NeuroRose else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                AnimatedContent(
                    targetState = round,
                    transitionSpec = {
                        fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(90))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    label = "blitz_round_anim"
                ) { _ ->
                    when (val c = challenge) {
                        is BlitzChallenge.OptionsPrompt -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(26.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .border(2.dp, flashColor.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(16.dp)
                                    ) {
                                        AutoResizeText(
                                            text = c.prompt,
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 38.sp
                                            ),
                                            color = c.promptColor ?: MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                if (c.options.size == 3) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        c.options.forEachIndexed { idx, (label, color) ->
                                            Button(
                                                onClick = { handleAnswer(idx == c.correctIndex) },
                                                enabled = !gameOver,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(62.dp)
                                                    .testTag("blitz_opt_$idx"),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = color ?: NeuroIndigo
                                                ),
                                                shape = RoundedCornerShape(16.dp),
                                                contentPadding = CompactButtonPadding
                                            ) {
                                                AutoResizeText(
                                                    text = label,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        c.options.chunked(2).forEachIndexed { rIdx, pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                pair.forEachIndexed { cIdx, (label, color) ->
                                                    val optIdx = rIdx * 2 + cIdx
                                                    Button(
                                                        onClick = { handleAnswer(optIdx == c.correctIndex) },
                                                        enabled = !gameOver,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(60.dp)
                                                            .testTag("blitz_opt_$optIdx"),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = color ?: NeuroAmber
                                                        ),
                                                        shape = RoundedCornerShape(16.dp),
                                                        contentPadding = CompactButtonPadding
                                                    ) {
                                                        AutoResizeText(
                                                            text = label,
                                                            style = MaterialTheme.typography.titleMedium.copy(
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
                            }
                        }

                        is BlitzChallenge.OddTileGrid -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AutoResizeText(
                                    text = c.prompt,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .border(1.5.dp, flashColor.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        for (r in 0 until c.gridSize) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                for (col in 0 until c.gridSize) {
                                                    val idx = r * c.gridSize + col
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxSize()
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                                            .clickable(enabled = !gameOver) {
                                                                handleAnswer(idx == c.oddIndex)
                                                            }
                                                            .testTag("blitz_tile_$idx"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = c.items[idx],
                                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AutoResizeText(
                    text = if (previousBest > 0) "Ваш рекорд блица: $previousBest • Пройдено: $roundsSurvived" else "Выживайте как можно дольше без потерь жизней",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            if (gameOver) {
                val isNewRecord = score > previousBest && score > 0
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .border(1.5.dp, NeuroAmber.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = if (isNewRecord) StarGold else NeuroAmber,
                                modifier = Modifier.size(44.dp)
                            )
                            AutoResizeText(
                                text = if (isNewRecord) "Новый рекорд блица!" else "Блиц завершён",
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (isNewRecord) StarGold else MaterialTheme.colorScheme.onSurface
                            )

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("СЧЁТ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("$score", style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("РАУНДЫ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("$roundsSurvived", style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("СЕРИЯ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("×$bestCombo", style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily))
                                    }
                                }
                            }

                            AutoResizeText(
                                text = "Результат записан в таблицу рекордов по дням участия (время: ${formatDuration(totalElapsedMs)}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("blitz_gameover_home"),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = CompactButtonPadding
                                ) {
                                    AutoResizeText("На главную")
                                }
                                Button(
                                    onClick = { runKey++ },
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(48.dp)
                                        .testTag("blitz_gameover_retry"),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeuroAmber),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = CompactButtonPadding
                                ) {
                                    AutoResizeText("Играть снова")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
