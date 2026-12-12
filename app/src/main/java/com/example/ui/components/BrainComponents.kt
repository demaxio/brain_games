package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.example.domain.model.CognitiveDomain
import com.example.domain.model.DomainStats
import com.example.domain.model.GameType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StarGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val CompactButtonPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)

@Composable
fun AutoResizeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    minFontSize: TextUnit = 8.sp
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val baseSize = if (style.fontSize.isSpecified) style.fontSize else 14.sp
    var resizedStyle by remember(text, style, fontWeight, maxLines, screenWidthDp) {
        mutableStateOf(
            if (fontWeight != null) style.copy(fontSize = baseSize, fontWeight = fontWeight)
            else style.copy(fontSize = baseSize)
        )
    }
    var readyToDraw by remember(text, style, fontWeight, maxLines, screenWidthDp) { mutableStateOf(false) }

    Text(
        text = text,
        color = color,
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Clip,
        textAlign = textAlign,
        style = resizedStyle,
        onTextLayout = { result ->
            if (result.didOverflowWidth || result.didOverflowHeight) {
                val cur = resizedStyle.fontSize
                val next = cur * 0.88f
                if (next >= minFontSize) {
                    resizedStyle = resizedStyle.copy(fontSize = next)
                } else {
                    if (cur != minFontSize) {
                        resizedStyle = resizedStyle.copy(fontSize = minFontSize)
                    }
                    readyToDraw = true
                }
            } else {
                readyToDraw = true
            }
        },
        modifier = modifier.drawWithContent {
            if (readyToDraw) {
                drawContent()
            }
        }
    )
}

fun CognitiveDomain.icon(): ImageVector = when (this) {
    CognitiveDomain.LOGIC -> Icons.Filled.Psychology
    CognitiveDomain.ATTENTION -> Icons.Filled.Visibility
    CognitiveDomain.MEMORY -> Icons.Filled.Memory
    CognitiveDomain.SPEED -> Icons.Filled.Speed
    CognitiveDomain.AGILITY -> Icons.Filled.TouchApp
}

fun GameType.icon(): ImageVector = when (this) {
    GameType.SUDOKU -> Icons.Filled.GridOn
    GameType.WORD_CONNECT -> Icons.Filled.Spellcheck
    GameType.LOGIC_SCALES -> Icons.Filled.Balance
    GameType.SHIKAKU -> Icons.Filled.Dashboard
    GameType.NUMBER_SEQUENCE -> Icons.Filled.Numbers
    GameType.CIRCUIT_LINK -> Icons.Filled.Cable
    GameType.CONNECT_DOTS -> Icons.Filled.Timeline
    GameType.BLOCK_ESCAPE -> Icons.Filled.OpenWith
    GameType.MOLECULES -> Icons.Filled.Science
    GameType.PIPES -> Icons.Filled.Loop
    GameType.ARROWS -> Icons.AutoMirrored.Filled.TrendingFlat
    GameType.SCHULTE_TABLE -> Icons.Filled.FilterCenterFocus
    GameType.TRACK_TARGETS -> Icons.Filled.Radar
    GameType.TANGRAM -> Icons.Filled.Extension
    GameType.MATCH_THREE -> Icons.Filled.ViewModule
    GameType.MAHJONG -> Icons.Filled.Layers
    GameType.ODD_ONE_OUT -> Icons.Filled.Visibility
    GameType.COUNT_TARGETS -> Icons.Filled.FilterCenterFocus
    GameType.SYMBOL_HUNTER -> Icons.Filled.Radar
    GameType.SHADOW_MATCH -> Icons.Filled.Wallpaper
    GameType.PAIR_MATCH -> Icons.Filled.Extension
    GameType.MEMORY_TRAIL -> Icons.AutoMirrored.Filled.DirectionsWalk
    GameType.SEQUENCE_MEMORY -> Icons.Filled.Memory
    GameType.NUMBER_FLASH -> Icons.Filled.Pin
    GameType.GRID_MEMORY -> Icons.Filled.GridView
    GameType.MISSING_ITEM -> Icons.Filled.QuestionMark
    GameType.SPEED_MATH -> Icons.Filled.Calculate
    GameType.BLOCK_FIT -> Icons.Filled.GridView
    GameType.SORTER -> Icons.AutoMirrored.Filled.CompareArrows
    GameType.MENTAL_CHAIN -> Icons.Filled.Calculate
    GameType.STROOP_SPRINT -> Icons.Filled.Palette
    GameType.BOUNCING_BALLS -> Icons.Filled.SportsBasketball
    GameType.QUICK_COMPARE -> Icons.AutoMirrored.Filled.CompareArrows
    GameType.FAST_SORT -> Icons.AutoMirrored.Filled.Sort
    GameType.ANTIX -> Icons.Filled.Route
    GameType.ROPE_UNTANGLE -> Icons.Filled.Hub
    GameType.ZONE_HOLD -> Icons.Filled.Radar
    GameType.AGILITY_CATCH -> Icons.Filled.TouchApp
    GameType.MAZE_RUNNER -> Icons.Filled.Explore
    GameType.REFLEX_SIGNAL -> Icons.Filled.Traffic
    GameType.ORBIT_TAP -> Icons.Filled.Radar
}

