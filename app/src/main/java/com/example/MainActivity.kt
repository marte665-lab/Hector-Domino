package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.audio.CaribbeanAudioEngine
import com.example.data.DominoRepository
import com.example.data.UiState
import com.example.data.UserProfileDto
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.domain.BotDifficulty
import com.example.ui.ActiveGameMode
import com.example.ui.DominoViewModel
import com.example.ui.screens.ApunteScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ColmadonHubScreen
import com.example.ui.screens.CustomizationSheet
import com.example.ui.screens.GameTableScreen
import com.example.ui.screens.LobbyHomeScreen
import com.example.ui.screens.RankingAndTournamentsScreen
import com.example.ui.screens.StoryModeScreen
import com.example.ui.theme.DominoRdTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_JUGAR = "jugar"
const val ROUTE_APUNTE = "apunte"
const val ROUTE_HISTORIA = "historia"
const val ROUTE_RANKING = "ranking"
const val ROUTE_COLMADON = "colmadon"
const val ROUTE_MESA = "mesa"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
)

class MainActivity : ComponentActivity() {
    private val audioEngine = CaribbeanAudioEngine()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> audioEngine.setForeground(true)
                        Lifecycle.Event.ON_PAUSE -> audioEngine.setForeground(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            AppRoot(audioEngine = audioEngine)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        audioEngine.release()
    }
}

@Composable
private fun AppRoot(audioEngine: CaribbeanAudioEngine) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        DominoRdTheme {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            AuthenticatedDominoShell(
                currentUserId = user.uid,
                audioEngine = audioEngine,
            )
        }
    }
}

