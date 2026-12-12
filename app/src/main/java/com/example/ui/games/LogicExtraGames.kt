package com.example.ui.games

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import kotlinx.coroutines.delay
import kotlin.random.Random

// 1. Весы логики
@Composable
fun LogicScalesGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.LOGIC_SCALES
    val accent = game.domain.accentColor
    val totalRounds = when {
        level <= 26 -> 6 + level / 12
        level <= 54 -> 8 + (level - 26) / 9
        else -> 11 + (level - 54) / 12
    }
    val timeLimitMs = when {
        level <= 26 -> 36_000L - level * 140L
        level <= 54 -> 30_000L - (level - 26) * 160L
        else -> (24_000L - (level - 54) * 160L).coerceAtLeast(19_000L)
    }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var won by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val (leftLabel, rightLabel, correctRel) = remember(level, runKey, round) {
        val rng = Random(level * 919 + round * 37 + runKey * 13)
        fun makeExpr(tierOverride: Int = level): Pair<String, Int> {
            return when {
                tierOverride <= 26 -> {
                    val a = rng.nextInt(3, 18 + level / 2)
                    val b = rng.nextInt(2, 15 + level / 2)
                    if (rng.nextBoolean()) "$a + $b" to (a + b)
                    else {
                        val hi = maxOf(a, b) + 3
                        val lo = minOf(a, b)
                        "$hi − $lo" to (hi - lo)
                    }
                }
                tierOverride <= 54 -> {
                    val a = rng.nextInt(2, 10)
                    val b = rng.nextInt(2, 9)
                    val c = rng.nextInt(1, 14)
                    if (rng.nextBoolean()) "$a × $b + $c" to (a * b + c)
                    else "$a × $b" to (a * b)
                }
                else -> {
                    val a = rng.nextInt(4, 13)
                    val b = rng.nextInt(3, 12)
                    val c = rng.nextInt(2, 18)
                    if (rng.nextBoolean()) "$a × $b + $c" to (a * b + c)
                    else "$a × $b − $c" to (a * b - c)
                }
            }
        }
        val (lStr, lVal) = makeExpr()
        val (rStr, rVal) = if (rng.nextFloat() < 0.25f) {
            if (level >= 55) {
                val c = rng.nextInt(2, 12)
                val target = lVal - c
                val a = rng.nextInt(2, 10)
                val b = target / a
                val rem = lVal - a * b
                if (rem >= 0) "$a × $b + $rem" to lVal else "$a × $b − ${-rem}" to lVal
            } else {
                val a = lVal / 2
                val b = lVal - a
                "$a + $b" to lVal
            }
        } else {
            val cand = makeExpr()
            if (level >= 55 && kotlin.math.abs(cand.second - lVal) > 6) {
                val nudge = rng.nextInt(-3, 4)
                val target = (lVal + nudge).coerceAtLeast(6)
                val a = rng.nextInt(3, 10)
                val b = (target / a).coerceAtLeast(2)
                val rem = target - a * b
                if (rem >= 0) "$a × $b + $rem" to target else "$a × $b − ${-rem}" to target
            } else cand
        }
        val rel = when {
            lVal > rVal -> ">"
            lVal < rVal -> "<"
            else -> "="
        }
        Triple(lStr, rStr, rel)
    }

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
        statusBadge = "Раунд ${round + 1}/$totalRounds",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LinearProgressIndicator(
                    progress = { ((timeLimitMs - elapsedMs).toFloat() / timeLimitMs).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.2f)
                )

                AutoResizeText(
                    text = "Какая чаша весов перевесит?",
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AutoResizeText(
                                text = leftLabel,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                    Text(
                        text = "?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = accent
                    )
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AutoResizeText(
                                text = rightLabel,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf(">", "=", "<").forEach { sign ->
                        Button(
                            onClick = {
                                if (finished) return@Button
                                if (sign == correctRel) {
                                    score += 100 + level * 4
                                    if (round + 1 >= totalRounds) {
                                        finished = true
                                        won = true
                                        if (!resultRecorded) {
                                            resultRecorded = true
                                            val bonus = ((timeLimitMs - elapsedMs) / 40L).toInt().coerceAtLeast(0)
                                            val finalScore = (score + bonus - mistakes * 40).coerceAtLeast(200)
                                            score = finalScore
                                            val s = when {
                                                mistakes == 0 && elapsedMs < timeLimitMs * 0.7 -> 3
                                                mistakes <= 2 -> 2
                                                else -> 1
                                            }
                                            onResult(s, finalScore, elapsedMs)
                                        }
                                    } else round++
                                } else {
                                    mistakes++
                                    elapsedMs += 1500L
                                }
                            },
                            modifier = Modifier.weight(1f).height(64.dp).testTag("scales_btn_$sign"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent)
                        ) {
                            Text(
                                text = sign,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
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
                    message = if (won) "Логика точна! Ошибок: $mistakes" else "Время вышло",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}

// 2. Числовой код
@Composable
fun NumberSequenceGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.NUMBER_SEQUENCE
    val accent = game.domain.accentColor
    val totalRounds = when {
        level <= 26 -> 5 + level / 14
        level <= 54 -> 7 + (level - 26) / 14
        else -> 9 + (level - 54) / 14
    }

    val restartSeed = LocalGameRestartCount.current
    var runKey by remember(level, restartSeed) { mutableIntStateOf(restartSeed) }
    var round by remember(level, runKey) { mutableIntStateOf(0) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var mistakes by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val (seqDisplay, answer, options) = remember(level, runKey, round) {
        val rng = Random(level * 1423 + round * 61 + runKey * 17)
        val len = if (level <= 54) 5 else 6
        val seq = when {
            level <= 26 -> {
                val start = rng.nextInt(1, 15 + level / 2)
                val step = rng.nextInt(2, 6 + level / 6)
                List(len) { start + it * step }
            }
            level <= 54 -> when ((level + round) % 3) {
                0 -> {
                    val start = rng.nextInt(2, 14)
                    var cur = start
                    val baseStep = rng.nextInt(2, 5)
                    List(len) { idx -> if (idx == 0) cur else { cur += baseStep * idx; cur } }
                }
                1 -> {
                    val a = rng.nextInt(2, 7)
                    val b = rng.nextInt(3, 9)
                    val list = mutableListOf(a, b)
                    while (list.size < len) list.add(list[list.size - 1] + list[list.size - 2])
                    list
                }
                else -> {
                    val base = rng.nextInt(2, 6)
                    val list = mutableListOf(base)
                    while (list.size < len) list.add(list.last() * 2 + 1)
                    list
                }
            }
            else -> when ((level + round) % 3) {
                0 -> {
                    // Alternating dual-step progression
                    var cur = rng.nextInt(3, 15)
                    val s1 = rng.nextInt(3, 9)
                    val s2 = rng.nextInt(6, 14)
                    List(len) { idx ->
                        if (idx == 0) cur else {
                            cur += if (idx % 2 == 1) s1 else s2
                            cur
                        }
                    }
                }
                1 -> {
                    val a = rng.nextInt(2, 9)
                    val b = rng.nextInt(4, 12)
                    val list = mutableListOf(a, b)
                    while (list.size < len) list.add(list[list.size - 1] + list[list.size - 2] + 1)
                    list
                }
                else -> {
                    val base = rng.nextInt(2, 5)
                    val list = mutableListOf(base)
                    while (list.size < len) list.add(list.last() * 3 - 1)
                    list
                }
            }
        }
        val missingIdx = if (level <= 26) len - 1 else rng.nextInt(1, len)
        val ans = seq[missingIdx]
        val display = seq.mapIndexed { idx, v -> if (idx == missingIdx) "?" else "$v" }.joinToString("  •  ")
        val wrong = mutableSetOf<Int>()
        val spreads = if (level >= 55) listOf(-4, -3, -2, -1, 1, 2, 3, 4) else listOf(-6, -4, -2, -1, 1, 2, 4, 6, 8)
        while (wrong.size < 3) {
            val cand = ans + spreads[rng.nextInt(spreads.size)]
            if (cand != ans && cand > 0) wrong.add(cand)
        }
        Triple(display, ans, (wrong.toList() + ans).shuffled(rng))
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
        statusBadge = "Ряд ${round + 1}/$totalRounds",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AutoResizeText("Найдите пропущенное число", style = MaterialTheme.typography.titleMedium)

                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 42.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AutoResizeText(
                            text = seqDisplay,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    options.chunked(2).forEach { rowOpts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowOpts.forEach { opt ->
                                Button(
                                    onClick = {
                                        if (finished) return@Button
                                        if (opt == answer) {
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
                                    modifier = Modifier.weight(1f).height(62.dp).testTag("numseq_opt_$opt"),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = CompactButtonPadding,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface)
                                ) {
                                    AutoResizeText(
                                        text = "$opt",
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily)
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
                    message = "Все закономерности разгаданы! Ошибок: $mistakes",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}

// 3. Энергоцепь (поворот сегментов цепи до соединения левого входа с правым выходом)
private data class PipeTile(
    val mask: Int, // bitmask: 1=Up, 2=Right, 4=Down, 8=Left
    val fixed: Boolean = false
)

private fun rotateMask(mask: Int): Int {
    var out = 0
    if ((mask and 1) != 0) out = out or 2
    if ((mask and 2) != 0) out = out or 4
    if ((mask and 4) != 0) out = out or 8
    if ((mask and 8) != 0) out = out or 1
    return out
}

private fun buildCircuitLevel(level: Int): Triple<Int, List<PipeTile>, Pair<Int, Int>> {
    val size = when {
        level <= 13 -> 3
        level <= 26 -> 4
        level <= 54 -> 5
        else -> 6
    }
    val rng = Random(level * 2713 + 7)
    // Carve guaranteed path from (0,0) to (size-1, size-1)
    val path = mutableListOf(0 to 0)
    var r = 0
    var c = 0
    while (r < size - 1 || c < size - 1) {
        if (r == size - 1) c++
        else if (c == size - 1) r++
        else if (rng.nextBoolean()) c++ else r++
        path.add(r to c)
    }
    val masks = IntArray(size * size)
    for (i in path.indices) {
        val (pr, pc) = path[i]
        var m = 0
        if (i == 0) m = m or 8 // Left input
        if (i == path.lastIndex) m = m or 2 // Right output
        if (i > 0) {
            val (prevR, prevC) = path[i - 1]
            if (prevR < pr) m = m or 1
            if (prevR > pr) m = m or 4
            if (prevC < pc) m = m or 8
            if (prevC > pc) m = m or 2
        }
        if (i < path.lastIndex) {
            val (nextR, nextC) = path[i + 1]
            if (nextR < pr) m = m or 1
            if (nextR > pr) m = m or 4
            if (nextC < pc) m = m or 8
            if (nextC > pc) m = m or 2
        }
        masks[pr * size + pc] = m
    }
    for (idx in masks.indices) {
        if (masks[idx] == 0) {
            val presets = listOf(5, 10, 3, 6, 9, 12)
            masks[idx] = presets[rng.nextInt(presets.size)]
        } else {
            val rots = rng.nextInt(1, 4)
            repeat(rots) { masks[idx] = rotateMask(masks[idx]) }
        }
    }
    return Triple(size, masks.map { PipeTile(it) }, 0 to (size * size - 1))
}

private fun isCircuitConnected(size: Int, tiles: List<PipeTile>): Set<Int> {
    val visited = mutableSetOf<Int>()
    if ((tiles[0].mask and 8) == 0) return visited
    val queue = ArrayDeque<Int>()
    visited.add(0)
    queue.addLast(0)
    while (queue.isNotEmpty()) {
        val cur = queue.removeFirst()
        val r = cur / size
        val c = cur % size
        val m = tiles[cur].mask
        if ((m and 1) != 0 && r > 0) {
            val n = (r - 1) * size + c
            if ((tiles[n].mask and 4) != 0 && visited.add(n)) queue.addLast(n)
        }
        if ((m and 2) != 0 && c < size - 1) {
            val n = r * size + (c + 1)
            if ((tiles[n].mask and 8) != 0 && visited.add(n)) queue.addLast(n)
        }
        if ((m and 4) != 0 && r < size - 1) {
            val n = (r + 1) * size + c
            if ((tiles[n].mask and 1) != 0 && visited.add(n)) queue.addLast(n)
        }
        if ((m and 8) != 0 && c > 0) {
            val n = r * size + (c - 1)
            if ((tiles[n].mask and 2) != 0 && visited.add(n)) queue.addLast(n)
        }
    }
    return visited
}

@Composable
fun CircuitLinkGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.CIRCUIT_LINK
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val (size, initialTiles, ends) = remember(level, runKey) { buildCircuitLevel(level) }
    var tiles by remember(level, runKey) { mutableStateOf(initialTiles) }
    var moves by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }

    val energized = remember(tiles) { isCircuitConnected(size, tiles) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val won = finished && ends.second in energized && (tiles[ends.second].mask and 2) != 0
    val stars = when {
        !won -> 0
        moves <= size * size * 2 -> 3
        moves <= size * size * 3 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Повороты: $moves",
        onBack = onBack,
        onRestart = { runKey++ }
    ) { modifier ->
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Поверните плитки от верхнего левого входа к нижнему правому",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val boardDim = minOf(maxWidth, maxHeight, 380.dp)
                    Column(
                        modifier = Modifier.size(boardDim),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (r in 0 until size) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (c in 0 until size) {
                                    val idx = r * size + c
                                    val tile = tiles[idx]
                                    val isLit = idx in energized
                                    val pipeColor = if (isLit) Color(0xFF06B6D4) else Color(0xFF64748B)

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(
                                                width = if (idx == ends.first || idx == ends.second) 2.dp else 1.dp,
                                                color = when (idx) {
                                                    ends.first -> Color(0xFF06B6D4)
                                                    ends.second -> Color(0xFF10B981)
                                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable(enabled = !finished) {
                                                val next = tiles.toMutableList()
                                                next[idx] = tile.copy(mask = rotateMask(tile.mask))
                                                tiles = next
                                                moves++
                                                val conn = isCircuitConnected(size, next)
                                                if (ends.second in conn && (next[ends.second].mask and 2) != 0) {
                                                    finished = true
                                                    if (!resultRecorded) {
                                                        resultRecorded = true
                                                        val finalScore = (900 + level * 20 - moves * 10).coerceAtLeast(250)
                                                        score = finalScore
                                                        val s = when {
                                                            moves <= size * size * 2 -> 3
                                                            moves <= size * size * 3 -> 2
                                                            else -> 1
                                                        }
                                                        onResult(s, finalScore, elapsedMs)
                                                    }
                                                }
                                            }
                                            .testTag("circuit_cell_$idx")
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val cx = this.size.width / 2f
                                            val cy = this.size.height / 2f
                                            val stroke = minOf(this.size.width, this.size.height) * 0.22f
                                            if ((tile.mask and 1) != 0) drawLine(pipeColor, Offset(cx, cy), Offset(cx, 0f), stroke, StrokeCap.Round)
                                            if ((tile.mask and 2) != 0) drawLine(pipeColor, Offset(cx, cy), Offset(this.size.width, cy), stroke, StrokeCap.Round)
                                            if ((tile.mask and 4) != 0) drawLine(pipeColor, Offset(cx, cy), Offset(cx, this.size.height), stroke, StrokeCap.Round)
                                            if ((tile.mask and 8) != 0) drawLine(pipeColor, Offset(cx, cy), Offset(0f, cy), stroke, StrokeCap.Round)
                                            drawCircle(pipeColor, radius = stroke * 0.6f, center = Offset(cx, cy))
                                        }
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
                    message = "Цепь замкнута за $moves поворотов!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