fun levelTierLabel(level: Int): String = when (level) {
    in 1..26 -> "Лёгкий"
    in 27..54 -> "Средний"
    else -> "Сложный"
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return "%02d:%02d".format(mins, secs)
}

@Composable
fun AlignedDPad(
    accentColor: Color,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 54.dp,
    gap: Dp = 14.dp,
    tagPrefix: String = "dpad"
) {
    val btnColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        // Top row: Up centered
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.size(buttonSize))
            FilledTonalIconButton(
                onClick = onUp,
                colors = btnColors,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .size(buttonSize)
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .testTag("${tagPrefix}_up")
            ) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Вверх", modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.size(buttonSize))
        }

        // Middle row: Left, Center indicator, Right
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onLeft,
                colors = btnColors,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .size(buttonSize)
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .testTag("${tagPrefix}_left")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Влево",
                    modifier = Modifier.size(30.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }

            FilledTonalIconButton(
                onClick = onRight,
                colors = btnColors,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .size(buttonSize)
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .testTag("${tagPrefix}_right")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Вправо",
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        // Bottom row: Down centered
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.size(buttonSize))
            FilledTonalIconButton(
                onClick = onDown,
                colors = btnColors,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .size(buttonSize)
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .testTag("${tagPrefix}_down")
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Вниз", modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.size(buttonSize))
        }
    }
}