@Composable
private fun AuthenticatedDominoShell(
    currentUserId: String,
    audioEngine: CaribbeanAudioEngine,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DominoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                DominoViewModel(
                    repository = DominoRepository(db),
                    currentUserId = currentUserId,
                    audioEngine = audioEngine,
                )
            }
        },
    )

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val historyState by viewModel.matchHistoryState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val tournamentState by viewModel.tournamentState.collectAsStateWithLifecycle()
    val waitingRoomsState by viewModel.waitingRoomsState.collectAsStateWithLifecycle()
    val colmadonChatState by viewModel.colmadonChatState.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoomState.collectAsStateWithLifecycle()
    val roomMessages by viewModel.activeRoomChat.collectAsStateWithLifecycle()
    val localGameState by viewModel.gameState.collectAsStateWithLifecycle()
    val activeGameMode by viewModel.activeGameMode.collectAsStateWithLifecycle()
    val apunteEntries by viewModel.apunteEntries.collectAsStateWithLifecycle()
    val apunteTeamA by viewModel.apunteTeamAName.collectAsStateWithLifecycle()
    val apunteTeamB by viewModel.apunteTeamBName.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfileDto(userId = currentUserId)
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_JUGAR
    var showCustomizeSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val tabs = remember {
        listOf(
            NavTab(ROUTE_JUGAR, R.string.tab_jugar, Icons.Filled.SportsEsports),
            NavTab(ROUTE_APUNTE, R.string.tab_apunte, Icons.Filled.EditNote),
            NavTab(ROUTE_HISTORIA, R.string.tab_historia, Icons.Filled.AutoStories),
            NavTab(ROUTE_RANKING, R.string.tab_ranking, Icons.Filled.Leaderboard),
            NavTab(ROUTE_COLMADON, R.string.tab_colmadon, Icons.Filled.Forum),
        )
    }

    DominoRdTheme(textScaleFactor = preferences.textScale.factor) {
        val isOnTable = currentRoute == ROUTE_MESA

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = !isOnTable && maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = if (isOnTable) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!isOnTable && !useRail) {
                        NavigationBar {
                            tabs.forEach { tab ->
                                val label = stringResource(tab.labelRes)
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(ROUTE_JUGAR) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = label) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail {
                            tabs.forEach { tab ->
                                val label = stringResource(tab.labelRes)
                                NavigationRailItem(
                                    selected = currentRoute == tab.route,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(ROUTE_JUGAR) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = label) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(navController = navController, startDestination = ROUTE_JUGAR) {
                            composable(ROUTE_JUGAR) {
                                LobbyHomeScreen(
                                    profile = profile,
                                    preferences = preferences,
                                    canClaimDaily = viewModel.canClaimDailyReward(),
                                    waitingRoomsState = waitingRoomsState,
                                    onClaimDailyReward = { viewModel.claimDailyReward() },
                                    onStartBotMatch = { diff, count ->
                                        viewModel.startBotMatch(diff, count)
                                        navController.navigate(ROUTE_MESA)
                                    },
                                    onCreateOnlineRoom = { maxPlayers ->
                                        viewModel.createAndEnterOnlineRoom(maxPlayers) {
                                            navController.navigate(ROUTE_MESA)
                                        }
                                    },
                                    onJoinRoomByCode = { code ->
                                        viewModel.joinOnlineRoomByCode(code) {
                                            navController.navigate(ROUTE_MESA)
                                        }
                                    },
                                    onJoinRoomById = { roomId ->
                                        viewModel.joinOnlineRoom(roomId) {
                                            navController.navigate(ROUTE_MESA)
                                        }
                                    },
                                    onToggleMusic = { viewModel.toggleMusic() },
                                    onOpenCustomize = { showCustomizeSheet = true },
                                )
                            }

                            composable(ROUTE_APUNTE) {
                                ApunteScreen(
                                    entries = apunteEntries,
                                    teamAName = apunteTeamA,
                                    teamBName = apunteTeamB,
                                    preferences = preferences,
                                    onUpdateTeamNames = { a, b -> viewModel.updateApunteTeamNames(a, b) },
                                    onAddRound = { team, pts, cap, paso, zap, note ->
                                        viewModel.addApunteRound(team, pts, cap, paso, zap, note)
                                    },
                                    onUndo = { viewModel.undoLastApunteRound() },
                                    onResetAndSave = { viewModel.resetApunteAndSaveToCloud() },
                                    onOpenCustomize = { showCustomizeSheet = true },
                                )
                            }

                            composable(ROUTE_HISTORIA) {
                                StoryModeScreen(
                                    unlockedStage = profile.storyStageUnlocked.toInt(),
                                    onPlayChapter = { chapter ->
                                        viewModel.startStoryChapter(chapter)
                                        navController.navigate(ROUTE_MESA)
                                    },
                                )
                            }

                            composable(ROUTE_RANKING) {
                                RankingAndTournamentsScreen(
                                    profile = profile,
                                    leaderboardState = leaderboardState,
                                    tournamentState = tournamentState,
                                    weekId = viewModel.currentWeekId(),
                                    onJoinTournament = { viewModel.joinWeeklyTournament() },
                                    onPlayTournamentMatch = {
                                        viewModel.startBotMatch(BotDifficulty.TIBURON, 4)
                                        navController.navigate(ROUTE_MESA)
                                    },
                                )
                            }

                            composable(ROUTE_COLMADON) {
                                ColmadonHubScreen(
                                    profile = profile,
                                    chatState = colmadonChatState,
                                    historyState = historyState,
                                    onSendChat = { msg -> viewModel.sendColmadonChat(msg) },
                                    onOpenCustomize = { showCustomizeSheet = true },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    },
                                )
                            }

                            composable(ROUTE_MESA) {
                                val isOnline = activeGameMode == ActiveGameMode.ONLINE
                                val room = activeRoom
                                val stateToRender = if (isOnline && room != null) {
                                    viewModel.roomToDominoState(room)
                                } else {
                                    localGameState
                                }
                                if (stateToRender != null) {
                                    GameTableScreen(
                                        gameState = stateToRender,
                                        preferences = preferences,
                                        isOnline = isOnline,
                                        onlineRoom = room,
                                        mySeat = if (isOnline) viewModel.getMyOnlineSeat(room) else 0,
                                        roomMessages = roomMessages,
                                        onPlayTile = { tile, side -> viewModel.playHumanTile(tile, side) },
                                        onPassOrDraw = { viewModel.passOrDrawHuman() },
                                        onNextRound = { viewModel.startNextRound() },
                                        onToggleMusic = { viewModel.toggleMusic() },
                                        onOpenCustomize = { showCustomizeSheet = true },
                                        onSendRoomChat = { txt -> viewModel.sendRoomChat(txt) },
                                        onExitTable = { navController.popBackStack() },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCustomizeSheet) {
            CustomizationSheet(
                preferences = preferences,
                profile = profile,
                onDismiss = { showCustomizeSheet = false },
                onSave = { newPrefs, name, country, skill ->
                    viewModel.updateLocalPreferences(newPrefs, name, country, skill)
                },
            )
        }
    }
}
