package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.AppDatabase
import com.example.data.repository.BrainRepository
import com.example.domain.model.GameType
import com.example.ui.MainViewModel
import com.example.ui.components.AutoResizeText
import com.example.ui.games.AgilityCatchGameScreen
import com.example.ui.games.AntixGameScreen
import com.example.ui.games.BouncingBallsGameScreen
import com.example.ui.games.CircuitLinkGameScreen
import com.example.ui.games.CountTargetsGameScreen
import com.example.ui.games.FastSortGameScreen
import com.example.ui.games.GridMemoryGameScreen
import com.example.ui.games.LogicScalesGameScreen
import com.example.ui.games.MahjongGameScreen
import com.example.ui.games.MazeRunnerGameScreen
import com.example.ui.games.MissingItemGameScreen
import com.example.ui.games.NumberFlashGameScreen
import com.example.ui.games.NumberSequenceGameScreen
import com.example.ui.games.OddOneOutGameScreen
import com.example.ui.games.OrbitTapGameScreen
import com.example.ui.games.PairMatchGameScreen
import com.example.ui.games.PipesGameScreen
import com.example.ui.games.QuickCompareGameScreen
import com.example.ui.games.ReflexSignalGameScreen
import com.example.ui.games.SequenceMemoryGameScreen
import com.example.ui.games.ShadowMatchGameScreen
import com.example.ui.games.ShikakuGameScreen
import com.example.ui.games.SpeedMathGameScreen
import com.example.ui.games.StroopSprintGameScreen
import com.example.ui.games.SudokuGameScreen
import com.example.ui.games.SymbolHunterGameScreen
import com.example.ui.games.WordConnectGameScreen
import com.example.ui.screens.DomainsScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.LevelMapScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.NeuroChallengeTheme

private object Routes {
    const val HUB = "hub"
    const val DOMAINS = "domains"
    const val STATS = "stats"
    const val SETTINGS = "settings"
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
                NeuroChallengeApp()
            }
        }
    }
}

@Composable
fun NeuroChallengeApp() {
    val context = LocalContext.current
    val repository = remember(context) {
        BrainRepository(AppDatabase.getInstance(context).progressDao())
    }
    val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(repository))
    val hubState by mainViewModel.hubState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopChrome = currentRoute in TOP_DESTINATIONS.map { it.route }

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
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HUB
                    ) {
                        composable(Routes.HUB) {
                            HubScreen(
                                hubState = hubState,
                                onOpenGameLevels = { game ->
                                    navController.navigate(Routes.levelMap(game))
                                },
                                onPlayGameLevel = { game, level ->
                                    navController.navigate(Routes.play(game, level))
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
                                onExportJson = { cb -> mainViewModel.exportProgressJson(cb) },
                                onImportJson = { json, cb -> mainViewModel.importProgressJson(json, cb) },
                                onResetProgress = { mainViewModel.resetAllProgress() }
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

                            val onNextLevel: (Int) -> Unit = { nextLvl ->
                                navController.navigate(Routes.play(game, nextLvl.coerceIn(1, game.maxLevels))) {
                                    popUpTo(Routes.PLAY) { inclusive = true }
                                }
                            }
                            val onResult: (Int, Int, Long) -> Unit = { stars, score, durationMs ->
                                mainViewModel.saveGameResult(game, level, stars, score, durationMs)
                            }
                            val onBack: () -> Unit = { navController.popBackStack() }

                            when (game) {
                                GameType.SUDOKU -> SudokuGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.WORD_CONNECT -> WordConnectGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.LOGIC_SCALES -> LogicScalesGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.SHIKAKU -> ShikakuGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.NUMBER_SEQUENCE -> NumberSequenceGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.CIRCUIT_LINK -> CircuitLinkGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.PIPES -> PipesGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.MAHJONG -> MahjongGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.ODD_ONE_OUT -> OddOneOutGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.COUNT_TARGETS -> CountTargetsGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.SYMBOL_HUNTER -> SymbolHunterGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.SHADOW_MATCH -> ShadowMatchGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.PAIR_MATCH -> PairMatchGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.SEQUENCE_MEMORY -> SequenceMemoryGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.NUMBER_FLASH -> NumberFlashGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.GRID_MEMORY -> GridMemoryGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.MISSING_ITEM -> MissingItemGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.SPEED_MATH -> SpeedMathGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.STROOP_SPRINT -> StroopSprintGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.BOUNCING_BALLS -> BouncingBallsGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.QUICK_COMPARE -> QuickCompareGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.FAST_SORT -> FastSortGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.ANTIX -> AntixGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.AGILITY_CATCH -> AgilityCatchGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.MAZE_RUNNER -> MazeRunnerGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.REFLEX_SIGNAL -> ReflexSignalGameScreen(level, onBack, onNextLevel, onResult)
                                GameType.ORBIT_TAP -> OrbitTapGameScreen(level, onBack, onNextLevel, onResult)
                            }
                        }
                    }
                }
            }
        }
    }
}
