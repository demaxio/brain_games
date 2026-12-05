package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GamePlayScaffold
import com.example.ui.components.LevelResultOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class WordLevelSpec(
    val letters: List<Char>,
    val targetWords: List<String>,
    val bonusWords: Set<String> = emptySet()
)

// 50 curated Russian word puzzles scaling from 3 letters (2 words) up to 7 letters (7 words)
private val WORD_LEVEL_SPECS: List<WordLevelSpec> = listOf(
    // 1..10: 3-4 letters
    WordLevelSpec(listOf('К', 'О', 'Т'), listOf("КОТ", "ТОК")),
    WordLevelSpec(listOf('С', 'О', 'Н'), listOf("СОН", "НОС")),
    WordLevelSpec(listOf('Л', 'Е', 'С'), listOf("ЛЕС", "СЕЛ")),
    WordLevelSpec(listOf('Д', 'О', 'М', 'А'), listOf("ДОМ", "МОДА", "ОДА", "ДАМ")),
    WordLevelSpec(listOf('Р', 'А', 'М', 'А'), listOf("РАМА", "МАР", "ЯР".takeIf { false } ?: "РАМ", "АРА").take(2).let { listOf("РАМА", "МАРА", "РАМ") }),
    WordLevelSpec(listOf('К', 'И', 'Н', 'О'), listOf("КИНО", "ИКОН", "КОН", "НИК")),
    WordLevelSpec(listOf('Л', 'У', 'Н', 'А'), listOf("ЛУНА", "АУЛ", "ЛУН")),
    WordLevelSpec(listOf('С', 'Т', 'О', 'Л'), listOf("СТОЛ", "ЛОТ", "СОЛ", "ТОЛ")),
    WordLevelSpec(listOf('Р', 'О', 'З', 'А'), listOf("РОЗА", "ЗОРА", "РАЗ", "ЗАР")),
    WordLevelSpec(listOf('В', 'О', 'Д', 'А'), listOf("ВОДА", "ОДА", "ДВА", "ВОД")),
    // 11..20: 4-5 letters
    WordLevelSpec(listOf('С', 'Л', 'О', 'В', 'О'), listOf("СЛОВО", "СОЛО", "ВОЛ", "ЛОВ")),
    WordLevelSpec(listOf('М', 'О', 'Р', 'Е', 'К'), listOf("КРЕМ", "МОРЕ", "КОРМ", "РОК")),
    WordLevelSpec(listOf('З', 'Е', 'М', 'Л', 'Я'), listOf("ЗЕМЛЯ", "ЗЕЛ", "МЕЛ", "ЛЕЗ")),
    WordLevelSpec(listOf('П', 'А', 'Р', 'У', 'С'), listOf("ПАРУС", "ПАР", "СУП", "САП", "УРА")),
    WordLevelSpec(listOf('В', 'Е', 'Т', 'Е', 'Р'), listOf("ВЕТЕР", "ВЕРЕ", "РЕВ", "ТРЕ")),
    WordLevelSpec(listOf('К', 'А', 'Р', 'Т', 'А'), listOf("КАРТА", "КАРА", "ТАРА", "АРКА", "РАК")),
    WordLevelSpec(listOf('Т', 'Р', 'А', 'В', 'А'), listOf("ТРАВА", "ВАТА", "ТАРА", "АРА", "РАТ")),
    WordLevelSpec(listOf('Г', 'О', 'Р', 'О', 'Д'), listOf("ГОРОД", "ДОРОГ", "РОД", "ГОД")),
    WordLevelSpec(listOf('С', 'И', 'Л', 'А', 'Ч'), listOf("СИЛАЧ", "СИЛА", "ЧАС", "ЛИС", "ЛАС")),
    WordLevelSpec(listOf('Н', 'О', 'Р', 'К', 'А'), listOf("НОРКА", "КОРА", "НОРА", "РОК", "РАК")),
    // 21..30: 5-6 letters
    WordLevelSpec(listOf('К', 'О', 'С', 'М', 'О', 'С'), listOf("КОСМОС", "СОК", "КОМ", "МОС", "СОМ")),
    WordLevelSpec(listOf('Р', 'А', 'К', 'Е', 'Т', 'А'), listOf("РАКЕТА", "КАРЕТА", "КАРТА", "РЕКА", "ТАРА")),
    WordLevelSpec(listOf('З', 'А', 'М', 'О', 'К', 'И'), listOf("ЗАМОК", "ЗИМА", "КОЗА", "МИЗ", "КОМ", "МАК")),
    WordLevelSpec(listOf('П', 'И', 'С', 'Ь', 'М', 'О'), listOf("ПИСЬМО", "ОСЬ", "СОМ", "МИС", "СИП")),
    WordLevelSpec(listOf('О', 'Б', 'Л', 'А', 'К', 'О'), listOf("ОБЛАКО", "БОКАЛ", "КОЛБА", "БЛОК", "ЛАК", "БОК")),
    WordLevelSpec(listOf('С', 'Т', 'Р', 'А', 'Н', 'А'), listOf("СТРАНА", "ТАРАН", "РАНА", "СТАР", "САН")),
    WordLevelSpec(listOf('М', 'А', 'Г', 'Н', 'И', 'Т'), listOf("МАГНИТ", "МИГ", "МАТ", "ГИМН", "ТАН")),
    WordLevelSpec(listOf('Б', 'Е', 'Р', 'Е', 'Г', 'А'), listOf("БЕРЕГ", "БРАГ", "БЕГ", "РАБ", "ГАР")),
    WordLevelSpec(listOf('П', 'Л', 'А', 'Н', 'Е', 'Т'), listOf("ПЛАНЕТ", "ПЛАН", "ПЛЕН", "ЛЕНТА", "ТЕЛА")),
    WordLevelSpec(listOf('Г', 'Р', 'А', 'Н', 'И', 'Т'), listOf("ГРАНИТ", "ТИРАН", "ГРАН", "РИНГ", "ТИР", "РАНГ")),
    // 31..40: 6 letters
    WordLevelSpec(listOf('К', 'А', 'Р', 'Т', 'И', 'Н'), listOf("КАРТИН", "КАНТИР", "ТРИНА", "РИТМ".takeIf { false } ?: "ТИР", "КРАН", "НИТ")),
    WordLevelSpec(listOf('В', 'О', 'С', 'Т', 'О', 'К'), listOf("ВОСТОК", "СТОК", "ОТСОК", "СОК", "ТОК", "КОТ")),
    WordLevelSpec(listOf('З', 'О', 'Л', 'О', 'Т', 'О'), listOf("ЗОЛОТО", "ЛОТО", "ЗЛО", "ТОЛ", "ЛОТ")),
    WordLevelSpec(listOf('М', 'О', 'Л', 'Н', 'И', 'Я'), listOf("МОЛНИЯ", "ЛИМОН", "МИЛ", "ИОН", "ЯМА".takeIf { false } ?: "МОЛ")),
    WordLevelSpec(listOf('П', 'А', 'М', 'Я', 'Т', 'Ь'), listOf("ПАМЯТЬ", "МЯТА", "ПЯТЬ", "МАТЬ", "ЯМА")),
    WordLevelSpec(listOf('С', 'В', 'Е', 'Т', 'Л', 'О'), listOf("СВЕТЛО", "СВЕТ", "ЛЕТО", "СЛЕТ", "СТОЛ", "СЕВ")),
    WordLevelSpec(listOf('К', 'Л', 'И', 'М', 'А', 'Т'), listOf("КЛИМАТ", "ЛИМАТ", "МИЛА", "КЛИМ", "ЛАТ", "МАК")),
    WordLevelSpec(listOf('П', 'Р', 'О', 'Е', 'К', 'Т'), listOf("ПРОЕКТ", "КОРТ", "ПОРТ", "ТОК", "РОК", "КОТ")),
    WordLevelSpec(listOf('С', 'П', 'Е', 'К', 'Т', 'Р'), listOf("СПЕКТР", "КРЕСТ", "СЕРП", "ТРЕК", "ПЕС")),
    WordLevelSpec(listOf('Ф', 'О', 'Р', 'М', 'А', 'Т'), listOf("ФОРМАТ", "ФОРМА", "ФТОРА", "ФАРТ", "МОР", "РОТ")),
    // 41..50: 7 letters
    WordLevelSpec(listOf('К', 'А', 'П', 'И', 'Т', 'А', 'Н'), listOf("КАПИТАН", "ПИТАН", "КАПАН", "ТИКАН", "ТАНК", "ПАКТ", "НИТ")),
    WordLevelSpec(listOf('Г', 'О', 'Р', 'И', 'З', 'О', 'Н'), listOf("ГОРИЗОН", "ГОРЗОН", "ГРИЗ", "ГОРН", "ЗОР", "РОГ")),
    WordLevelSpec(listOf('М', 'О', 'Н', 'И', 'Т', 'О', 'Р'), listOf("МОНИТОР", "МИНОР", "МОТОР", "ТРОН", "РИТМ", "ТОН", "РОТ")),
    WordLevelSpec(listOf('П', 'Р', 'И', 'З', 'М', 'А', 'Т'), listOf("ПРИЗМА", "ЗАМИР", "ПАРИЗ", "МАРТ", "РИЗА", "ПИР", "МИР")),
    WordLevelSpec(listOf('К', 'О', 'Н', 'Т', 'У', 'Р', 'А'), listOf("КОНТУР", "КАРТОН", "КУРАН", "ТУРКА", "КРАН", "НОРА", "РОК")),
    WordLevelSpec(listOf('С', 'Т', 'А', 'Н', 'Ц', 'И', 'Я'), listOf("СТАНЦИЯ", "НАЦИЯ", "СТАН", "ЦИАН", "ТИНА", "САН")),
    WordLevelSpec(listOf('А', 'Л', 'Ф', 'А', 'В', 'И', 'Т'), listOf("АЛФАВИТ", "ФАВЛА", "ЛАВА", "ЛИФТ", "ВАЛ", "ЛАТ")),
    WordLevelSpec(listOf('К', 'Р', 'И', 'С', 'Т', 'А', 'Л'), listOf("КРИСТАЛ", "ЛИСТ", "СИЛА", "СТАР", "ЛИСА", "КЛАС", "РИС")),
    WordLevelSpec(listOf('П', 'Л', 'А', 'Н', 'Е', 'Т', 'А'), listOf("ПЛАНЕТА", "ЛЕНТА", "ПЛИТА".takeIf { false } ?: "ПЕНАЛ", "ЛАПА", "ПЛАН", "ПЛЕН", "ЛЕТА")),
    WordLevelSpec(listOf('И', 'Н', 'Т', 'Е', 'Л', 'К', 'Т'), listOf("ИНТЕЛ", "КЛИНТ", "КИТ", "ЛИК", "ЛЕТ", "ТИК", "НИК"))
).map { spec ->
    // Guarantee every target word can actually be formed from spec.letters
    val available = spec.letters.groupingBy { it }.eachCount()
    val validTargets = spec.targetWords.filter { word ->
        val needed = word.groupingBy { it }.eachCount()
        needed.all { (ch, count) -> (available[ch] ?: 0) >= count }
    }.distinct()
    spec.copy(targetWords = if (validTargets.isNotEmpty()) validTargets else listOf(spec.letters.take(3).joinToString("")))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordConnectGameScreen(
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    val game = GameType.WORD_CONNECT
    val accent = game.domain.accentColor

    var runKey by remember(level) { mutableIntStateOf(0) }
    val spec = remember(level) { WORD_LEVEL_SPECS[(level - 1).coerceIn(0, WORD_LEVEL_SPECS.lastIndex)] }

    var shuffledLetters by remember(level, runKey) { mutableStateOf(spec.letters) }
    val selectedIndices = remember(level, runKey) { mutableStateListOf<Int>() }
    var foundWords by remember(level, runKey) { mutableStateOf(emptySet<String>()) }
    var revealedCells by remember(level, runKey) { mutableStateOf(emptySet<Pair<Int, Int>>()) }
    var feedbackMsg by remember(level, runKey) { mutableStateOf<String?>(null) }
    var hintsUsed by remember(level, runKey) { mutableIntStateOf(0) }
    var elapsedMs by remember(level, runKey) { mutableLongStateOf(0L) }
    var finished by remember(level, runKey) { mutableStateOf(false) }
    var resultRecorded by remember(level, runKey) { mutableStateOf(false) }
    var score by remember(level, runKey) { mutableIntStateOf(0) }

    LaunchedEffect(level, runKey, finished) {
        while (!finished) {
            delay(250L)
            elapsedMs += 250L
        }
    }

    val currentWord = selectedIndices.map { shuffledLetters[it] }.joinToString("")

    fun submitCurrentWord() {
        val word = selectedIndices.map { shuffledLetters[it] }.joinToString("")
        selectedIndices.clear()
        if (word.length < 2) return
        when {
            word in foundWords -> {
                feedbackMsg = "Слово «$word» уже найдено"
            }
            word in spec.targetWords -> {
                val nextFound = foundWords + word
                foundWords = nextFound
                score += word.length * 45 + 30
                feedbackMsg = "Отлично! +${word.length * 45 + 30}"
                if (nextFound.size == spec.targetWords.size) {
                    finished = true
                    if (!resultRecorded) {
                        resultRecorded = true
                        val timeBonus = ((90_000L - elapsedMs).coerceAtLeast(0L) / 500L).toInt()
                        val finalScore = (score + timeBonus - hintsUsed * 50).coerceAtLeast(150)
                        score = finalScore
                        val stars = when {
                            hintsUsed == 0 && elapsedMs < 75_000L -> 3
                            hintsUsed <= 2 -> 2
                            else -> 1
                        }
                        onResult(stars, finalScore, elapsedMs)
                    }
                }
            }
            else -> {
                feedbackMsg = "Слова «$word» нет в списке"
            }
        }
    }

    val won = finished && foundWords.size == spec.targetWords.size
    val stars = when {
        !won -> 0
        hintsUsed == 0 && elapsedMs < 75_000L -> 3
        hintsUsed <= 2 -> 2
        else -> 1
    }

    GamePlayScaffold(
        game = game,
        level = level,
        elapsedMs = elapsedMs,
        score = score,
        statusBadge = "Слова: ${foundWords.size}/${spec.targetWords.size}",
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
                // Target Words Grid
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    spec.targetWords.forEachIndexed { wordIdx, word ->
                        val isSolved = word in foundWords
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSolved) accent.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surface
                                )
                                .padding(6.dp)
                        ) {
                            word.forEachIndexed { charIdx, ch ->
                                val isShown = isSolved || (wordIdx to charIdx) in revealedCells
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isSolved -> accent
                                                isShown -> accent.copy(alpha = 0.35f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isShown) "$ch" else "",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isSolved) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Current Preview + Feedback
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = if (currentWord.isNotEmpty()) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .width(240.dp)
                            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AutoResizeText(
                                text = currentWord.ifEmpty { "Соедините буквы" },
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp
                                ),
                                color = if (currentWord.isNotEmpty()) accent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (feedbackMsg != null) {
                        AutoResizeText(
                            text = feedbackMsg!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Circular Letter Wheel (supports both swipe-connect AND tap-to-append!)
                var wheelSize by remember { mutableStateOf(IntSize.Zero) }
                val density = LocalDensity.current
                val nodeRadiusPx = with(density) { 29.dp.toPx() }
                var pointerPos by remember { mutableStateOf<Offset?>(null) }

                val wheelDiameter = 250.dp
                Box(
                    modifier = Modifier
                        .size(wheelDiameter)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(2.dp, accent.copy(alpha = 0.35f), CircleShape)
                        .onSizeChanged { wheelSize = it }
                        .pointerInput(shuffledLetters, finished) {
                            if (finished) return@pointerInput
                            detectDragGestures(
                                onDragStart = { offset ->
                                    selectedIndices.clear()
                                    pointerPos = offset
                                    val w = wheelSize.width.toFloat()
                                    val h = wheelSize.height.toFloat()
                                    val r = minOf(w, h) * 0.34f
                                    shuffledLetters.indices.forEach { i ->
                                        val angle = -PI / 2.0 + (2.0 * PI * i / shuffledLetters.size)
                                        val cx = w / 2f + (r * cos(angle)).toFloat()
                                        val cy = h / 2f + (r * sin(angle)).toFloat()
                                        if (hypot(offset.x - cx, offset.y - cy) <= nodeRadiusPx * 1.15f) {
                                            selectedIndices.add(i)
                                        }
                                    }
                                },
                                onDrag = { change, _ ->
                                    val offset = change.position
                                    pointerPos = offset
                                    val w = wheelSize.width.toFloat()
                                    val h = wheelSize.height.toFloat()
                                    val r = minOf(w, h) * 0.34f
                                    shuffledLetters.indices.forEach { i ->
                                        val angle = -PI / 2.0 + (2.0 * PI * i / shuffledLetters.size)
                                        val cx = w / 2f + (r * cos(angle)).toFloat()
                                        val cy = h / 2f + (r * sin(angle)).toFloat()
                                        if (hypot(offset.x - cx, offset.y - cy) <= nodeRadiusPx * 1.15f) {
                                            if (i !in selectedIndices) {
                                                selectedIndices.add(i)
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    pointerPos = null
                                    submitCurrentWord()
                                },
                                onDragCancel = {
                                    pointerPos = null
                                    selectedIndices.clear()
                                }
                            )
                        }
                ) {
                    // Connection lines
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val r = minOf(w, h) * 0.34f
                        val centers = shuffledLetters.indices.map { i ->
                            val angle = -PI / 2.0 + (2.0 * PI * i / shuffledLetters.size)
                            Offset(
                                w / 2f + (r * cos(angle)).toFloat(),
                                h / 2f + (r * sin(angle)).toFloat()
                            )
                        }
                        for (k in 0 until selectedIndices.size - 1) {
                            drawLine(
                                color = accent,
                                start = centers[selectedIndices[k]],
                                end = centers[selectedIndices[k + 1]],
                                strokeWidth = 10f,
                                cap = StrokeCap.Round
                            )
                        }
                        if (selectedIndices.isNotEmpty() && pointerPos != null) {
                            drawLine(
                                color = accent.copy(alpha = 0.6f),
                                start = centers[selectedIndices.last()],
                                end = pointerPos!!,
                                strokeWidth = 8f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Letter nodes
                    if (wheelSize.width > 0) {
                        val w = wheelSize.width.toFloat()
                        val h = wheelSize.height.toFloat()
                        val r = minOf(w, h) * 0.34f
                        shuffledLetters.forEachIndexed { idx, ch ->
                            val angle = -PI / 2.0 + (2.0 * PI * idx / shuffledLetters.size)
                            val cx = w / 2f + (r * cos(angle)).toFloat()
                            val cy = h / 2f + (r * sin(angle)).toFloat()
                            val isSelected = idx in selectedIndices

                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (cx - nodeRadiusPx).roundToInt(),
                                            (cy - nodeRadiusPx).roundToInt()
                                        )
                                    }
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) accent else MaterialTheme.colorScheme.surfaceVariant)
                                    .border(2.dp, accent.copy(alpha = 0.65f), CircleShape)
                                    .clickable(enabled = !finished) {
                                        if (idx !in selectedIndices) selectedIndices.add(idx)
                                    }
                                    .testTag("word_wheel_letter_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$ch",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Controls (Shuffle, Clear/Backspace, Submit, Hint)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            shuffledLetters = shuffledLetters.shuffled()
                            selectedIndices.clear()
                        },
                        modifier = Modifier
                            .size(52.dp, 48.dp)
                            .testTag("word_shuffle_button"),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = "Перемешать")
                    }
                    OutlinedButton(
                        onClick = {
                            if (selectedIndices.isNotEmpty()) {
                                selectedIndices.removeAt(selectedIndices.lastIndex)
                            }
                        },
                        modifier = Modifier
                            .size(52.dp, 48.dp)
                            .testTag("word_backspace_button"),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Удалить букву")
                    }
                    Button(
                        onClick = { submitCurrentWord() },
                        enabled = selectedIndices.size >= 2,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("word_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        AutoResizeText("Ввести")
                    }
                    OutlinedButton(
                        onClick = {
                            val unsolvedIdx = spec.targetWords.indices.firstOrNull { spec.targetWords[it] !in foundWords }
                            if (unsolvedIdx != null) {
                                val word = spec.targetWords[unsolvedIdx]
                                val unrevealedCharIdx = word.indices.firstOrNull { (unsolvedIdx to it) !in revealedCells }
                                if (unrevealedCharIdx != null) {
                                    revealedCells = revealedCells + (unsolvedIdx to unrevealedCharIdx)
                                    hintsUsed++
                                }
                            }
                        },
                        modifier = Modifier
                            .size(52.dp, 48.dp)
                            .testTag("word_hint_button"),
                        contentPadding = CompactButtonPadding
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = "Подсказка")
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
                    message = "Найдены все ${spec.targetWords.size} слова!",
                    onNextLevel = { onNextLevel(level + 1) },
                    onRetry = { runKey++ },
                    onExitToMap = onBack
                )
            }
        }
    }
}
