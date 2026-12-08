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
        descriptionRu = "Дедукция, числовые закономерности и пространственные решения",
        accentColor = NeuroIndigo
    ),
    ATTENTION(
        id = "attention",
        titleRu = "Внимание и фокус",
        shortTitleRu = "Внимание",
        descriptionRu = "Зрительный поиск, контуры, концентрация и точность восприятия",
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
    val tutorialGoalRu: String,
    val tutorialControlRu: String,
    val tutorialTipRu: String,
    val domain: CognitiveDomain,
    val requiredStarsToUnlock: Int,
    val unlockOrder: Int,
    val maxLevels: Int = 50
) {
    // --- INITIALLY UNLOCKED (4 games: Судоку, Быстрый счёт, Антикс, Три в ряд) ---
    SUDOKU(
        id = "sudoku",
        titleRu = "Судоку",
        subtitleRu = "Числовая логика",
        rulesShortRu = "Заполните сетку так, чтобы цифры не повторялись в строках, столбцах и блоках.",
        tutorialGoalRu = "Заполните все пустые клетки цифрами без повторов в строке, столбце и выделенном блоке.",
        tutorialControlRu = "Выберите клетку и нажмите цифру внизу. Включите режим «Карандаш», чтобы ставить мелкие пометки кандидатов.",
        tutorialTipRu = "Решайте без ошибок и подсказок, чтобы заработать 3 ★ на уровне.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 0,
        unlockOrder = 1
    ),
    SPEED_MATH(
        id = "speed_math",
        titleRu = "Быстрый счёт",
        subtitleRu = "Уравнения на время",
        rulesShortRu = "Решайте арифметические примеры и находите пропущенные числа до истечения таймера.",
        tutorialGoalRu = "Ответьте правильно на заданную серию примеров, пока не вышло время уровня.",
        tutorialControlRu = "Нажимайте на подходящий вариант ответа в нижней части экрана.",
        tutorialTipRu = "Серии быстрых безошибочных ответов приносят больше очков и 3 ★.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 0,
        unlockOrder = 2
    ),
    ANTIX(
        id = "antix",
        titleRu = "Антикс",
        subtitleRu = "Захват поля",
        rulesShortRu = "Отрезайте участки поля и захватывайте территорию, уворачиваясь от энергетических сфер.",
        tutorialGoalRu = "Захватите нужный процент площади арены, замыкая линии от стены до стены.",
        tutorialControlRu = "Управляйте движением свайпами по арене или кнопками крестовины внизу. Избегайте столкновения сфер с вашим открытым следом.",
        tutorialTipRu = "Отсекайте небольшие безопасные углы при большом числе шаров и сохраняйте все 3 жизни для 3 ★.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 0,
        unlockOrder = 3
    ),
    MATCH_THREE(
        id = "match_three",
        titleRu = "Три в ряд",
        subtitleRu = "Комбинации кристаллов",
        rulesShortRu = "Меняйте соседние кристаллы местами, собирая линии из 3 и более одинаковых элементов.",
        tutorialGoalRu = "Наберите целевое количество очков до того, как закончатся доступные ходы.",
        tutorialControlRu = "Нажмите на один кристалл, затем на соседний (или проведите пальцем), чтобы поменять их местами.",
        tutorialTipRu = "Ищите комбинации из 4–5 кристаллов и каскады — они дают максимум очков при минимуме ходов.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 0,
        unlockOrder = 4
    ),

    // --- UNLOCKABLE GAMES (#5..#42): dynamic progression starting at 30 stars (+30, +32, +34, ..., up to 2546) ---
    PIPES(
        id = "pipes",
        titleRu = "Петли",
        subtitleRu = "Бесшовный контур",
        rulesShortRu = "Поворачивайте фрагменты линий так, чтобы все концы соединились в замкнутые петли без разрывов.",
        tutorialGoalRu = "Соедините каждую открытую ветку плитки с соседней плиткой, чтобы на поле не осталось ни одного свободного конца.",
        tutorialControlRu = "Нажимайте на любую плитку сетки — она повернётся на 90° по часовой стрелке.",
        tutorialTipRu = "Начинайте с угловых и тупиковых элементов: у них меньше всего возможных положений.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 30,
        unlockOrder = 5
    ),
    ARROWS(
        id = "arrows",
        titleRu = "Стрелочки",
        subtitleRu = "Порядок вылета",
        rulesShortRu = "Убирайте стрелки с поля в правильном порядке, чтобы путь перед каждой был свободен.",
        tutorialGoalRu = "Полностью очистите игровое поле от всех стрелок.",
        tutorialControlRu = "Нажмите на стрелку — если перед ней по направлению указателя нет других стрелок, она вылетит с поля.",
        tutorialTipRu = "Сначала выпускайте крайние стрелки, открывая проход заблокированным в центре.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 62,
        unlockOrder = 6
    ),
    SCHULTE_TABLE(
        id = "schulte_table",
        titleRu = "Таблица Шульте",
        subtitleRu = "Периферийный поиск",
        rulesShortRu = "Находите и нажимайте числа строго по порядку от 1, удерживая взгляд в центре таблицы.",
        tutorialGoalRu = "Закройте все числа от 1 до конца за минимальное время без лишних ошибок.",
        tutorialControlRu = "Нажимайте клетки с числами по возрастанию: 1, 2, 3 и далее.",
        tutorialTipRu = "Смотрите на центральную точку таблицы и ищите числа боковым зрением — скорость вырастет вдвое.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 96,
        unlockOrder = 7
    ),
    CONNECT_DOTS(
        id = "connect_dots",
        titleRu = "Соединить",
        subtitleRu = "Цветные линии",
        rulesShortRu = "Соедините все пары точек и заполните линиями все клетки поля без пересечений.",
        tutorialGoalRu = "Свяжите каждую пару точек своего цвета и закройте линиями все 100% клеток сетки.",
        tutorialControlRu = "Проведите пальцем от точки к парной ей. Чтобы освободить место, потяните за конец или середину уже проведённой линии.",
        tutorialTipRu = "Не оставляйте пустых углов — огибайте линии по периметру, чтобы занять каждую клетку.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 132,
        unlockOrder = 8
    ),
    PAIR_MATCH(
        id = "pair_match",
        titleRu = "Выбери пару",
        subtitleRu = "Парные карты",
        rulesShortRu = "Открывайте карточки по две и запоминайте их расположение, чтобы собрать все пары.",
        tutorialGoalRu = "Найдите и откройте все одинаковые пары карточек на поле.",
        tutorialControlRu = "Нажимайте по очереди на закрытые карточки, чтобы открыть пару.",
        tutorialTipRu = "Запоминайте позиции уже увиденных символов, чтобы не тратить лишние ходы.",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 170,
        unlockOrder = 9
    ),
    BLOCK_FIT(
        id = "block_fit",
        titleRu = "Блоки",
        subtitleRu = "Сбор линий из фигур",
        rulesShortRu = "Перетаскивайте фигуры пальцем на сетку и заполняйте целые строки и столбцы.",
        tutorialGoalRu = "Наберите целевое число очков, очищая полные горизонтальные и вертикальные линии.",
        tutorialControlRu = "Перетяните фигуру из нижнего лотка прямо на нужное место сетки (или выберите её нажатием и коснитесь клетки).",
        tutorialTipRu = "Оставляйте место для крупных блоков и длинных линий, чтобы не заблокировать поле.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 210,
        unlockOrder = 10
    ),
    SORTER(
        id = "sorter",
        titleRu = "Сортировщик",
        subtitleRu = "Быстрая классификация",
        rulesShortRu = "Мгновенно распределяйте поток карточек влево или вправо по активному правилу.",
        tutorialGoalRu = "Отсортируйте заданную серию карточек с высокой точностью, следя за сменой правил.",
        tutorialControlRu = "Свайпайте карточку к нужной корзине или нажимайте кнопки сортировки влево/вправо.",
        tutorialTipRu = "При появлении баннера смены правила сделайте паузу на долю секунды, чтобы переключить фокус.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 252,
        unlockOrder = 11
    ),
    WORD_CONNECT(
        id = "word_connect",
        titleRu = "Слова из букв",
        subtitleRu = "Сборка слов",
        rulesShortRu = "Соединяйте буквы на колесе в существующие русские слова, чтобы заполнить все ячейки.",
        tutorialGoalRu = "Соберите все загаданные слова из доступного набора букв на колесе.",
        tutorialControlRu = "Проведите пальцем по буквам на круге (или нажимайте их по очереди и жмите «Ввести»).",
        tutorialTipRu = "Кнопка перемешивания букв помогает быстрее увидеть скрытое слово.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 296,
        unlockOrder = 12
    ),
    MAZE_RUNNER(
        id = "maze_runner",
        titleRu = "Лабиринт",
        subtitleRu = "Побег на время",
        rulesShortRu = "Проведите маркер через лабиринт к зелёному выходу с помощью джойстика до конца таймера.",
        tutorialGoalRu = "Доберитесь из стартовой точки до зелёного выхода до истечения времени.",
        tutorialControlRu = "Используйте выровненную крестовину внизу экрана для пошагового движения по коридорам.",
        tutorialTipRu = "На больших лабиринтах заранее просматривайте развилку, чтобы не заходить в длинные тупики.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 342,
        unlockOrder = 13
    ),
    NONOGRAM(
        id = "nonogram",
        titleRu = "Нонограммы",
        subtitleRu = "Японский кроссворд",
        rulesShortRu = "Закрашивайте клетки сетки по числовым подсказкам слева и сверху, чтобы открыть рисунок.",
        tutorialGoalRu = "Заполните клетки так, чтобы длины непрерывных групп совпадали со всеми числами строк и столбцов.",
        tutorialControlRu = "Нажмите на клетку, чтобы закрасить её. Переключатель «✕» ставит пометки пустых клеток.",
        tutorialTipRu = "Начинайте со строк и столбцов с самыми большими числами или нулями — они определяются первыми.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 390,
        unlockOrder = 14
    ),
    BLOCK_ESCAPE(
        id = "block_escape",
        titleRu = "Побег",
        subtitleRu = "Вывод блока",
        rulesShortRu = "Сдвигайте блоки пальцем или нажатием, чтобы освободить путь красному блоку к выходу справа.",
        tutorialGoalRu = "Доведите яркий целевой блок до правого выхода из лабиринта блоков.",
        tutorialControlRu = "Перетаскивайте любой блок пальцем вдоль его оси или нажимайте на нужную сторону блока для быстрого сдвига.",
        tutorialTipRu = "Определите, какой блок мешает выходу, и освобождайте ему место шаг за шагом.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 440,
        unlockOrder = 15
    ),
    ROPE_UNTANGLE(
        id = "rope_untangle",
        titleRu = "Веревочка",
        subtitleRu = "Распутывание узлов",
        rulesShortRu = "Перемещайте узлы на экране так, чтобы ни одна верёвка не пересекала другую.",
        tutorialGoalRu = "Сделайте количество пересечений равным нулю — тогда все линии станут зелёными.",
        tutorialControlRu = "Перетаскивайте круглые узлы пальцем в свободные области поля.",
        tutorialTipRu = "Сначала разведите узлы с наибольшим числом красных пересечений к краям.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 492,
        unlockOrder = 16
    ),
    MEMORY_TRAIL(
        id = "memory_trail",
        titleRu = "След",
        subtitleRu = "Маршрут по памяти",
        rulesShortRu = "Запомните проложенный по сетке маршрут от старта до финиша и точно повторите его по памяти.",
        tutorialGoalRu = "Воспроизведите весь путь по шагам в точном порядке после его скрытия.",
        tutorialControlRu = "Дождитесь завершения показа следа и нажимайте клетки маршрута по порядку от 1 до конца.",
        tutorialTipRu = "Мысленно разбивайте длинный маршрут на простые геометрические повороты.",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 546,
        unlockOrder = 17
    ),
    TRACK_TARGETS(
        id = "track_targets",
        titleRu = "Слежение за целями",
        subtitleRu = "Движущиеся объекты",
        rulesShortRu = "Запомните подсвеченные сферы, следите за ними во время движения и укажите их после остановки.",
        tutorialGoalRu = "Найдите все целевые сферы в каждом раунде после того, как они перемешаются с остальными.",
        tutorialControlRu = "После остановки сфер нажмите на те из них, которые светились в начале раунда.",
        tutorialTipRu = "Держите в фокусе условный треугольник или центр масс между нужными сферами, а не каждую по отдельности.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 602,
        unlockOrder = 18
    ),
    TANGRAM(
        id = "tangram",
        titleRu = "Танграм",
        subtitleRu = "Сборка силуэта",
        rulesShortRu = "Заполните светлый силуэт на сетке всеми цветными деталями без наложений.",
        tutorialGoalRu = "Закройте каждую клетку силуэта предложенными геометрическими фигурами.",
        tutorialControlRu = "Выберите фигуру внизу (нажмите кнопку поворота при необходимости) и коснитесь клетки силуэта для установки. Повторное нажатие на поставленную фигуру снимает её.",
        tutorialTipRu = "Начинайте размещение с самых крупных и несимметричных фигур.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 660,
        unlockOrder = 19
    ),
    BOUNCING_BALLS(
        id = "bouncing_balls",
        titleRu = "Прыгающие шары",
        subtitleRu = "Выше или ниже всех",
        rulesShortRu = "Следите за прыгающими шарами и быстро выберите тот, который прыгает выше или ниже других.",
        tutorialGoalRu = "В каждом раунде точно определите шар с максимальной или минимальной высотой отскока.",
        tutorialControlRu = "Прочитайте задание вверху («Выше всех» или «Ниже всех») и нажмите на соответствующий цветной шар внизу.",
        tutorialTipRu = "Следите за верхней точкой траектории — разница заметнее всего именно в пике прыжка.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 720,
        unlockOrder = 20
    ),
    MAHJONG(
        id = "mahjong",
        titleRu = "Маджонг",
        subtitleRu = "Разбор пирамиды",
        rulesShortRu = "Находите пары одинаковых свободных фишек, у которых открыта левая или правая сторона.",
        tutorialGoalRu = "Полностью разберите пирамиду фишек, удаляя совпадающие пары.",
        tutorialControlRu = "Нажмите последовательно на две доступные фишки с одинаковым символом и номером.",
        tutorialTipRu = "В первую очередь снимайте верхние слои и крайние фишки, блокирующие остальные.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 782,
        unlockOrder = 21
    ),
    SHIKAKU(
        id = "shikaku",
        titleRu = "Сикаку",
        subtitleRu = "Прямоугольники",
        rulesShortRu = "Разделите всё поле на прямоугольники так, чтобы каждый содержал ровно одно число, равное его площади.",
        tutorialGoalRu = "Покройте всю сетку прямоугольниками без пропусков и пересечений.",
        tutorialControlRu = "Проведите пальцем от одного угла прямоугольника к противоположному. Нажмите на готовый прямоугольник, чтобы удалить его.",
        tutorialTipRu = "Числа в углах и простые числа вроде 5 или 7 часто имеют только один вариант формы.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 846,
        unlockOrder = 22
    ),
    MENTAL_CHAIN(
        id = "mental_chain",
        titleRu = "Цепочка в уме",
        subtitleRu = "Пошаговый счёт",
        rulesShortRu = "Удерживайте промежуточный результат в уме, пока на экране по очереди появляются действия.",
        tutorialGoalRu = "Безошибочно пройдите серию арифметических цепочек и выберите правильный итог.",
        tutorialControlRu = "Запоминайте стартовое число, выполняйте каждое действие в уме и выберите итог в конце цепочки.",
        tutorialTipRu = "Проговаривайте промежуточную сумму после каждого шага про себя — так она не стирается следующим знаком.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 912,
        unlockOrder = 23
    ),
    MOLECULES(
        id = "molecules",
        titleRu = "Молекулы",
        subtitleRu = "Связи атомов",
        rulesShortRu = "Соединяйте соседние по горизонтали или вертикали молекулы мостиками так, чтобы число связей совпадало с цифрой на молекуле.",
        tutorialGoalRu = "Подберите нужное число связей для каждой молекулы и объедините их в единую сеть.",
        tutorialControlRu = "Нажмите на одну молекулу, затем на соседнюю по строке или столбцу: 1 клик — одинарная связь, 2 — двойная, 3 — сброс.",
        tutorialTipRu = "Угловые молекулы со значением 4 сразу требуют по две связи к каждому из двух соседей.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 980,
        unlockOrder = 24
    ),
    STROOP_SPRINT(
        id = "stroop_sprint",
        titleRu = "Ловушка цвета",
        subtitleRu = "Тест Струпа",
        rulesShortRu = "Выбирайте цвет чернил, которым написано слово, игнорируя смысл самого текста.",
        tutorialGoalRu = "Ответьте на всю серию карточек, определяя именно цвет шрифта.",
        tutorialControlRu = "Нажмите кнопку с названием цвета чернил, не поддаваясь значению написанного слова.",
        tutorialTipRu = "Смотрите на одну букву в центре слова — так мозг меньше читает текст.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 1050,
        unlockOrder = 25
    ),
    ODD_ONE_OUT(
        id = "odd_one_out",
        titleRu = "Зоркий глаз",
        subtitleRu = "Поиск отличий",
        rulesShortRu = "Найдите на поле единственный символ, отличающийся формой, поворотом или оттенком.",
        tutorialGoalRu = "В каждом раунде найдите единственную лишнюю плитку на сетке.",
        tutorialControlRu = "Нажмите на плитку, которая отличается от всех остальных.",
        tutorialTipRu = "Сканируйте сетку построчно или расфокусированным взглядом — отличие вспыхивает само.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 1122,
        unlockOrder = 26
    ),
    LOGIC_SCALES(
        id = "logic_scales",
        titleRu = "Весы логики",
        subtitleRu = "Сравнение выражений",
        rulesShortRu = "Определите, какая чаша весов тяжелее, или выберите равенство.",
        tutorialGoalRu = "Быстро оцените выражения на левой и правой чашах и выберите верный знак.",
        tutorialControlRu = "Нажмите кнопку «Левая тяжелее», «Равны» или «Правая тяжелее».",
        tutorialTipRu = "Сравнивайте разницы чисел или сокращайте одинаковые слагаемые, не пересчитывая всё до конца.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 1196,
        unlockOrder = 27
    ),
    SEQUENCE_MEMORY(
        id = "sequence_memory",
        titleRu = "Импульс памяти",
        subtitleRu = "Световые цепи",
        rulesShortRu = "Запомните порядок вспышек на матрице и точно воспроизведите цепочку.",
        tutorialGoalRu = "Повторите всю последовательность вспышек без единой ошибки.",
        tutorialControlRu = "Дождитесь показа импульсов и нажимайте плитки в том же порядке.",
        tutorialTipRu = "Проговаривайте позиции вслух или про себя по ритму.",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 1272,
        unlockOrder = 28
    ),
    ZONE_HOLD(
        id = "zone_hold",
        titleRu = "Удержание в зоне",
        subtitleRu = "Контроль траектории",
        rulesShortRu = "Удерживайте маркер внутри движущегося энергетического кольца до полной зарядки.",
        tutorialGoalRu = "Заполните шкалу удержания до 100% за отведённое время, не давая маркеру выходить за пределы зоны.",
        tutorialControlRu = "Перемещайте маркер касанием/перетаскиванием по арене или плавным джойстиком внизу экрана.",
        tutorialTipRu = "Предвосхищайте плавные повороты цели, удерживая маркер ближе к центру светящегося круга.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 1350,
        unlockOrder = 29
    ),
    COUNT_TARGETS(
        id = "count_targets",
        titleRu = "Точный подсчёт",
        subtitleRu = "Подсчёт символов",
        rulesShortRu = "Быстро посчитайте, сколько заданных фигур находится на экране среди отвлекающих.",
        tutorialGoalRu = "Укажите точное количество целевых символов на поле.",
        tutorialControlRu = "Сосчитайте все экземпляры образца сверху и выберите правильное число внизу.",
        tutorialTipRu = "Считайте группами по 2–3 фигуры сверху вниз, чтобы не сбиться.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 1430,
        unlockOrder = 30
    ),
    NUMBER_SEQUENCE(
        id = "number_sequence",
        titleRu = "Числовой код",
        subtitleRu = "Закономерности",
        rulesShortRu = "Вычислите логику числового ряда и выберите пропущенное число.",
        tutorialGoalRu = "Найдите правило последовательности (разность, шаг, умножение) и подставьте недостающий элемент.",
        tutorialControlRu = "Нажмите на один из четырёх вариантов числа в нижней панели.",
        tutorialTipRu = "Проверьте разность между соседними числами — в 80% случаев закономерность видна сразу.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 1512,
        unlockOrder = 31
    ),
    QUICK_COMPARE(
        id = "quick_compare",
        titleRu = "Больше-меньше",
        subtitleRu = "Скорость оценки",
        rulesShortRu = "Мгновенно сравните две величины и нажмите правильный знак: <, = или >.",
        tutorialGoalRu = "Пройдите серию быстрых сравнений раньше окончания таймера.",
        tutorialControlRu = "Нажмите кнопку «<», «=» или «>» между двумя выражениями.",
        tutorialTipRu = "Приблизительная оценка порядка чисел часто быстрее точного умножения.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 1596,
        unlockOrder = 32
    ),
    NUMBER_FLASH(
        id = "number_flash",
        titleRu = "Код памяти",
        subtitleRu = "Вспышка цифр",
        rulesShortRu = "Запомните число, показанное на несколько мгновений, и введите его без ошибок.",
        tutorialGoalRu = "Воспроизведите последовательность цифр после её исчезновения.",
        tutorialControlRu = "После скрытия кода наберите его на цифровой клавиатуре и подтвердите.",
        tutorialTipRu = "Группируйте длинные коды по 2–3 цифры (например, 48-15-9).",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 1682,
        unlockOrder = 33
    ),
    AGILITY_CATCH(
        id = "agility_catch",
        titleRu = "Ловец сфер",
        subtitleRu = "Точность реакции",
        rulesShortRu = "Успевайте нажимать на целевые импульсы до их исчезновения и избегайте красных ловушек.",
        tutorialGoalRu = "Соберите нужное число зелёных/цветных целей, не задевая красные ловушки.",
        tutorialControlRu = "Быстро нажимайте на появляющиеся целевые круги на поле.",
        tutorialTipRu = "Удерживайте взгляд в центре арены, чтобы одинаково быстро реагировать на все края.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 1770,
        unlockOrder = 34
    ),
    SYMBOL_HUNTER(
        id = "symbol_hunter",
        titleRu = "Фильтр целей",
        subtitleRu = "Выбор по образцу",
        rulesShortRu = "Отметьте все плитки, совпадающие с целевым символом, избегая лишних нажатий.",
        tutorialGoalRu = "Найдите и выделите все копии эталонного знака на матрице.",
        tutorialControlRu = "Нажимайте на совпадающие с образцом плитки поля.",
        tutorialTipRu = "Ориентируйтесь на ключевую форму контура, чтобы не перепутать похожие значки.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 1860,
        unlockOrder = 35
    ),
    GRID_MEMORY(
        id = "grid_memory",
        titleRu = "Матрица узора",
        subtitleRu = "Зрительный след",
        rulesShortRu = "Запомните расположение подсвеченных клеток и воспроизведите весь узор по памяти.",
        tutorialGoalRu = "Отметьте все клетки узора после окончания фазы запоминания.",
        tutorialControlRu = "Когда подсветка погаснет, коснитесь нужных клеток и нажмите «Проверить».",
        tutorialTipRu = "Представляйте клетки как единый силуэт или созвездие.",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 1952,
        unlockOrder = 36
    ),
    CIRCUIT_LINK(
        id = "circuit_link",
        titleRu = "Энергоцепь",
        subtitleRu = "Соединение линии",
        rulesShortRu = "Поворачивайте сегменты пути, чтобы соединить источник с приёмником.",
        tutorialGoalRu = "Постройте непрерывную линию энергии от левого входа к правому приёмнику.",
        tutorialControlRu = "Нажмите на любой сегмент сети, чтобы повернуть его на 90°.",
        tutorialTipRu = "Выстраивайте цепь поэтапно от источника к приёмнику.",
        domain = CognitiveDomain.LOGIC,
        requiredStarsToUnlock = 2046,
        unlockOrder = 37
    ),
    FAST_SORT(
        id = "fast_sort",
        titleRu = "Сортировка",
        subtitleRu = "Порядок на скорость",
        rulesShortRu = "Нажимайте числа на экране строго по возрастанию быстрее таймера.",
        tutorialGoalRu = "Последовательно нажмите все числа от наименьшего к наибольшему.",
        tutorialControlRu = "Касайтесь плиток в порядке возрастания чисел.",
        tutorialTipRu = "Пока нажимаете текущее число, боковым зрением уже ищите следующее.",
        domain = CognitiveDomain.SPEED,
        requiredStarsToUnlock = 2142,
        unlockOrder = 38
    ),
    REFLEX_SIGNAL(
        id = "reflex_signal",
        titleRu = "Сигнал старта",
        subtitleRu = "Мгновенный отклик",
        rulesShortRu = "Дождитесь зелёного сигнала и нажмите как можно быстрее, не попадаясь на ложные цвета.",
        tutorialGoalRu = "Покажите минимальное время реакции в серии стартов без фальстартов.",
        tutorialControlRu = "Нажмите на центральный индикатор сразу после появления зелёного сигнала «ЖМИ!».",
        tutorialTipRu = "Не торопитесь на жёлтый или красный цвет — фальстарт снижает рейтинг.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 2240,
        unlockOrder = 39
    ),
    SHADOW_MATCH(
        id = "shadow_match",
        titleRu = "Тень фигуры",
        subtitleRu = "Поиск проекции",
        rulesShortRu = "Сопоставьте эталонную фигуру и её поворот с правильной тенью среди вариантов.",
        tutorialGoalRu = "Выберите тень, точно совпадающую с повернутым эталоном.",
        tutorialControlRu = "Нажмите на правильный вариант тени в нижней части экрана.",
        tutorialTipRu = "Проверяйте положение выступающих углов относительно центра фигуры.",
        domain = CognitiveDomain.ATTENTION,
        requiredStarsToUnlock = 2340,
        unlockOrder = 40
    ),
    MISSING_ITEM(
        id = "missing_item",
        titleRu = "Что пропало?",
        subtitleRu = "Поиск исчезнувшего",
        rulesShortRu = "Запомните набор символов, затем укажите символ, который исчез с экрана.",
        tutorialGoalRu = "Определите пропавший элемент в каждом раунде.",
        tutorialControlRu = "После исчезновения одного предмета выберите его среди предложенных вариантов.",
        tutorialTipRu = "Связывайте символы в короткую историю, чтобы сразу заметить пробел.",
        domain = CognitiveDomain.MEMORY,
        requiredStarsToUnlock = 2442,
        unlockOrder = 41
    ),
    ORBIT_TAP(
        id = "orbit_tap",
        titleRu = "Точный импульс",
        subtitleRu = "Тайминг орбиты",
        rulesShortRu = "Нажимайте кнопку ровно в тот момент, когда бегущий маркер входит в целевую дугу.",
        tutorialGoalRu = "Попадите в подсвеченный сектор орбиты заданное число раз.",
        tutorialControlRu = "Нажмите большую кнопку «ИМПУЛЬС» внизу в нужную долю секунды.",
        tutorialTipRu = "Ловите ритм вращения и нажимайте за мгновение до входа маркера в зону.",
        domain = CognitiveDomain.AGILITY,
        requiredStarsToUnlock = 2546,
        unlockOrder = 42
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

data class WeeklyDomainChartData(
    val domain: CognitiveDomain,
    val dailyCumulativeProgress: List<Int>,
    val dailyGains: List<Int>,
    val totalWeeklyGain: Int,
    val weeklySessionsCount: Int,
    val currentDayIndex: Int
)

data class BlitzDailyLeaderboardRow(
    val dateKey: String,
    val displayDate: String,
    val attemptsCount: Int,
    val bestScore: Int,
    val bestRounds: Int,
    val bestCombo: Int,
    val isToday: Boolean,
    val isOverallRecord: Boolean = false
)

data class DailyTrainingStatus(
    val todayDateKey: String,
    val completedToday: Boolean,
    val currentStreak: Int,
    val totalCompletedDays: Int,
    val todayScore: Int,
    val todayStageGames: List<GameType>
)
