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

// 80 curated Russian word puzzles built strictly from genuine modern Russian dictionary words
private val WORD_LEVEL_SPECS: List<WordLevelSpec> = listOf(
    // Group 1 (1..26): 3-5 letters
    WordLevelSpec(listOf('К', 'О', 'Т'), listOf("КОТ", "ТОК")),
    WordLevelSpec(listOf('С', 'О', 'Н'), listOf("СОН", "НОС")),
    WordLevelSpec(listOf('Р', 'О', 'Т'), listOf("РОТ", "ТОР")),
    WordLevelSpec(listOf('Д', 'О', 'М', 'А'), listOf("ДОМ", "МОДА", "ОДА")),
    WordLevelSpec(listOf('К', 'О', 'Р', 'А'), listOf("КОРА", "РОК", "РАК")),
    WordLevelSpec(listOf('К', 'И', 'Н', 'О'), listOf("КИНО", "КОН", "ИОН")),
    WordLevelSpec(listOf('Л', 'У', 'Н', 'А'), listOf("ЛУНА", "АУЛ")),
    WordLevelSpec(listOf('С', 'Т', 'О', 'Л'), listOf("СТОЛ", "ЛОТ", "СЛОТ")),
    WordLevelSpec(listOf('В', 'О', 'Д', 'А'), listOf("ВОДА", "ОДА", "ДВА")),
    WordLevelSpec(listOf('М', 'О', 'С', 'Т'), listOf("МОСТ", "СОМ", "ТОМ")),
    WordLevelSpec(listOf('С', 'Л', 'О', 'В', 'О'), listOf("СЛОВО", "СОЛО", "ВОЛ", "ЛОВ")),
    WordLevelSpec(listOf('М', 'О', 'Р', 'Е', 'К'), listOf("КРЕМ", "МОРЕ", "КОРМ", "РОК", "КОМ")),
    WordLevelSpec(listOf('С', 'П', 'О', 'Р', 'Т'), listOf("СПОРТ", "ПОРТ", "СОРТ", "ТРОС", "РОСТ", "ТОРС")),
    WordLevelSpec(listOf('К', 'А', 'Р', 'Т', 'А'), listOf("КАРТА", "КАРА", "ТАРА", "АРКА", "РАК")),
    WordLevelSpec(listOf('Н', 'О', 'Р', 'К', 'А'), listOf("НОРКА", "КОРА", "НОРА", "РОК", "РАК", "КРАН")),
    WordLevelSpec(listOf('С', 'И', 'Л', 'А', 'Ч'), listOf("СИЛАЧ", "СИЛА", "ЧАС", "ЛИС")),
    WordLevelSpec(listOf('Б', 'А', 'Н', 'К', 'А'), listOf("БАНКА", "КАБАН", "БАНК", "БАК")),
    WordLevelSpec(listOf('Г', 'О', 'Р', 'К', 'А'), listOf("ГОРКА", "ГОРА", "КОРА", "РОГ", "РОК", "РАК")),
    WordLevelSpec(listOf('П', 'О', 'Л', 'К', 'А'), listOf("ПОЛКА", "ПОЛК", "ПОЛ", "КОЛ", "ЛАК")),
    WordLevelSpec(listOf('С', 'О', 'С', 'Н', 'А'), listOf("СОСНА", "СОН", "НОС", "ОСА", "САН")),
    WordLevelSpec(listOf('Т', 'У', 'Ч', 'К', 'А'), listOf("ТУЧКА", "ТУЧА", "УТКА", "КУЧА", "ЧАТ")),
    WordLevelSpec(listOf('М', 'А', 'Р', 'К', 'А'), listOf("МАРКА", "РАМКА", "РАМА", "КАРА", "АРКА", "МАК")),
    WordLevelSpec(listOf('Л', 'А', 'П', 'К', 'А'), listOf("ЛАПКА", "ПАЛКА", "ЛАПА", "ЛАК")),
    WordLevelSpec(listOf('Г', 'Р', 'У', 'Ш', 'А'), listOf("ГРУША", "ШАГ", "ШАР", "УРА")),
    WordLevelSpec(listOf('В', 'И', 'Л', 'К', 'А'), listOf("ВИЛКА", "ЛАК", "ЛИК", "ИВА", "ВАЛ")),
    WordLevelSpec(listOf('Ш', 'К', 'О', 'Л', 'А'), listOf("ШКОЛА", "ШОК", "КОЛ", "ЛАК")),

    // Group 2 (27..54): 5-6 letters
    WordLevelSpec(listOf('Т', 'Р', 'А', 'В', 'А'), listOf("ТРАВА", "ВАТА", "ТАРА")),
    WordLevelSpec(listOf('Д', 'О', 'Б', 'Р', 'О'), listOf("ДОБРО", "БРОД", "РОД", "БОР")),
    WordLevelSpec(listOf('К', 'О', 'Л', 'О', 'С'), listOf("КОЛОС", "СОКОЛ", "СКОЛ", "СОК", "КОЛ")),
    WordLevelSpec(listOf('Л', 'И', 'М', 'О', 'Н'), listOf("ЛИМОН", "ИОН", "ИЛ")),
    WordLevelSpec(listOf('К', 'О', 'С', 'М', 'О', 'С'), listOf("КОСМОС", "СОК", "КОМ", "СОМ")),
    WordLevelSpec(listOf('Р', 'А', 'К', 'Е', 'Т', 'А'), listOf("РАКЕТА", "КАРЕТА", "КАРТА", "РЕКА", "КАРЕ", "ТАРА")),
    WordLevelSpec(listOf('О', 'Б', 'Л', 'А', 'К', 'О'), listOf("ОБЛАКО", "БОКАЛ", "КОЛБА", "БЛОК", "ЛАК", "БОК", "КОЛ")),
    WordLevelSpec(listOf('С', 'Т', 'Р', 'А', 'Н', 'А'), listOf("СТРАНА", "ТАРАН", "РАНА", "СТАН", "САН")),
    WordLevelSpec(listOf('М', 'А', 'Г', 'Н', 'И', 'Т'), listOf("МАГНИТ", "ГИМН", "МИГ", "МАТ", "ТИНА")),
    WordLevelSpec(listOf('Г', 'Р', 'А', 'Н', 'И', 'Т'), listOf("ГРАНИТ", "ТИРАН", "ГРАН", "РИНГ", "РАНГ", "ТИР")),
    WordLevelSpec(listOf('З', 'О', 'Л', 'О', 'Т', 'О'), listOf("ЗОЛОТО", "ЛОТО", "ЗЛО", "ТОЛ")),
    WordLevelSpec(listOf('П', 'А', 'М', 'Я', 'Т', 'Ь'), listOf("ПАМЯТЬ", "МЯТА", "ПЯТЬ", "МАТЬ", "ЯМА")),
    WordLevelSpec(listOf('С', 'В', 'Е', 'Т', 'Л', 'О'), listOf("СВЕТЛО", "СОВЕТ", "СВЕТ", "ЛЕТО", "СТОЛ", "СЕВ")),
    WordLevelSpec(listOf('П', 'Р', 'О', 'Е', 'К', 'Т'), listOf("ПРОЕКТ", "КОРТ", "ПОРТ", "КРОТ", "ТОК", "РОК", "КОТ")),
    WordLevelSpec(listOf('С', 'П', 'Е', 'К', 'Т', 'Р'), listOf("СПЕКТР", "КРЕСТ", "СЕРП", "ТРЕК", "ПЕС")),
    WordLevelSpec(listOf('Ф', 'О', 'Р', 'М', 'А', 'Т'), listOf("ФОРМАТ", "ФОРМА", "ФТОР", "ФАРТ", "МАРТ", "РОМ", "РОТ")),
    WordLevelSpec(listOf('В', 'О', 'С', 'Т', 'О', 'К'), listOf("ВОСТОК", "СТОК", "СКОТ", "СОК", "ТОК", "КОТ")),
    WordLevelSpec(listOf('М', 'О', 'Л', 'Н', 'И', 'Я'), listOf("МОЛНИЯ", "ЛИМОН", "ИОН", "МОЛ")),
    WordLevelSpec(listOf('В', 'О', 'К', 'З', 'А', 'Л'), listOf("ВОКЗАЛ", "КОЗА", "ЛОЗА", "ЗОЛА", "ЗАЛ", "ЗОВ", "ЛАК")),
    WordLevelSpec(listOf('К', 'А', 'Р', 'М', 'А', 'Н'), listOf("КАРМАН", "КРАН", "МРАК", "РАНА", "РАМА", "АРКА")),
    WordLevelSpec(listOf('С', 'И', 'Г', 'Н', 'А', 'Л'), listOf("СИГНАЛ", "ЛИГА", "ЛИСА", "СИЛА", "ЛИС", "САН")),
    WordLevelSpec(listOf('Б', 'А', 'Л', 'К', 'О', 'Н'), listOf("БАЛКОН", "БОКАЛ", "БЛОК", "КЛАН", "КОЛ", "БОК", "БАЛ")),
    WordLevelSpec(listOf('П', 'А', 'Р', 'У', 'С', 'А'), listOf("ПАРУСА", "ПАРУС", "ПАРА", "СУП", "ПАР", "УРА")),
    WordLevelSpec(listOf('М', 'Е', 'Т', 'Е', 'О', 'Р'), listOf("МЕТЕОР", "МЕТРО", "МЕТР", "МОРЕ", "ТОМ", "РОТ")),
    WordLevelSpec(listOf('Р', 'А', 'Д', 'У', 'Г', 'А'), listOf("РАДУГА", "ДУГА", "УДАР", "РУДА", "ГРАД", "ДАР")),
    WordLevelSpec(listOf('С', 'Е', 'К', 'Р', 'Е', 'Т'), listOf("СЕКРЕТ", "КРЕСТ", "ТРЕСК", "ТРЕК", "СТЕК")),
    WordLevelSpec(listOf('В', 'Е', 'К', 'Т', 'О', 'Р'), listOf("ВЕКТОР", "ТРЕК", "КОРТ", "КРОТ", "ВЕК", "ТОК", "РОК")),
    WordLevelSpec(listOf('П', 'И', 'Р', 'А', 'Т', 'Ы'), listOf("ПИРАТЫ", "ПИРАТ", "ТРАП", "ПАРИ", "ПИР", "ТИР", "ПАР")),

    // Group 3 (55..80): 6-8 letters
    WordLevelSpec(listOf('П', 'И', 'С', 'Ь', 'М', 'О'), listOf("ПИСЬМО", "ОСЬ", "СОМ", "ОМ")),
    WordLevelSpec(listOf('Б', 'Е', 'Р', 'Е', 'Г', 'А'), listOf("БЕРЕГА", "БЕРЕГ", "БЕГ", "РАБ", "БАР")),
    WordLevelSpec(listOf('З', 'А', 'М', 'О', 'К', 'И'), listOf("ЗАМОК", "ЗИМА", "КОЗА", "КОМ", "МАК")),
    WordLevelSpec(listOf('К', 'Л', 'И', 'М', 'А', 'Т'), listOf("КЛИМАТ", "МАТ", "КИТ", "МАК", "АКТ")),
    WordLevelSpec(listOf('П', 'Р', 'И', 'З', 'М', 'А'), listOf("ПРИЗМА", "ЗИМА", "РИЗА", "МИР", "ПИР", "ПАР")),
    WordLevelSpec(listOf('Г', 'О', 'Р', 'О', 'Д', 'А'), listOf("ГОРОДА", "ГОРОД", "ДОРОГА", "ОДА", "РОД", "ГОД", "ДАР")),
    WordLevelSpec(listOf('П', 'Л', 'А', 'Н', 'Е', 'Т', 'А'), listOf("ПЛАНЕТА", "ПЕНАЛ", "ЛЕНТА", "ПЛАН", "ПЛЕН", "ПЕНА", "ЛАПА")),
    WordLevelSpec(listOf('К', 'А', 'Р', 'Т', 'И', 'Н', 'А'), listOf("КАРТИНА", "КАРАТ", "КРАН", "ТИНА", "РАНА", "ТАНК", "РАК")),
    WordLevelSpec(listOf('М', 'О', 'Н', 'И', 'Т', 'О', 'Р'), listOf("МОНИТОР", "МИНОР", "МОТОР", "ТРОН", "РИТМ", "ТОН", "РОТ")),
    WordLevelSpec(listOf('С', 'Т', 'А', 'Н', 'Ц', 'И', 'Я'), listOf("СТАНЦИЯ", "НАЦИЯ", "СТАН", "ТИНА", "САН")),
    WordLevelSpec(listOf('К', 'О', 'Н', 'Т', 'У', 'Р', 'А'), listOf("КОНТУР", "КАРТОН", "КОНУРА", "ТУРКА", "РУКА", "УРОК", "КРАН")),
    WordLevelSpec(listOf('К', 'А', 'П', 'И', 'Т', 'А', 'Н'), listOf("КАПИТАН", "КАНАТ", "ТАНК", "ПАКТ", "ТИНА", "КИТ", "ПИК")),
    WordLevelSpec(listOf('А', 'Л', 'Ф', 'А', 'В', 'И', 'Т'), listOf("АЛФАВИТ", "ЛАВА", "ЛИФТ", "ВАТА", "ВАЛ")),
    WordLevelSpec(listOf('П', 'А', 'Р', 'О', 'Х', 'О', 'Д'), listOf("ПАРОХОД", "ПОХОД", "ПОРОХ", "ХОРДА", "ХОД", "ХОР", "ПАР", "ДАР")),
    WordLevelSpec(listOf('С', 'А', 'М', 'О', 'Л', 'Е', 'Т'), listOf("САМОЛЕТ", "МЕСТО", "ЛЕТО", "СЕЛО", "САЛО", "СЛОТ", "МОСТ")),
    WordLevelSpec(listOf('Т', 'Е', 'Л', 'Е', 'С', 'К', 'О', 'П'), listOf("ТЕЛЕСКОП", "СКЕЛЕТ", "ПОЛЕТ", "ПЕСОК", "СТОЛ", "ПОЛЕ", "СТОП", "СОК")),
    WordLevelSpec(listOf('К', 'А', 'П', 'С', 'У', 'Л', 'А'), listOf("КАПСУЛА", "СКАЛА", "ЛАСКА", "ПАЛКА", "ЛУПА", "ЛАПА", "СУП")),
    WordLevelSpec(listOf('К', 'О', 'М', 'П', 'А', 'С', 'Ы'), listOf("КОМПАСЫ", "КОМПАС", "МАСКА", "МЫС", "КОМ", "СОМ", "СОК")),
    WordLevelSpec(listOf('П', 'А', 'С', 'П', 'О', 'Р', 'Т'), listOf("ПАСПОРТ", "СПОРТ", "ПОРТ", "СОРТ", "ТРОС", "РОСТ", "ТРАП", "ПОСТ")),
    WordLevelSpec(listOf('К', 'А', 'Р', 'А', 'В', 'А', 'Н'), listOf("КАРАВАН", "КАНАВА", "ВАРАН", "КРАН", "РАНА", "АРКА", "РАК")),
    WordLevelSpec(listOf('М', 'А', 'Р', 'Ш', 'Р', 'У', 'Т'), listOf("МАРШРУТ", "ШТУРМ", "ТРАУР", "МАРТ", "ШУМ", "ТУР", "ШАР")),
    WordLevelSpec(listOf('Г', 'О', 'Р', 'И', 'З', 'О', 'Н', 'Т'), listOf("ГОРИЗОНТ", "ТРОН", "ЗОНТ", "ТИГР", "ТОРГ", "ГОРН", "РИНГ")),
    WordLevelSpec(listOf('С', 'Т', 'А', 'Н', 'Д', 'А', 'Р', 'Т'), listOf("СТАНДАРТ", "РАДАР", "ТАРАН", "СТАРТ", "СТАН", "ДАТА", "РАНА", "ДАР")),
    WordLevelSpec(listOf('Л', 'А', 'Б', 'И', 'Р', 'И', 'Н', 'Т'), listOf("ЛАБИРИНТ", "БРАТ", "ЛИТР", "ТРАЛ", "БИНТ", "ТИР", "БАР")),
    WordLevelSpec(listOf('К', 'О', 'Н', 'Т', 'Р', 'А', 'С', 'Т'), listOf("КОНТРАСТ", "СТАРТ", "ТРАКТ", "КОРТ", "ТРОС", "РОСТ", "КРАН", "ТАНК")),
    WordLevelSpec(listOf('С', 'П', 'У', 'Т', 'Н', 'И', 'К', 'И'), listOf("СПУТНИКИ", "СПУТНИК", "КУСТ", "СТУК", "ПУСК", "ПИСК", "КИТ", "СУП"))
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
