package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.BlitzDailyLeaderboardRow
import com.example.domain.model.GameLevelStats
import com.example.domain.model.GameType
import com.example.domain.model.WeeklyDomainChartData
import com.example.ui.HubUiState
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CognitiveRadarChart
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.StarsRow
import com.example.ui.components.icon
import com.example.ui.components.levelTierLabel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeuroAmber
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.StarGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DomainsScreen(
    hubState: HubUiState,
    onOpenGameLevels: (GameType) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AutoResizeText(
                    text = "Разделы тренировки",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "5 когнитивных разделов • по 50 уровней в каждой игре",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(hubState.domainStats, key = { it.domain.id }) { stats ->
            val domain = stats.domain
            val accent = domain.accentColor
            val unlockedGames = hubState.gameSummaries.filter { it.game.domain == domain && it.isGameUnlocked }
            val unlockedLevelsTotal = unlockedGames.size * 50

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = domain.icon(),
                                contentDescription = domain.titleRu,
                                tint = accent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            AutoResizeText(
                                text = domain.titleRu,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = domain.descriptionRu,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${stats.indexScore}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = accent,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = {
                            if (unlockedLevelsTotal > 0) {
                                (stats.completedLevels / unlockedLevelsTotal.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.16f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AutoResizeText(
                            text = "Доступно игр: ${stats.unlockedGamesCount}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        AutoResizeText(
                            text = "Пройдено ур.: ${stats.completedLevels}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "★ ${stats.earnedStars}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StarGold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (unlockedGames.isEmpty()) {
                        Text(
                            text = "Игры этого раздела откроются по мере набора звёзд.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            unlockedGames.forEach { summary ->
                                Surface(
                                    onClick = { onOpenGameLevels(summary.game) },
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("domain_game_${summary.game.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = summary.game.icon(),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        AutoResizeText(
                                            text = "${summary.game.titleRu} (${summary.highestUnlockedLevel}/50)",
                                            style = MaterialTheme.typography.labelLarge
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

@Composable
fun StatsScreen(
    hubState: HubUiState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            AutoResizeText(
                text = "Профиль интеллекта",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AutoResizeText(
                        text = "Когнитивный баланс",
                        style = MaterialTheme.typography.titleMedium
                    )
                    CognitiveRadarChart(
                        domainStats = hubState.domainStats,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    title = "Профиль",
                    value = "Ур. ${hubState.profileProgress.profileLevel}",
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    title = "Звёзды",
                    value = "${hubState.totalStars}",
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    title = "Уровни",
                    value = "${hubState.totalCompletedLevels}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AutoResizeText(
                    text = "Динамика улучшений по дням",
                    style = MaterialTheme.typography.titleLarge
                )
                AutoResizeText(
                    text = "Неделя Пн–Вс • обнуление каждый понедельник в 00:00 МСК",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(hubState.weeklyDomainCharts, key = { it.domain.id }) { chart ->
            DomainWeeklyImprovementCard(chart = chart)
        }

        item {
            BlitzLeaderboardCard(rows = hubState.blitzLeaderboard)
        }
    }
}

@Composable
private fun BlitzLeaderboardCard(rows: List<BlitzDailyLeaderboardRow>) {
    val bestScore = rows.maxOfOrNull { it.bestScore } ?: 0
    val bestRounds = rows.maxOfOrNull { it.bestRounds } ?: 0
    val daysCount = rows.size

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, NeuroAmber.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .testTag("blitz_leaderboard_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NeuroAmber.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = NeuroAmber,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    AutoResizeText(
                        text = "Таблица рекордов Блица",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    AutoResizeText(
                        text = "Статистика по дням участия (МСК)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AutoResizeText("Рекорд", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AutoResizeText(
                            "$bestScore",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = NeuroAmber
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AutoResizeText("Макс. раунд", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AutoResizeText(
                            "$bestRounds",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AutoResizeText("Дней", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AutoResizeText(
                            "$daysCount",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            if (rows.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Сыграйте в режим «Блиц выживание» на главном экране — здесь появится таблица лучших результатов по дням участия.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                // Header Row aligned with body rows
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "#",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(22.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                    AutoResizeText(
                        "Дата",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.3f)
                    )
                    AutoResizeText(
                        "Игр",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(0.55f)
                    )
                    AutoResizeText(
                        "Раунд",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1.05f)
                    )
                    AutoResizeText(
                        "Счёт",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.9f)
                    )
                }

                rows.forEachIndexed { index, row ->
                    val highlight = row.isOverallRecord || row.isToday
                    Surface(
                        color = when {
                            row.isOverallRecord -> StarGold.copy(alpha = 0.14f)
                            row.isToday -> NeuroEmerald.copy(alpha = 0.10f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AutoResizeText(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (row.isOverallRecord) StarGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(22.dp),
                                minFontSize = 9.sp
                            )
                            Column(
                                modifier = Modifier.weight(1.3f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                AutoResizeText(
                                    text = row.displayDate,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    minFontSize = 9.sp
                                )
                                if (row.isToday) {
                                    Surface(
                                        color = NeuroEmerald.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        AutoResizeText(
                                            text = "Сегодня",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeuroEmerald,
                                            minFontSize = 8.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            AutoResizeText(
                                text = "${row.attemptsCount}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.55f),
                                minFontSize = 9.sp
                            )
                            AutoResizeText(
                                text = "${row.bestRounds} (×${row.bestCombo})",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1.05f),
                                minFontSize = 8.sp
                            )
                            AutoResizeText(
                                text = "${row.bestScore}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (row.isOverallRecord) StarGold else NeuroAmber,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.9f),
                                minFontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

private val WEEKDAY_SHORT_RU = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

@Composable
private fun DomainWeeklyImprovementCard(chart: WeeklyDomainChartData) {
    val domain = chart.domain
    val accent = domain.accentColor
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val futureDotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    val surfaceColor = MaterialTheme.colorScheme.surface

    val visibleValues = chart.dailyCumulativeProgress.take(chart.currentDayIndex + 1)
    val maxY = (visibleValues.maxOrNull() ?: 0).coerceAtLeast(10)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
            .testTag("weekly_chart_${domain.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = domain.icon(),
                            contentDescription = domain.titleRu,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AutoResizeText(
                            text = domain.titleRu,
                            style = MaterialTheme.typography.titleMedium
                        )
                        AutoResizeText(
                            text = if (chart.weeklySessionsCount > 0) {
                                "Тренировок за неделю: ${chart.weeklySessionsCount}"
                            } else {
                                "Пока нет тренировок на этой неделе"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    AutoResizeText(
                        text = if (chart.totalWeeklyGain > 0) "+${chart.totalWeeklyGain}" else "0",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accent,
                        minFontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                val padH = 14.dp.toPx()
                val padTop = 12.dp.toPx()
                val padBottom = 10.dp.toPx()
                val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                // Horizontal dashed guide lines (0%, 50%, 100%)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                for (step in 0..2) {
                    val y = padTop + plotH * (step / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(padH, y),
                        end = Offset(size.width - padH, y),
                        strokeWidth = 1.5f,
                        pathEffect = if (step < 2) dashEffect else null
                    )
                }

                val stepX = plotW / 6f
                val activePoints = mutableListOf<Offset>()
                for (d in 0 until 7) {
                    val x = padH + d * stepX
                    if (d <= chart.currentDayIndex) {
                        val value = chart.dailyCumulativeProgress[d]
                        val ratio = (value.toFloat() / maxY.toFloat()).coerceIn(0f, 1f)
                        val y = padTop + plotH * (1f - ratio)
                        activePoints.add(Offset(x, y))
                    } else {
                        drawCircle(
                            color = futureDotColor,
                            radius = 3.5.dp.toPx(),
                            center = Offset(x, padTop + plotH)
                        )
                    }
                }

                if (activePoints.isNotEmpty()) {
                    // Area gradient under curve
                    val areaPath = Path().apply {
                        moveTo(activePoints.first().x, padTop + plotH)
                        activePoints.forEach { pt -> lineTo(pt.x, pt.y) }
                        lineTo(activePoints.last().x, padTop + plotH)
                        close()
                    }
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.02f)),
                            startY = padTop,
                            endY = padTop + plotH
                        )
                    )

                    // Trend line
                    if (activePoints.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(activePoints.first().x, activePoints.first().y)
                            for (i in 1 until activePoints.size) {
                                lineTo(activePoints[i].x, activePoints[i].y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = accent,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Day point markers
                    activePoints.forEachIndexed { idx, pt ->
                        val isToday = idx == chart.currentDayIndex
                        val hadGain = chart.dailyGains[idx] > 0
                        if (isToday) {
                            drawCircle(color = accent.copy(alpha = 0.22f), radius = 8.dp.toPx(), center = pt)
                        }
                        drawCircle(
                            color = if (hadGain || isToday) accent else surfaceColor,
                            radius = if (isToday) 4.5.dp.toPx() else 3.5.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = accent,
                            radius = if (isToday) 4.5.dp.toPx() else 3.5.dp.toPx(),
                            center = pt,
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                    }
                }
            }

            // Weekday labels + daily gains row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (d in 0 until 7) {
                    val isToday = d == chart.currentDayIndex
                    val gain = chart.dailyGains[d]
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AutoResizeText(
                            text = WEEKDAY_SHORT_RU[d],
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (d <= chart.currentDayIndex && gain > 0) {
                            AutoResizeText(
                                text = "+$gain",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = accent,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AutoResizeText(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            AutoResizeText(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelMapScreen(
    game: GameType,
    levels: List<GameLevelStats>,
    onBack: () -> Unit,
    onSelectLevel: (Int) -> Unit
) {
    BackHandler(onBack = onBack)

    val accent = game.domain.accentColor
    val isLevelsLoaded = levels.isNotEmpty()
    val completedCount = remember(levels) { levels.count { it.stars > 0 } }
    val earnedStars = remember(levels) { levels.sumOf { it.stars } }
    val nextLevel = remember(levels) { levels.lastOrNull { it.isUnlocked }?.level ?: 1 }

    // Lazy progressive reveal of tier sections so navigation transition stays silky smooth
    var visibleTierCount by remember(game.id) { mutableIntStateOf(0) }
    var headerStatsReady by remember(game.id) { mutableStateOf(false) }

    LaunchedEffect(game.id, isLevelsLoaded) {
        if (!isLevelsLoaded) return@LaunchedEffect
        // Let screen entry transition settle briefly before expanding heavy tier blocks
        if (!headerStatsReady) {
            kotlinx.coroutines.delay(140L)
            headerStatsReady = true
        }
        for (tierIdx in 1..5) {
            if (visibleTierCount < tierIdx) {
                visibleTierCount = tierIdx
                kotlinx.coroutines.delay(55L)
            }
        }
    }

    val tiers = remember {
        listOf(
            1..10 to "Этап 1 • Новичок (1–10)",
            11..20 to "Этап 2 • Практик (11–20)",
            21..30 to "Этап 3 • Эксперт (21–30)",
            31..40 to "Этап 4 • Мастер (31–40)",
            41..50 to "Этап 5 • Гроссмейстер (41–50)"
        )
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
                        modifier = Modifier.testTag("level_map_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                title = {
                    Column {
                        Text(game.titleRu, style = MaterialTheme.typography.titleLarge, maxLines = 1, softWrap = false)
                        Text(
                            text = if (headerStatsReady) {
                                "${game.domain.shortTitleRu} • $completedCount/50 ур."
                            } else {
                                game.domain.shortTitleRu
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                },
                actions = {
                    Row(
                        modifier = Modifier.padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = StarGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (headerStatsReady) "$earnedStars/150" else "•••",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(span = { GridItemSpan(5) }) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(game.rulesShortRu, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Нажмите на любой открытый уровень ниже, чтобы пройти или перепройти его на 3 ★.",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        AnimatedContent(
                            targetState = headerStatsReady,
                            transitionSpec = {
                                fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(150))
                            },
                            label = "tier_button_lazy_load"
                        ) { ready ->
                            if (!ready) {
                                Surface(
                                    color = accent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        AutoResizeText(
                                            text = "Загрузка прогресса уровней...",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = accent
                                        )
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { onSelectLevel(nextLevel) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("continue_level_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = CompactButtonPadding
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    AutoResizeText(
                                        text = "Уровень $nextLevel • ${levelTierLabel(nextLevel)}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (visibleTierCount == 0) {
                item(span = { GridItemSpan(5) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.58f)
                                .height(18.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            repeat(5) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.92f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                )
                            }
                        }
                    }
                }
            } else {
                tiers.take(visibleTierCount).forEachIndexed { idx, (range, label) ->
                    item(key = "tier_header_$idx", span = { GridItemSpan(5) }) {
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                expandVertically(tween(260, easing = FastOutSlowInEasing))
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                    }
                    val tierItems = levels.filter { it.level in range }
                    items(tierItems, key = { it.level }) { item ->
                        val bgColor = when {
                            item.stars > 0 -> accent.copy(alpha = 0.20f)
                            item.isUnlocked -> MaterialTheme.colorScheme.surface
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                        val borderColor = when {
                            item.level == nextLevel -> accent
                            item.stars > 0 -> accent.copy(alpha = 0.55f)
                            item.isUnlocked -> MaterialTheme.colorScheme.outline
                            else -> Color.Transparent
                        }

                        Box(
                            modifier = Modifier
                                .aspectRatio(0.92f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgColor)
                                .border(if (item.level == nextLevel) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                                .clickable(enabled = item.isUnlocked) { onSelectLevel(item.level) }
                                .testTag("level_tile_${item.level}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!item.isUnlocked) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Уровень ${item.level} заблокирован",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${item.level}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${item.level}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    StarsRow(stars = item.stars, starSize = 12.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
