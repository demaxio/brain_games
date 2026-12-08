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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import com.example.domain.model.DailyTrainingStatus
import com.example.domain.model.GameType
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.formatDuration
import com.example.ui.components.icon
import com.example.ui.games.GameScreenDispatcher
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroIndigo
import com.example.ui.theme.StarGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyTrainingScreen(
    dailyStatus: DailyTrainingStatus,
    onBack: () -> Unit,
    onStageGameResult: (GameType, Int, Int, Int, Long) -> Unit,
    onCompleteDaily: (stagesCompleted: Int, totalScore: Int, starsEarned: Int, durationMs: Long) -> Unit
) {
    BackHandler(onBack = onBack)

    val stages = remember(dailyStatus.todayDateKey) {
        dailyStatus.todayStageGames.ifEmpty {
            listOf(GameType.SUDOKU, GameType.MATCH_THREE, GameType.SPEED_MATH, GameType.ANTIX)
        }
    }

    var started by remember { mutableStateOf(false) }
    var stageIdx by remember { mutableIntStateOf(0) }
    var totalScore by remember { mutableIntStateOf(0) }
    var totalStars by remember { mutableIntStateOf(0) }
    var totalDurationMs by remember { mutableLongStateOf(0L) }
    var stageWon by remember { mutableStateOf(false) }
    var completedAll by remember { mutableStateOf(false) }
    var completionRecorded by remember { mutableStateOf(false) }
    val recordedStageIndices = remember { mutableSetOf<Int>() }

    fun finishOrAdvance() {
        stageWon = false
        if (stageIdx + 1 >= stages.size) {
            completedAll = true
            if (!completionRecorded) {
                completionRecorded = true
                onCompleteDaily(stages.size, totalScore, totalStars, totalDurationMs)
            }
        } else {
            stageIdx++
        }
    }

    if (!started && !completedAll) {
        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("daily_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    },
                    title = {
                        AutoResizeText(
                            text = "Тренировка дня",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .border(1.5.dp, NeuroIndigo.copy(alpha = 0.4f), RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NeuroIndigo.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarToday,
                                    contentDescription = null,
                                    tint = NeuroIndigo,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                AutoResizeText(
                                    text = "Программа на сегодня",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                AutoResizeText(
                                    text = "4 этапа из разных когнитивных разделов",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = StarGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = StarGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${dailyStatus.currentStreak} дн.",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = StarGold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (dailyStatus.completedToday) {
                            Surface(
                                color = NeuroEmerald.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = NeuroEmerald)
                                    AutoResizeText(
                                        text = "Сегодняшняя тренировка уже выполнена (лучший счёт: ${dailyStatus.todayScore})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NeuroEmerald
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stages.forEachIndexed { idx, g ->
                                val stageLevel = 2 + idx * 2
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(g.domain.accentColor.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = g.icon(),
                                                contentDescription = null,
                                                tint = g.domain.accentColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            AutoResizeText(
                                                text = "Этап ${idx + 1}: ${g.titleRu}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            AutoResizeText(
                                                text = "${g.domain.shortTitleRu} • Уровень $stageLevel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { started = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("daily_start_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeuroIndigo),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = CompactButtonPadding
                        ) {
                            AutoResizeText(
                                text = if (dailyStatus.completedToday) "Пройти тренировку ещё раз" else "Начать тренировку дня"
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        }
        return
    }

    if (completedAll) {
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
                    .widthIn(max = 460.dp)
                    .border(1.5.dp, NeuroEmerald.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(NeuroEmerald.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = NeuroEmerald,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    AutoResizeText(
                        text = "Тренировка дня завершена!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NeuroEmerald,
                        textAlign = TextAlign.Center
                    )
                    AutoResizeText(
                        text = "Пройдено этапов: ${stages.size}/${stages.size} • Серия дней: ${(dailyStatus.currentStreak).coerceAtLeast(1)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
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
                                Text(
                                    "$totalScore",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("ЗВЁЗДЫ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = StarGold, modifier = Modifier.size(18.dp))
                                    Text(
                                        "$totalStars",
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = StarGold
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("ВРЕМЯ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    formatDuration(totalDurationMs),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("daily_finish_home"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeuroEmerald),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = CompactButtonPadding
                    ) {
                        AutoResizeText("Вернуться на главную")
                    }
                }
            }
        }
        return
    }

    val currentGame = stages[stageIdx]
    val stageLevel = 2 + stageIdx * 2

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Daily Progress Banner
        Surface(
            color = NeuroIndigo.copy(alpha = 0.14f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = null,
                        tint = NeuroIndigo,
                        modifier = Modifier.size(16.dp)
                    )
                    AutoResizeText(
                        text = "Тренировка дня • Этап ${stageIdx + 1}/${stages.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = NeuroIndigo
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    stages.indices.forEach { idx ->
                        val active = idx == stageIdx
                        val done = idx < stageIdx
                        Box(
                            modifier = Modifier
                                .size(if (active) 24.dp else 18.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        done -> NeuroEmerald
                                        active -> NeuroIndigo
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (done) "✓" else "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (stageWon) {
                        Button(
                            onClick = { finishOrAdvance() },
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("daily_next_stage_chip"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeuroEmerald),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = CompactButtonPadding
                        ) {
                            AutoResizeText(if (stageIdx + 1 >= stages.size) "Итоги" else "Далее →")
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = stageIdx,
                transitionSpec = {
                    fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(180))
                },
                label = "daily_stage_transition"
            ) { idx ->
                val gameForStage = stages[idx]
                val lvlForStage = 2 + idx * 2
                key(idx) {
                    GameScreenDispatcher(
                        game = gameForStage,
                        level = lvlForStage,
                        onBack = onBack,
                        onNextLevel = { finishOrAdvance() },
                        onResult = { stars, score, durationMs ->
                            if (stars > 0 && idx !in recordedStageIndices) {
                                recordedStageIndices.add(idx)
                                totalScore += score
                                totalStars += stars
                                totalDurationMs += durationMs
                                stageWon = true
                            }
                            onStageGameResult(gameForStage, lvlForStage, stars, score, durationMs)
                        }
                    )
                }
            }
        }
    }
}
