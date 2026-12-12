package com.example.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import com.example.ui.components.LocalGameRestartCount
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

// 7. Код памяти (запомни число после вспышки и введи)
@Composable
fun NumberFlashGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.NUMBER_FLASH
    val accent = game.domain.accentColor
    val roundsTotal = when {
        level <= 26 -> 3
        level <= 54 -> 4
        else -> 5
    }
    val digitCount = when {
        level <= 13 -> 3
        level <= 26 -> 4
        level <= 40 -> 5
        level <= 54 -> 6
        level <= 67 -> 7
        else -> 8 + (level - 68) / 7
    }.coerceAtMost(9)
    val showTimeMs = when {
        level <= 26 -> 1600L - level * 10L
        level <= 54 -> 1250L - (level - 26) * 10L
        else -> (920L - (level - 54) * 10L).coerceAtLeast(650L)
    }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    var targetCode by remember(level, runKey, round) {
        val rng = Random(level * 1933 + round * 43 + runKey * 17)
        mutableStateOf((1..digitCount).joinToString("") { rng.nextInt(0, 10).toString() })
    }
    var typedCode by remember(level, runKey, round) { mutableStateOf("") }
    var showing by remember(level, runKey, round) { mutableStateOf(true) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    LaunchedEffect(level, runKey, round) {
        showing = true
        delay(showTimeMs)
        showing = false
    }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(200L)
            elapsedMs += 200L
        }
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
        statusBadge = "Код ${round + 1}/$roundsTotal",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AutoResizeText(
                    text = if (showing) "Запомните код!" else "Введите запомненный код",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (showing) accent else MaterialTheme.colorScheme.onSurface
                )

                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val display = if (showing) targetCode else typedCode.padEnd(digitCount, '•')
                        AutoResizeText(
                            text = display,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 4.sp
                            ),
                            color = if (showing) accent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Numeric keypad
                val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("DEL", "0", "OK"))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { r ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            r.forEach { key ->
                                Button(
                                    onClick = {
                                        if (showing || finished) return@Button
                                        when (key) {
                                            "DEL" -> if (typedCode.isNotEmpty()) typedCode = typedCode.dropLast(1)
                                            "OK" -> {
                                                if (typedCode == targetCode) {
                                                    score += digitCount * 45 + 60
                                                    if (round + 1 >= roundsTotal) {
                                                        finished = true
                                                        won = true
                                                        if (!resultRecorded) {
                                                            resultRecorded = true
                                                            val finalScore = (score - mistakes * 50).coerceAtLeast(200)
                                                            score = finalScore
                                                            val s = when (mistakes) {
                                                                0 -> 3
                                                                1 -> 2
                                                                else -> 1
                                                            }
                                                            onResult(s, finalScore, elapsedMs)
                                                        }
                                                    } else round++
                                                } else {
                                                    mistakes++
                                                    typedCode = ""
                                                    if (mistakes >= 3) {
                                                        finished = true
                                                        won = false
                                                        if (!resultRecorded) {
                                                            resultRecorded = true
                                                            onResult(0, score, elapsedMs)
                                                        }
                                                    } else {
                                                        runKey++
                                                    }
                                                }
                                            }
                                            else -> if (typedCode.length < digitCount) typedCode += key
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(54.dp).testTag("numflash_key_$key"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (key == "OK") accent else MaterialTheme.colorScheme.surface,
                                        contentColor = if (key == "OK") Color.White else MaterialTheme.colorScheme.onSurface
                                    ),
                                    contentPadding = CompactButtonPadding
                                ) {
                                    if (key == "DEL") {
                                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Удалить", modifier = Modifier.size(20.dp))
                                    } else {
                                        AutoResizeText(
                                            text = key,
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                    }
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
                    message = if (won) "Коды введены безошибочно!" else "Слишком много ошибок",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}

// 8. Матрица узора
@Composable
fun GridMemoryGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.GRID_MEMORY
    val accent = game.domain.accentColor
    val gridSize = when {
        level <= 26 -> 3
        level <= 54 -> 4
        else -> 5
    }
    val cellGoal = when {
        level <= 26 -> 3 + level / 13
        level <= 54 -> 5 + (level - 27) / 9
        else -> (8 + (level - 55) / 8).coerceAtMost(11)
    }
    val roundsTotal = when {
        level <= 26 -> 2
        level <= 54 -> 3
        else -> 4
    }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    val pattern = remember(level, runKey, round) {
        val rng = Random(level * 2311 + round * 53 + runKey * 11)
        (0 until gridSize * gridSize).shuffled(rng).take(cellGoal).toSet()
    }
    var showing by remember(level, runKey, round) { mutableStateOf(true) }
    var picked by remember(level, runKey, round) { mutableStateOf(emptySet<Int>()) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    LaunchedEffect(level, runKey, round) {
        showing = true
        val flashMs = when {
            level <= 26 -> 1500L - level * 8L
            level <= 54 -> 1200L - (level - 26) * 8L
            else -> (920L - (level - 54) * 7L).coerceAtLeast(720L)
        }
        delay(flashMs)
        showing = false
    }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(200L)
            elapsedMs += 200L
        }
    }

    val stars = when {
        !won -> 0
        mistakes == 0 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Узор ${round + 1}/$roundsTotal",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AutoResizeText(
                    text = if (showing) "Запомните подсвеченные клетки" else "Отметьте ${pattern.size - picked.size} клеток",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (showing) accent else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(20.dp))

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val dim = minOf(maxWidth, maxHeight, 370.dp)
                    Column(modifier = Modifier.size(dim), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (r in 0 until gridSize) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (c in 0 until gridSize) {
                                    val idx = r * gridSize + c
                                    val isActive = if (showing) idx in pattern else idx in picked
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isActive) accent else MaterialTheme.colorScheme.surface)
                                            .border(
                                                1.dp,
                                                if (isActive) Color.White else accent.copy(alpha = 0.35f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable(enabled = !showing && !finished && idx !in picked) {
                                                if (idx in pattern) {
                                                    val next = picked + idx
                                                    picked = next
                                                    score += 75 + level * 3
                                                    if (next == pattern) {
                                                        if (round + 1 >= roundsTotal) {
                                                            finished = true
                                                            won = true
                                                            if (!resultRecorded) {
                                                                resultRecorded = true
                                                                val finalScore = (score - mistakes * 40).coerceAtLeast(200)
                                                                score = finalScore
                                                                val s = when {
                                                                    mistakes == 0 -> 3
                                                                    mistakes <= 2 -> 2
                                                                    else -> 1
                                                                }
                                                                onResult(s, finalScore, elapsedMs)
                                                            }
                                                        } else round++
                                                    }
                                                } else {
                                                    mistakes++
                                                    if (mistakes >= 4) {
                                                        finished = true
                                                        won = false
                                                        if (!resultRecorded) {
                                                            resultRecorded = true
                                                            onResult(0, score, elapsedMs)
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("gridmem_cell_$idx")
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
                    message = if (won) "Отличная зрительная память! Ошибок: $mistakes" else "Превышен лимит ошибок",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}

// 9. Что пропало?
private val MEM_SYMBOLS = listOf(
    Icons.Filled.Star to Color(0xFFFBBF24),
    Icons.Filled.Favorite to Color(0xFFF43F5E),
    Icons.Filled.Bolt to Color(0xFFF59E0B),
    Icons.Filled.Eco to Color(0xFF10B981),
    Icons.Filled.AcUnit to Color(0xFF38BDF8),
    Icons.Filled.Diamond to Color(0xFFA855F7),
    Icons.Filled.Hexagon to Color(0xFF06B6D4),
    Icons.Filled.WbSunny to Color(0xFFFB923C),
    Icons.Filled.NightsStay to Color(0xFF818CF8)
)

@Composable
fun MissingItemGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.MISSING_ITEM
    val accent = game.domain.accentColor
    val totalRounds = (4 + level / 18).coerceAtMost(8)
    val itemCount = (4 + level / 16).coerceAtMost(8)

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    var showingAll by remember(level, runKey, round) { mutableStateOf(true) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val (fullList, missingOne, answerChoices) = remember(level, runKey, round) {
        val rng = Random(level * 3347 + round * 67 + runKey * 13)
        val picked = MEM_SYMBOLS.shuffled(rng).take(itemCount)
        val missing = picked[0]
        val choices = (listOf(missing) + picked.drop(1).take(3)).shuffled(rng)
        Triple(picked.shuffled(rng), missing, choices)
    }

    LaunchedEffect(level, runKey, round) {
        showingAll = true
        delay((2000L - level * 11L).coerceAtLeast(1000L))
        showingAll = false
    }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(200L)
            elapsedMs += 200L
        }
    }

    val won = finished
    val stars = when {
        !won -> 0
        mistakes == 0 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Этап ${round + 1}/$totalRounds",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AutoResizeText(
                    text = if (showingAll) "Запомните все символы" else "Какой символ пропал?",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (showingAll) accent else MaterialTheme.colorScheme.onSurface
                )

                val visible = if (showingAll) fullList else fullList.filter { it != missingOne }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        visible.chunked(4).forEach { rowIcons ->
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                rowIcons.forEach { (ico, col) ->
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(col.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(ico, contentDescription = null, tint = col, modifier = Modifier.size(32.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (!showingAll) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        answerChoices.forEachIndexed { idx, (ico, col) ->
                            Surface(
                                onClick = {
                                    if (finished) return@Surface
                                    if (ico == missingOne.first) {
                                        score += 120 + level * 5
                                        if (round + 1 >= totalRounds) {
                                            finished = true
                                            if (!resultRecorded) {
                                                resultRecorded = true
                                                val finalScore = (score - mistakes * 40).coerceAtLeast(200)
                                                score = finalScore
                                                val s = when {
                                                    mistakes == 0 -> 3
                                                    mistakes <= 2 -> 2
                                                    else -> 1
                                                }
                                                onResult(s, finalScore, elapsedMs)
                                            }
                                        } else round++
                                    } else {
                                        mistakes++
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp)
                                    .border(1.dp, col.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                    .testTag("missing_opt_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(ico, contentDescription = null, tint = col, modifier = Modifier.size(36.dp))
                                }
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(74.dp))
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
                    message = "Все пропавшие символы найдены! Ошибок: $mistakes",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
