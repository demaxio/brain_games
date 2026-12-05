package com.example.domain.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NeuroAmber
import com.example.ui.theme.NeuroCyan
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroIndigo
import com.example.ui.theme.NeuroRose

enum class CognitiveDomain(
    val id: String,
    val titleRu: String,
    val shortTitleRu: String,
    val descriptionRu: String,
    val accentColor: Color
) {
    LOGIC(
        id = "logic",
        titleRu = "Мышление и логика",
        shortTitleRu = "Мышление",
        descriptionRu = "Дедукция, числовые закономерности и словарный запас",
        accentColor = NeuroIndigo
    ),
    ATTENTION(
        id = "attention",
        titleRu = "Внимание и фокус",
        shortTitleRu = "Внимание",
        descriptionRu = "Зрительный поиск, концентрация и точность восприятия",
        accentColor = NeuroCyan
    ),
    MEMORY(
        id = "memory",
        titleRu = "Память",
        shortTitleRu = "Память",
        descriptionRu = "Пространственное запоминание и удержание последовательностей",
        accentColor = NeuroEmerald
    ),
    SPEED(
        id = "speed",
        titleRu = "Скорость мышления",
        shortTitleRu = "Скорость",
        descriptionRu = "Быстрый счёт, переключение внимания и темп решений",
        accentColor = NeuroAmber
    ),
    AGILITY(
        id = "agility",
        titleRu = "Ловкость и реакция",
        shortTitleRu = "Ловкость",
        descriptionRu = "Моторная координация, рефлексы и точный манёвр",
        accentColor = NeuroRose
    )
}

