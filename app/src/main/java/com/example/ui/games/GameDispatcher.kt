package com.example.ui.games

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.domain.model.GameType
import com.example.ui.components.LocalGameRestart
import com.example.ui.components.LocalGameRestartCount

@Composable
fun GameScreenDispatcher(
    game: GameType,
    level: Int,
    onBack: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onResult: (stars: Int, score: Int, durationMs: Long) -> Unit
) {
    var restartCount by remember(game, level) { mutableIntStateOf(0) }

    CompositionLocalProvider(
        LocalGameRestart provides { restartCount++ },
        LocalGameRestartCount provides restartCount
    ) {
        key(game, level, restartCount) {
            when (game) {
                GameType.SUDOKU -> SudokuGameScreen(level, onBack, onNextLevel, onResult)
                GameType.WORD_CONNECT -> WordConnectGameScreen(level, onBack, onNextLevel, onResult)
                GameType.LOGIC_SCALES -> LogicScalesGameScreen(level, onBack, onNextLevel, onResult)
                GameType.SHIKAKU -> ShikakuGameScreen(level, onBack, onNextLevel, onResult)
                GameType.NUMBER_SEQUENCE -> NumberSequenceGameScreen(level, onBack, onNextLevel, onResult)
                GameType.CIRCUIT_LINK -> CircuitLinkGameScreen(level, onBack, onNextLevel, onResult)
                GameType.CONNECT_DOTS -> ConnectDotsGameScreen(level, onBack, onNextLevel, onResult)
                GameType.BLOCK_ESCAPE -> BlockEscapeGameScreen(level, onBack, onNextLevel, onResult)
                GameType.MOLECULES -> MoleculesGameScreen(level, onBack, onNextLevel, onResult)
                GameType.PIPES -> PipesGameScreen(level, onBack, onNextLevel, onResult)
                GameType.ARROWS -> ArrowsGameScreen(level, onBack, onNextLevel, onResult)
                GameType.SCHULTE_TABLE -> SchulteTableGameScreen(level, onBack, onNextLevel, onResult)
                GameType.TRACK_TARGETS -> TrackTargetsGameScreen(level, onBack, onNextLevel, onResult)
                GameType.TANGRAM -> TangramGameScreen(level, onBack, onNextLevel, onResult)
                GameType.MATCH_THREE -> MatchThreeGameScreen(level, onBack, onNextLevel, onResult)
                GameType.MAHJONG -> MahjongGameScreen(level, onBack, onNextLevel, onResult)
                GameType.ODD_ONE_OUT -> OddOneOutGameScreen(level, onBack, onNextLevel, onResult)
                GameType.COUNT_TARGETS -> CountTargetsGameScreen(level, onBack, onNextLevel, onResult)
                GameType.SYMBOL_HUNTER -> SymbolHunterGameScreen(level, onBack, onNextLevel, onResult)
                GameType.SHADOW_MATCH -> ShadowMatchGameScreen(level, onBack, onNextLevel, onResult)
                GameType.PAIR_MATCH -> PairMatchGameScreen(level, onBack, onNextLevel, onResult)
                GameType.MEMORY_TRAIL -> MemoryTrailGameScreen(level, onBack, onNextLevel, onResult)
                GameType.SEQUENCE_MEMORY -> SequenceMemoryGameScreen(level, onBack, onNextLevel, onResult)
                GameType.NUMBER_FLASH -> NumberFlashGameScreen(level, onBack, onNextLevel, onResult)
                GameType.GRID_MEMORY -> GridMemoryGameScreen(level, onBack, onNextLevel, onResult)
                GameType.MISSING_ITEM -> MissingItemGameScreen(level, onBack, onNextLevel, onResult)
                GameType.SPEED_MATH -> SpeedMathGameScreen(level, onBack, onNextLevel, onResult)
                GameType.BLOCK_FIT -> BlockFitGameScreen(level, onBack, onNextLevel, onResult)
                GameType.SORTER -> SorterGameScreen(level, onBack, onNextLevel, onResult)
                GameType.MENTAL_CHAIN -> MentalChainGameScreen(level, onBack, onNextLevel, onResult)
                GameType.STROOP_SPRINT -> StroopSprintGameScreen(level, onBack, onNextLevel, onResult)
                GameType.BOUNCING_BALLS -> BouncingBallsGameScreen(level, onBack, onNextLevel, onResult)
                GameType.QUICK_COMPARE -> QuickCompareGameScreen(level, onBack, onNextLevel, onResult)
                GameType.FAST_SORT -> FastSortGameScreen(level, onBack, onNextLevel, onResult)
                GameType.ANTIX -> AntixGameScreen(level, onBack, onNextLevel, onResult)
                GameType.ROPE_UNTANGLE -> RopeUntangleGameScreen(level, onBack, onNextLevel, onResult)
                GameType.ZONE_HOLD -> ZoneHoldGameScreen(level, onBack, onNextLevel, onResult)
                GameType.AGILITY_CATCH -> AgilityCatchGameScreen(level, onBack, onNextLevel, onResult)
                GameType.MAZE_RUNNER -> MazeRunnerGameScreen(level, onBack, onNextLevel, onResult)
                GameType.REFLEX_SIGNAL -> ReflexSignalGameScreen(level, onBack, onNextLevel, onResult)
                GameType.ORBIT_TAP -> OrbitTapGameScreen(level, onBack, onNextLevel, onResult)
            }
        }
    }
}
