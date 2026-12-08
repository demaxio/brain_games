package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.repository.BrainRepository
import com.example.data.update.GitHubUpdateChecker
import com.example.domain.model.GameType
import com.example.ui.ApkDownloadState
import com.example.ui.MainViewModel
import com.example.ui.components.AutoResizeText
import com.example.ui.components.CompactButtonPadding
import com.example.ui.components.GameTutorialGateScreen
import com.example.ui.games.GameScreenDispatcher
import com.example.ui.screens.BlitzSurvivalScreen
import com.example.ui.screens.DailyTrainingScreen
import com.example.ui.screens.DomainsScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.LevelMapScreen
import com.example.ui.screens.PreloaderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.NeuroChallengeTheme

private object Routes {
    const val HUB = "hub"
    const val DOMAINS = "domains"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val DAILY_TRAINING = "daily_training"
    const val BLITZ_SURVIVAL = "blitz_survival"
    const val LEVEL_MAP = "levels/{gameId}"
    const val PLAY = "play/{gameId}/{level}"

    fun levelMap(game: GameType) = "levels/${game.id}"
    fun play(game: GameType, level: Int) = "play/${game.id}/$level"
}

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_DESTINATIONS = listOf(
    TopDestination(
        route = Routes.HUB,
        label = "Игры",
        selectedIcon = Icons.Filled.Psychology,
        unselectedIcon = Icons.Outlined.Psychology
    ),
    TopDestination(
        route = Routes.DOMAINS,
        label = "Разделы",
        selectedIcon = Icons.Filled.Category,
        unselectedIcon = Icons.Outlined.Category
    ),
    TopDestination(
        route = Routes.STATS,
        label = "Профиль",
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment
    ),
    TopDestination(
        route = Routes.SETTINGS,
        label = "Опции",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeuroChallengeTheme {
                var preloaderDone by rememberSaveable { mutableStateOf(false) }
                Crossfade(
                    targetState = preloaderDone,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                    label = "preloader_to_app"
                ) { ready ->
                    if (!ready) {
                        PreloaderScreen(onFinished = { preloaderDone = true })
                    } else {
                        NeuroChallengeApp()
                    }
                }
            }
        }
    }
}