enum class GameType(
    val id: String,
    val titleRu: String,
    val subtitleRu: String,
    val rulesShortRu: String,
    val domain: CognitiveDomain,
    val requiredStarsToUnlock: Int,
    val unlockOrder: Int,
    val maxLevels: Int = 50
) {
    // 1. LOGIC (6 games)
    SUDOKU(
        id = "sudoku",
        titleRu = "Судоку",
        subtitleRu = "Числовая логика",
        rulesShortRu = "Заполните сетку так, чтобы цифры не повторялись в строках, столбцах и блоках.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 0,
        unlockOrder = 1
    ),
    WORD_CONNECT(
        id = "word_connect",
        titleRu = "Слова из букв",
        subtitleRu = "Сборка слов",
        rulesShortRu = "Соединяйте буквы на колесе в правильные слова, чтобы заполнить все ячейки.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 44,
        unlockOrder = 7
    ),
    LOGIC_SCALES(
        id = "logic_scales",
        titleRu = "Весы логики",
        subtitleRu = "Сравнение выражений",
        rulesShortRu = "Определите, какая чаша весов тяжелее, или выберите равенство.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 112,
        unlockOrder = 13
    ),
    SHIKAKU(
        id = "shikaku",
        titleRu = "Сикаку",
        subtitleRu = "Прямоугольники",
        rulesShortRu = "Разделите всё поле на прямоугольники так, чтобы каждый содержал ровно одно число, равное его площади.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 125,
        unlockOrder = 14
    ),
    NUMBER_SEQUENCE(
        id = "number_sequence",
        titleRu = "Числовой код",
        subtitleRu = "Закономерности",
        rulesShortRu = "Вычислите логику числового ряда и выберите пропущенное число.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 195,
        unlockOrder = 19
    ),
    CIRCUIT_LINK(
        id = "circuit_link",
        titleRu = "Энергоцепь",
        subtitleRu = "Соединение линии",
        rulesShortRu = "Поворачивайте сегменты пути, чтобы соединить источник с приёмником.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 272,
        unlockOrder = 24
    ),

    // 2. ATTENTION (6 games)
    PIPES(
        id = "pipes",
        titleRu = "Трубы",
        subtitleRu = "Водопровод на схеме",
        rulesShortRu = "Поворачивайте секции труб так, чтобы вода прошла от источника до выходного клапана без утечек.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 8,
        unlockOrder = 3
    ),
    MAHJONG(
        id = "mahjong",
        titleRu = "Маджонг",
        subtitleRu = "Разбор пирамиды",
        rulesShortRu = "Находите пары одинаковых свободных фишек, у которых открыта левая или правая сторона.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 65,
        unlockOrder = 9
    ),
    ODD_ONE_OUT(
        id = "odd_one_out",
        titleRu = "Зоркий глаз",
        subtitleRu = "Поиск отличий",
        rulesShortRu = "Найдите на поле единственный символ, отличающийся формой, поворотом или оттенком.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 88,
        unlockOrder = 11
    ),
    COUNT_TARGETS(
        id = "count_targets",
        titleRu = "Точный подсчёт",
        subtitleRu = "Подсчёт символов",
        rulesShortRu = "Быстро посчитайте, сколько заданных фигур находится на экране среди отвлекающих.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 138,
        unlockOrder = 15
    ),
    SYMBOL_HUNTER(
        id = "symbol_hunter",
        titleRu = "Фильтр целей",
        subtitleRu = "Выбор по образцу",
        rulesShortRu = "Отметьте все плитки, совпадающие с целевым символом, избегая лишних нажатий.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 210,
        unlockOrder = 20
    ),
    SHADOW_MATCH(
        id = "shadow_match",
        titleRu = "Тень фигуры",
        subtitleRu = "Поиск проекции",
        rulesShortRu = "Сопоставьте эталонную фигуру и её поворот с правильной тенью среди вариантов.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 288,
        unlockOrder = 25
    ),

    // 3. MEMORY (5 games)
    PAIR_MATCH(
        id = "pair_match",
        titleRu = "Выбери пару",
        subtitleRu = "Парные карты",
        rulesShortRu = "Открывайте карточки по две и запоминайте их расположение, чтобы собрать все пары.",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 16,
        unlockOrder = 4
    ),
    SEQUENCE_MEMORY(
        id = "sequence_memory",
        titleRu = "Импульс памяти",
        subtitleRu = "Световые цепи",
        rulesShortRu = "Запомните порядок вспышек на матрице и точно воспроизведите цепочку.",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 100,
        unlockOrder = 12
    ),
    NUMBER_FLASH(
        id = "number_flash",
        titleRu = "Код памяти",
        subtitleRu = "Вспышка цифр",
        rulesShortRu = "Запомните число, показанное на несколько мгновений, и введите его без ошибок.",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 152,
        unlockOrder = 16
    ),
    GRID_MEMORY(
        id = "grid_memory",
        titleRu = "Матрица узора",
        subtitleRu = "Зрительный след",
        rulesShortRu = "Запомните расположение подсвеченных клеток и воспроизведите весь узор по памяти.",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 225,
        unlockOrder = 21
    ),
    MISSING_ITEM(
        id = "missing_item",
        titleRu = "Что пропало?",
        subtitleRu = "Поиск исчезнувшего",
        rulesShortRu = "Запомните набор символов, затем укажите символ, который исчез с экрана.",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 304,
        unlockOrder = 26
    ),

    // 4. SPEED (5 games)
    SPEED_MATH(
        id = "speed_math",
        titleRu = "Быстрый счёт",
        subtitleRu = "Уравнения на время",
        rulesShortRu = "Решайте арифметические примеры и находите пропущенные числа до истечения таймера.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 0,
        unlockOrder = 2
    ),
    STROOP_SPRINT(
        id = "stroop_sprint",
        titleRu = "Ловушка цвета",
        subtitleRu = "Тест Струпа",
        rulesShortRu = "Выбирайте цвет чернил, которым написано слово, игнорируя смысл самого текста.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 76,
        unlockOrder = 10
    ),
    BOUNCING_BALLS(
        id = "bouncing_balls",
        titleRu = "Прыгающие шары",
        subtitleRu = "Выше или ниже всех",
        rulesShortRu = "Следите за прыгающими шарами и быстро выберите тот, который прыгает выше или ниже других.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 34,
        unlockOrder = 6
    ),
    QUICK_COMPARE(
        id = "quick_compare",
        titleRu = "Больше-меньше",
        subtitleRu = "Скорость оценки",
        rulesShortRu = "Мгновенно сравните две величины и нажмите правильный знак: <, = или >.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 166,
        unlockOrder = 17
    ),
    FAST_SORT(
        id = "fast_sort",
        titleRu = "Сортировка",
        subtitleRu = "Порядок на скорость",
        rulesShortRu = "Нажимайте числа на экране строго по возрастанию быстрее таймера.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 240,
        unlockOrder = 22
    ),

    // 5. AGILITY (5 games)
    ANTIX(
        id = "antix",
        titleRu = "Антикс",
        subtitleRu = "Захват поля",
        rulesShortRu = "Отрезайте участки поля и захватывайте территорию, уворачиваясь от энергетических сфер.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 25,
        unlockOrder = 5
    ),
    AGILITY_CATCH(
        id = "agility_catch",
        titleRu = "Ловец сфер",
        subtitleRu = "Точность реакции",
        rulesShortRu = "Успевайте нажимать на целевые импульсы до их исчезновения и избегайте красных ловушек.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 180,
        unlockOrder = 18
    ),
    MAZE_RUNNER(
        id = "maze_runner",
        titleRu = "Лабиринт",
        subtitleRu = "Побег на время",
        rulesShortRu = "Проведите маркер через лабиринт к зелёному выходу с помощью джойстика до конца таймера.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 54,
        unlockOrder = 8
    ),
    REFLEX_SIGNAL(
        id = "reflex_signal",
        titleRu = "Сигнал старта",
        subtitleRu = "Мгновенный отклик",
        rulesShortRu = "Дождитесь зелёного сигнала и нажмите как можно быстрее, не попадаясь на ложные цвета.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 256,
        unlockOrder = 23
    ),
    ORBIT_TAP(
        id = "orbit_tap",
        titleRu = "Точный импульс",
        subtitleRu = "Тайминг орбиты",
        rulesShortRu = "Нажимайте кнопку ровно в тот момент, когда бегущий маркер входит в целевую дугу.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 320,
        unlockOrder = 27
    );

    companion object {
        fun fromId(id: String): GameType = entries.firstOrNull { it.id == id } ?: SUDOKU
        fun forDomain(domain: CognitiveDomain): List<GameType> = entries.filter { it.domain == domain }
    }
}

data class GameLevelStats(
    val level: Int,
    val isUnlocked: Boolean,
    val stars: Int,
    val bestScore: Int,
    val bestTimeMs: Long
)

data class DomainStats(
    val domain: CognitiveDomain,
    val indexScore: Int,
    val completedLevels: Int,
    val totalLevels: Int,
    val earnedStars: Int,
    val maxStars: Int,
    val unlockedGamesCount: Int,
    val totalGamesCount: Int
)

data class GameSummary(
    val game: GameType,
    val isGameUnlocked: Boolean,
    val highestUnlockedLevel: Int,
    val completedLevels: Int,
    val earnedStars: Int,
    val totalScore: Int
)

data class ProfileProgress(
    val profileLevel: Int,
    val totalStars: Int,
    val unlockedGamesCount: Int,
    val totalGamesCount: Int,
    val nextGameToUnlock: GameType?,
    val starsForNextUnlock: Int,
    val levelProgressFraction: Float
)