@Composable
fun StarsRow(
    stars: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 18.dp
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..3) {
            Icon(
                imageVector = if (i <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (i <= stars) StarGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun CognitiveRadarChart(
    domainStats: List<DomainStats>,
    modifier: Modifier = Modifier
) {
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurface
    val orderedDomains = CognitiveDomain.entries
    val values = orderedDomains.map { dom ->
        val score = domainStats.firstOrNull { it.domain == dom }?.indexScore ?: 0
        (score / 1000f).coerceIn(0.08f, 1f)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(210.dp)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = (minOf(size.width, size.height) / 2f) * 0.86f
                val sides = orderedDomains.size
                val startAngle = -PI / 2.0

                for (ring in 1..4) {
                    val r = radius * (ring / 4f)
                    val ringPath = Path()
                    for (i in 0 until sides) {
                        val angle = startAngle + (2.0 * PI * i / sides)
                        val pt = Offset(
                            center.x + (r * cos(angle)).toFloat(),
                            center.y + (r * sin(angle)).toFloat()
                        )
                        if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                    }
                    ringPath.close()
                    drawPath(ringPath, color = outlineColor, style = Stroke(width = 1.5f))
                }

                for (i in 0 until sides) {
                    val angle = startAngle + (2.0 * PI * i / sides)
                    val end = Offset(
                        center.x + (radius * cos(angle)).toFloat(),
                        center.y + (radius * sin(angle)).toFloat()
                    )
                    drawLine(outlineColor, center, end, strokeWidth = 1.5f)
                }

                val dataPath = Path()
                val pts = mutableListOf<Offset>()
                for (i in 0 until sides) {
                    val angle = startAngle + (2.0 * PI * i / sides)
                    val r = radius * values[i]
                    val pt = Offset(
                        center.x + (r * cos(angle)).toFloat(),
                        center.y + (r * sin(angle)).toFloat()
                    )
                    pts.add(pt)
                    if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
                }
                dataPath.close()
                drawPath(dataPath, color = primaryColor.copy(alpha = 0.28f))
                drawPath(
                    dataPath,
                    color = primaryColor,
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )

                pts.forEachIndexed { idx, pt ->
                    val domColor = orderedDomains[idx].accentColor
                    drawCircle(color = domColor, radius = 8f, center = pt)
                    drawCircle(color = labelColor, radius = 3.5f, center = pt)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            orderedDomains.forEach { dom ->
                val score = domainStats.firstOrNull { it.domain == dom }?.indexScore ?: 0
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dom.accentColor)
                    )
                    Spacer(Modifier.height(4.dp))
                    AutoResizeText(
                        text = dom.shortTitleRu,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    AutoResizeText(
                        text = "$score",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

val LocalGameRestart = staticCompositionLocalOf<(() -> Unit)?> { null }
val LocalGameRestartCount = compositionLocalOf { 0 }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamePlayScaffold(
    game: GameType,
    level: Int,
    elapsedMs: Long,
    score: Int,
    statusBadge: String? = null,
    onBack: () -> Unit,
    onRestart: () -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val hardRestart = LocalGameRestart.current
    var showHelp by remember { mutableStateOf(false) }

    BackHandler(enabled = showHelp) {
        showHelp = false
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
                        modifier = Modifier.testTag("game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },
                title = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AutoResizeText(
                                text = game.titleRu,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                color = game.domain.accentColor.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Ур.$level/${game.maxLevels}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = game.domain.accentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatDuration(elapsedMs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "Счёт: $score",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (statusBadge != null) {
                                AutoResizeText(
                                    text = statusBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = game.domain.accentColor,
                                    minFontSize = 7.sp,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showHelp = true },
                        modifier = Modifier.testTag("game_help_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Правила")
                    }
                    IconButton(
                        onClick = {
                            if (hardRestart != null) {
                                hardRestart()
                            } else {
                                onRestart()
                            }
                        },
                        modifier = Modifier.testTag("game_restart_button")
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
            content(
                Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            )
        }
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(game.icon(), contentDescription = null, tint = game.domain.accentColor)
                    AutoResizeText("${game.titleRu} — Обучение")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TutorialSectionBlock("Цель игры", game.tutorialGoalRu, game.domain.accentColor)
                    TutorialSectionBlock("Управление", game.tutorialControlRu, game.domain.accentColor)
                    TutorialSectionBlock("Совет на 3 ★", game.tutorialTipRu, StarGold)
                    Text(
                        "Раздел: ${game.domain.titleRu} • Уровень $level/${game.maxLevels} (${levelTierLabel(level)})",
                        style = MaterialTheme.typography.labelMedium,
                        color = game.domain.accentColor
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelp = false }) {
                    Text("Понятно", maxLines = 1, softWrap = false)
                }
            }
        )
    }
}

@Composable
private fun TutorialSectionBlock(
    heading: String,
    body: String,
    accentColor: Color
) {
    Surface(
        color = accentColor.copy(alpha = 0.09f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun GameTutorialGateScreen(
    game: GameType,
    level: Int,
    onStartGame: () -> Unit,
    onBack: () -> Unit
) {
    val accent = game.domain.accentColor
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .border(1.5.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = game.icon(),
                            contentDescription = game.titleRu,
                            tint = accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AutoResizeText(
                            text = "Обучение: ${game.titleRu}",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        AutoResizeText(
                            text = "${game.domain.titleRu} • Уровень $level",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                    }
                }

                TutorialSectionBlock("Цель игры", game.tutorialGoalRu, accent)
                TutorialSectionBlock("Как управлять", game.tutorialControlRu, accent)
                TutorialSectionBlock("Как получить 3 ★", game.tutorialTipRu, StarGold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("tutorial_back_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        AutoResizeText("К уровням")
                    }
                    Button(
                        onClick = onStartGame,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("tutorial_start_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        AutoResizeText("Начать игру")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
fun LevelResultOverlay(
    won: Boolean,
    stars: Int,
    score: Int,
    durationMs: Long,
    level: Int,
    maxLevels: Int = 80,
    accentColor: Color,
    message: String? = null,
    onNextLevel: () -> Unit,
    onRetry: () -> Unit,
    onExitToMap: () -> Unit
) {
    val hardRestart = LocalGameRestart.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val backdropAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "result_backdrop"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "result_card_scale"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f * backdropAlpha))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                    alpha = backdropAlpha
                }
                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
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
                Text(
                    text = if (won) "Уровень $level пройден!" else "Попробуйте снова",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    color = if (won) accentColor else MaterialTheme.colorScheme.error
                )

                if (won) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..3) {
                            val earned = i <= stars
                            val starAnim = remember(i) { Animatable(if (earned) 0.4f else 1f) }
                            LaunchedEffect(visible, i) {
                                if (visible && earned) {
                                    kotlinx.coroutines.delay((i - 1) * 90L)
                                    starAnim.animateTo(
                                        1f,
                                        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (earned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = if (earned) StarGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .size(36.dp)
                                    .graphicsLayer {
                                        scaleX = starAnim.value
                                        scaleY = starAnim.value
                                    }
                            )
                        }
                    }
                }

                if (!message.isNullOrBlank()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "СЧЁТ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "$score",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "ВРЕМЯ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = formatDuration(durationMs),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (won && level < maxLevels) {
                    Button(
                        onClick = onNextLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("next_level_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        AutoResizeText("Уровень ${level + 1}")
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onExitToMap,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("back_to_levels_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        AutoResizeText("Уровни")
                    }
                    Button(
                        onClick = {
                            if (hardRestart != null) {
                                hardRestart()
                            } else {
                                onRetry()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("retry_level_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (won) MaterialTheme.colorScheme.surfaceVariant else accentColor,
                            contentColor = if (won) MaterialTheme.colorScheme.onSurface else Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        AutoResizeText("Заново")
                    }
                }
            }
        }
    }
}