@Composable
fun NeuroChallengeApp() {
    val context = LocalContext.current
    val appPrefs = remember(context) { AppPreferences(context) }
    val repository = remember(context) {
        BrainRepository(AppDatabase.getInstance(context).progressDao())
    }
    val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(repository))
    val hubState by mainViewModel.hubState.collectAsStateWithLifecycle()
    val updateState by mainViewModel.updateState.collectAsStateWithLifecycle()
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        mainViewModel.checkForUpdatesSilentlyOnLaunch(context)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mainViewModel.onAppResumed(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopChrome = currentRoute in TOP_DESTINATIONS.map { it.route }

    BackHandler(
        enabled = currentRoute == Routes.HUB &&
            !showExitConfirmDialog &&
            updateState.startupDialogRelease == null
    ) {
        showExitConfirmDialog = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 640.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopChrome && !isWide) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(dest.route) {
                                            popUpTo(Routes.HUB) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { AutoResizeText(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopChrome && isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(dest.route) {
                                            popUpTo(Routes.HUB) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { AutoResizeText(dest.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val topRoutes = remember { TOP_DESTINATIONS.map { it.route }.toSet() }
                    val smoothEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HUB,
                        enterTransition = {
                            val isTabSwitch = initialState.destination.route in topRoutes &&
                                targetState.destination.route in topRoutes
                            if (isTabSwitch) {
                                fadeIn(animationSpec = tween(260, easing = smoothEasing))
                            } else {
                                slideInHorizontally(
                                    initialOffsetX = { (it * 0.08f).toInt() },
                                    animationSpec = tween(360, easing = smoothEasing)
                                ) + fadeIn(animationSpec = tween(320, easing = smoothEasing))
                            }
                        },
                        exitTransition = {
                            val isTabSwitch = initialState.destination.route in topRoutes &&
                                targetState.destination.route in topRoutes
                            if (isTabSwitch) {
                                fadeOut(animationSpec = tween(200))
                            } else {
                                slideOutHorizontally(
                                    targetOffsetX = { -(it * 0.05f).toInt() },
                                    animationSpec = tween(320, easing = smoothEasing)
                                ) + fadeOut(animationSpec = tween(260))
                            }
                        },
                        popEnterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { -(it * 0.06f).toInt() },
                                animationSpec = tween(340, easing = smoothEasing)
                            ) + fadeIn(animationSpec = tween(300, easing = smoothEasing))
                        },
                        popExitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { (it * 0.08f).toInt() },
                                animationSpec = tween(320, easing = smoothEasing)
                            ) + fadeOut(animationSpec = tween(260))
                        }
                    ) {
                        composable(Routes.HUB) {
                            HubScreen(
                                hubState = hubState,
                                onOpenGameLevels = { game ->
                                    navController.navigate(Routes.levelMap(game))
                                },
                                onPlayGameLevel = { game, level ->
                                    navController.navigate(Routes.play(game, level))
                                },
                                onOpenDailyTraining = {
                                    navController.navigate(Routes.DAILY_TRAINING)
                                },
                                onOpenBlitzSurvival = {
                                    navController.navigate(Routes.BLITZ_SURVIVAL)
                                }
                            )
                        }

                        composable(Routes.DAILY_TRAINING) {
                            val onDailyBack: () -> Unit = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(Routes.HUB) {
                                        popUpTo(Routes.HUB) { inclusive = true }
                                    }
                                }
                            }
                            DailyTrainingScreen(
                                dailyStatus = hubState.dailyTrainingStatus,
                                onBack = onDailyBack,
                                onStageGameResult = { stageGame, stageLvl, stars, score, durationMs ->
                                    mainViewModel.saveGameResult(stageGame, stageLvl, stars, score, durationMs)
                                },
                                onCompleteDaily = { stagesCompleted, totalScore, starsEarned, durationMs ->
                                    mainViewModel.saveDailyTrainingResult(stagesCompleted, totalScore, starsEarned, durationMs)
                                }
                            )
                        }

                        composable(Routes.BLITZ_SURVIVAL) {
                            val onBlitzBack: () -> Unit = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(Routes.HUB) {
                                        popUpTo(Routes.HUB) { inclusive = true }
                                    }
                                }
                            }
                            BlitzSurvivalScreen(
                                leaderboard = hubState.blitzLeaderboard,
                                onBack = onBlitzBack,
                                onBlitzFinished = { score, roundsSurvived, bestCombo, durationMs ->
                                    mainViewModel.saveBlitzResult(score, roundsSurvived, bestCombo, durationMs)
                                }
                            )
                        }

                        composable(Routes.DOMAINS) {
                            DomainsScreen(
                                hubState = hubState,
                                onOpenGameLevels = { game ->
                                    navController.navigate(Routes.levelMap(game))
                                }
                            )
                        }

                        composable(Routes.STATS) {
                            StatsScreen(hubState = hubState)
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                hubState = hubState,
                                updateState = updateState,
                                onCheckUpdates = { mainViewModel.checkForUpdatesManually(context) },
                                onDownloadAndInstall = { release ->
                                    mainViewModel.downloadAndInstallUpdate(context, release)
                                },
                                onCancelDownload = { mainViewModel.cancelUpdateDownload() },
                                onInstallReadyApk = { mainViewModel.installReadyApk(context) },
                                onExportJson = { cb -> mainViewModel.exportProgressJson(cb) },
                                onImportJson = { json, cb -> mainViewModel.importProgressJson(json, cb) },
                                onResetProgress = {
                                    appPrefs.clearTutorials()
                                    mainViewModel.resetAllProgress()
                                }
                            )
                        }

                        composable(
                            route = Routes.LEVEL_MAP,
                            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
                        ) { entry ->
                            val gameId = entry.arguments?.getString("gameId") ?: GameType.SUDOKU.id
                            val game = GameType.fromId(gameId)
                            val levels by mainViewModel.observeLevelsForGame(game)
                                .collectAsStateWithLifecycle(initialValue = emptyList())

                            LevelMapScreen(
                                game = game,
                                levels = levels,
                                onBack = { navController.popBackStack() },
                                onSelectLevel = { level ->
                                    navController.navigate(Routes.play(game, level))
                                }
                            )
                        }

                        composable(
                            route = Routes.PLAY,
                            arguments = listOf(
                                navArgument("gameId") { type = NavType.StringType },
                                navArgument("level") { type = NavType.IntType }
                            )
                        ) { entry ->
                            val gameId = entry.arguments?.getString("gameId") ?: GameType.SUDOKU.id
                            val game = GameType.fromId(gameId)
                            val level = (entry.arguments?.getInt("level") ?: 1).coerceIn(1, game.maxLevels)

                            var tutorialAccepted by remember(gameId) {
                                mutableStateOf(appPrefs.hasSeenTutorial(game.id))
                            }

                            val onNextLevel: (Int) -> Unit = { nextLvl ->
                                navController.navigate(Routes.play(game, nextLvl.coerceIn(1, game.maxLevels))) {
                                    popUpTo(Routes.PLAY) { inclusive = true }
                                }
                            }
                            val onResult: (Int, Int, Long) -> Unit = { stars, score, durationMs ->
                                mainViewModel.saveGameResult(game, level, stars, score, durationMs)
                            }
                            val onBack: () -> Unit = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(Routes.HUB) {
                                        popUpTo(Routes.HUB) { inclusive = true }
                                    }
                                }
                            }
                            BackHandler(onBack = onBack)

                            AnimatedContent(
                                targetState = tutorialAccepted,
                                transitionSpec = {
                                    (fadeIn(tween(300, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.97f, animationSpec = tween(300))) togetherWith
                                        fadeOut(tween(220))
                                },
                                label = "tutorial_to_game"
                            ) { started ->
                                if (!started) {
                                    GameTutorialGateScreen(
                                        game = game,
                                        level = level,
                                        onStartGame = {
                                            appPrefs.markTutorialSeen(game.id)
                                            tutorialAccepted = true
                                        },
                                        onBack = onBack
                                    )
                                } else {
                                    GameScreenDispatcher(
                                        game = game,
                                        level = level,
                                        onBack = onBack,
                                        onNextLevel = onNextLevel,
                                        onResult = onResult
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Startup GitHub Update Popup with direct in-app download & installation
        val startupRelease = updateState.startupDialogRelease
        if (startupRelease != null) {
            val dlState = updateState.downloadState
            AlertDialog(
                onDismissRequest = { mainViewModel.dismissStartupUpdateDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = {
                    AutoResizeText("Доступно обновление ${startupRelease.tagName}")
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Вышла новая версия игры (текущая: v${BuildConfig.VERSION_NAME}).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (startupRelease.notes.isNotBlank()) {
                            Text(
                                text = startupRelease.notes.take(260),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        when (dlState) {
                            is ApkDownloadState.Downloading -> {
                                val pct = dlState.progress?.let { " (${(it * 100).toInt()}%)" }.orEmpty()
                                val totalPart = if (dlState.totalBytes > 0L) {
                                    " / ${GitHubUpdateChecker.formatBytesMb(dlState.totalBytes)}"
                                } else ""
                                AutoResizeText(
                                    text = "Загрузка APK: ${GitHubUpdateChecker.formatBytesMb(dlState.downloadedBytes)}$totalPart$pct",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (dlState.progress != null) {
                                    LinearProgressIndicator(
                                        progress = { dlState.progress!! },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }

                            is ApkDownloadState.ReadyToInstall -> {
                                Text(
                                    text = if (dlState.needsUnknownSourcesPermission) {
                                        "APK загружен. Разрешите установку приложений из этого источника в настройках Android — установка продолжится автоматически."
                                    } else {
                                        "APK загружен и готов к установке."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            is ApkDownloadState.Error -> {
                                Text(
                                    text = "Ошибка загрузки: ${dlState.message}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            ApkDownloadState.Idle -> Unit
                        }
                    }
                },
                confirmButton = {
                    when (dlState) {
                        is ApkDownloadState.Downloading -> {
                            TextButton(
                                onClick = { mainViewModel.cancelUpdateDownload() },
                                modifier = Modifier.testTag("startup_update_cancel")
                            ) {
                                Text("Отменить", maxLines = 1, softWrap = false)
                            }
                        }

                        is ApkDownloadState.ReadyToInstall -> {
                            Button(
                                onClick = { mainViewModel.installReadyApk(context) },
                                contentPadding = CompactButtonPadding,
                                modifier = Modifier.testTag("startup_update_install")
                            ) {
                                AutoResizeText(
                                    if (dlState.needsUnknownSourcesPermission) {
                                        "Разрешить установку"
                                    } else {
                                        "Установить"
                                    }
                                )
                            }
                        }

                        else -> {
                            Button(
                                onClick = {
                                    if (startupRelease.apkDownloadUrl != null) {
                                        mainViewModel.downloadAndInstallUpdate(context, startupRelease)
                                    } else {
                                        GitHubUpdateChecker.openReleaseInBrowser(context, startupRelease)
                                        mainViewModel.dismissStartupUpdateDialog()
                                    }
                                },
                                contentPadding = CompactButtonPadding,
                                modifier = Modifier.testTag("startup_update_now")
                            ) {
                                AutoResizeText(
                                    if (startupRelease.apkDownloadUrl != null) {
                                        "Скачать и установить"
                                    } else {
                                        "Открыть страницу"
                                    }
                                )
                            }
                        }
                    }
                },
                dismissButton = {
                    if (dlState !is ApkDownloadState.Downloading) {
                        TextButton(
                            onClick = { mainViewModel.dismissStartupUpdateDialog() },
                            modifier = Modifier.testTag("startup_update_later")
                        ) {
                            Text("Отложить", maxLines = 1, softWrap = false)
                        }
                    }
                }
            )
        }

        if (showExitConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showExitConfirmDialog = false },
                title = {
                    AutoResizeText("Выйти из игры?")
                },
                text = {
                    Text(
                        text = "Вы уверены, что хотите закрыть НейроВызов?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showExitConfirmDialog = false
                            (context as? Activity)?.finish()
                        },
                        contentPadding = CompactButtonPadding,
                        modifier = Modifier.testTag("confirm_exit_app_button")
                    ) {
                        AutoResizeText("Выйти")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showExitConfirmDialog = false },
                        modifier = Modifier.testTag("cancel_exit_app_button")
                    ) {
                        Text("Остаться", maxLines = 1, softWrap = false)
                    }
                }
            )
        }
    }
}
