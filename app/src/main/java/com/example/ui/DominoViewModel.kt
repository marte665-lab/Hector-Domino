package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CaribbeanAudioEngine
import com.example.data.DominoRepository
import com.example.data.LeaderboardEntryDto
import com.example.data.LobbyChatMessageDto
import com.example.data.MatchRecordDto
import com.example.data.MultiplayerRoomDto
import com.example.data.RoomChatMessageDto
import com.example.data.TournamentEntryDto
import com.example.data.UiState
import com.example.data.UserProfileDto
import com.example.domain.ApunteRoundEntry
import com.example.domain.BoardPlacement
import com.example.domain.BotDifficulty
import com.example.domain.DominoEngine
import com.example.domain.DominoGameState
import com.example.domain.DominoPreferences
import com.example.domain.DominoRoundSummary
import com.example.domain.DominoRulesConfig
import com.example.domain.DominoTile
import com.example.domain.NumberScaleOption
import com.example.domain.PlaySide
import com.example.domain.StoryChapter
import com.example.domain.TableThemeOption
import com.example.domain.TextScaleOption
import com.example.domain.TileStyleOption
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class ActiveGameMode {
    BOTS,
    STORY,
    ONLINE,
}

class DominoViewModel(
    private val repository: DominoRepository,
    private val currentUserId: String,
    val audioEngine: CaribbeanAudioEngine,
) : ViewModel() {

    private val _preferences = MutableStateFlow(DominoPreferences())
    val preferences: StateFlow<DominoPreferences> = _preferences.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val profileState: StateFlow<UiState<UserProfileDto>> = repository.observeProfile(currentUserId)
        .map<UserProfileDto?, UiState<UserProfileDto>> { dto ->
            if (dto != null) {
                syncPreferencesFromProfile(dto)
                UiState.Success(dto)
            } else {
                UiState.Loading
            }
        }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Profile stream error", root)
            emit(UiState.Error(root.message ?: "Error al cargar el perfil"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val matchHistoryState: StateFlow<UiState<List<MatchRecordDto>>> = repository.observeMatchHistory(currentUserId)
        .map<List<MatchRecordDto>, UiState<List<MatchRecordDto>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Error cargando historial"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntryDto>>> = repository.observeLeaderboard()
        .map<List<LeaderboardEntryDto>, UiState<List<LeaderboardEntryDto>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Error cargando clasificación"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val tournamentState: StateFlow<UiState<List<TournamentEntryDto>>> = repository.observeWeeklyTournament()
        .map<List<TournamentEntryDto>, UiState<List<TournamentEntryDto>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Error cargando torneo semanal"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val waitingRoomsState: StateFlow<UiState<List<MultiplayerRoomDto>>> = repository.observeWaitingRooms()
        .map<List<MultiplayerRoomDto>, UiState<List<MultiplayerRoomDto>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Error cargando salas"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val colmadonChatState: StateFlow<UiState<List<LobbyChatMessageDto>>> = repository.observeColmadonChat()
        .map<List<LobbyChatMessageDto>, UiState<List<LobbyChatMessageDto>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Error en el chat"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // --- ACTIVE ROOM & ROOM CHAT ---
    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeRoomState: StateFlow<MultiplayerRoomDto?> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId == null) flowOf(null)
            else repository.observeRoom(roomId).catch { emit(null) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeRoomChat: StateFlow<List<RoomChatMessageDto>> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId == null) flowOf(emptyList())
            else repository.observeRoomMessages(roomId, currentUserId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- LOCAL GAME & APUNTE STATE ---
    private val _gameState = MutableStateFlow<DominoGameState?>(null)
    val gameState: StateFlow<DominoGameState?> = _gameState.asStateFlow()

    private val _activeGameMode = MutableStateFlow(ActiveGameMode.BOTS)
    val activeGameMode: StateFlow<ActiveGameMode> = _activeGameMode.asStateFlow()

    private val _botDifficulty = MutableStateFlow(BotDifficulty.AVENTAJADO)
    val botDifficulty: StateFlow<BotDifficulty> = _botDifficulty.asStateFlow()

    private val _activeStoryChapter = MutableStateFlow<StoryChapter?>(null)
    val activeStoryChapter: StateFlow<StoryChapter?> = _activeStoryChapter.asStateFlow()

    private var botTurnJob: Job? = null
    private var matchResultRecordedForCurrentMatch = false

    // Apunte (Colmadón digital tally sheet)
    private val _apunteEntries = MutableStateFlow<List<ApunteRoundEntry>>(emptyList())
    val apunteEntries: StateFlow<List<ApunteRoundEntry>> = _apunteEntries.asStateFlow()
    private val _apunteTeamAName = MutableStateFlow("Nosotros")
    val apunteTeamAName: StateFlow<String> = _apunteTeamAName.asStateFlow()
    private val _apunteTeamBName = MutableStateFlow("Ellos")
    val apunteTeamBName: StateFlow<String> = _apunteTeamBName.asStateFlow()

    init {
        val displayName = Firebase.auth.currentUser?.displayName ?: "Jugador RD"
        viewModelScope.launch {
            repository.ensureUserProfileExists(displayName)
        }
    }

    private fun syncPreferencesFromProfile(dto: UserProfileDto) {
        val updated = DominoPreferences(
            textScale = TextScaleOption.fromKey(dto.textScaleKey),
            numberScale = NumberScaleOption.fromKey(dto.numberScaleKey),
            tileStyle = TileStyleOption.fromKey(dto.tileStyleKey),
            tableTheme = TableThemeOption.fromKey(dto.tableThemeKey),
            showNumericPips = _preferences.value.showNumericPips,
            musicEnabled = dto.musicEnabled,
            sfxEnabled = dto.sfxEnabled,
            musicVolume = dto.musicVolume.toFloat().coerceIn(0f, 1f),
            rules = DominoRulesConfig(
                capicuaEnabled = dto.capicuaRule,
                zapateraEnabled = dto.zapateraRule,
                mesaGrandeEnabled = dto.mesaGrandeRule,
                targetScore = dto.targetScore.toInt(),
            ),
        )
        _preferences.value = updated
        audioEngine.updateSettings(updated.musicEnabled, updated.sfxEnabled, updated.musicVolume)
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun currentProfileOrDefault(): UserProfileDto {
        return (profileState.value as? UiState.Success)?.data ?: UserProfileDto(
            userId = currentUserId,
            displayName = Firebase.auth.currentUser?.displayName ?: "Jugador RD",
        )
    }

    // --- CUSTOMIZATION ---

    fun updateLocalPreferences(
        prefs: DominoPreferences,
        displayName: String = currentProfileOrDefault().displayName,
        country: String = currentProfileOrDefault().country,
        skillLevel: String = currentProfileOrDefault().skillLevel,
    ) {
        _preferences.value = prefs
        audioEngine.updateSettings(prefs.musicEnabled, prefs.sfxEnabled, prefs.musicVolume)
        viewModelScope.launch {
            val res = repository.updatePreferences(prefs, displayName, country, skillLevel)
            if (res.isFailure) {
                _statusBanner.value = "Cambios aplicados localmente; sin conexión para sincronizar."
            }
        }
    }

    fun toggleMusic() {
        val cur = _preferences.value
        updateLocalPreferences(cur.copy(musicEnabled = !cur.musicEnabled))
    }

    // --- DAILY REWARDS ---

    fun canClaimDailyReward(): Boolean {
        val profile = (profileState.value as? UiState.Success)?.data ?: return false
        return profile.lastClaimEpochDay < repository.currentEpochDay()
    }

    fun claimDailyReward() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = repository.claimDailyReward(profile)
            result.onSuccess { (streak, coins) ->
                audioEngine.playCapicuaFanfare()
                _statusBanner.value = "¡Recompensa día $streak reclamada: +$coins monedas!"
            }.onFailure {
                _statusBanner.value = it.message ?: "Ya reclamaste tu premio diario."
            }
        }
    }

    // --- APUNTE (SCOREKEEPER) ---

    fun updateApunteTeamNames(teamA: String, teamB: String) {
        _apunteTeamAName.value = teamA.ifBlank { "Nosotros" }.take(18)
        _apunteTeamBName.value = teamB.ifBlank { "Ellos" }.take(18)
    }

    fun addApunteRound(
        team: String,
        basePoints: Int,
        addCapicua: Boolean,
        addPasoCorrido: Boolean,
        applyZapatera: Boolean,
        note: String,
    ) {
        if (basePoints <= 0 && !addCapicua && !addPasoCorrido) return
        val rules = _preferences.value.rules
        val capBonus = if (addCapicua) rules.capicuaBonus else 0
        val pasoBonus = if (addPasoCorrido) rules.pasoCorridoBonus else 0
        val effectiveBase = if (applyZapatera) basePoints * 2 else basePoints
        val nextNum = (_apunteEntries.value.maxOfOrNull { it.roundNumber } ?: 0) + 1
        val entry = ApunteRoundEntry(
            id = System.nanoTime(),
            roundNumber = nextNum,
            team = team,
            basePoints = effectiveBase,
            capicuaBonus = capBonus,
            pasoBonus = pasoBonus,
            zapateraApplied = applyZapatera,
            note = note.ifBlank {
                buildString {
                    if (addCapicua) append("Capicúa ")
                    if (addPasoCorrido) append("Paso Corrido ")
                    if (applyZapatera) append("Zapatera x2")
                    if (isEmpty()) append("Mano anotada")
                }.trim()
            },
        )
        _apunteEntries.value = listOf(entry) + _apunteEntries.value
        if (addCapicua || applyZapatera) audioEngine.playCapicuaFanfare() else audioEngine.playTileSlam()
    }

    fun undoLastApunteRound() {
        if (_apunteEntries.value.isNotEmpty()) {
            _apunteEntries.value = _apunteEntries.value.drop(1)
        }
    }

    fun resetApunteAndSaveToCloud() {
        val entries = _apunteEntries.value
        if (entries.isEmpty()) return
        val totalA = entries.filter { it.team == "Nosotros" }.sumOf { it.totalPoints }
        val totalB = entries.filter { it.team == "Ellos" }.sumOf { it.totalPoints }
        val capCount = entries.count { it.capicuaBonus > 0 }
        val zap = entries.any { it.zapateraApplied }
        val won = totalA >= totalB
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            repository.recordMatchResult(
                profile = profile,
                mode = "apunte",
                nosotrosScore = totalA,
                ellosScore = totalB,
                won = won,
                capicuaCount = capCount,
                zapatera = zap,
                summary = "Apunte ${_apunteTeamAName.value} $totalA - $totalB ${_apunteTeamBName.value}",
            )
            _apunteEntries.value = emptyList()
            _statusBanner.value = "Apunte guardado en tu historial."
        }
    }

    // --- BOT & STORY GAMEPLAY ---

    fun startBotMatch(difficulty: BotDifficulty, playerCount: Int = 4, customRules: DominoRulesConfig? = null) {
        botTurnJob?.cancel()
        matchResultRecordedForCurrentMatch = false
        _activeRoomId.value = null
        _activeStoryChapter.value = null
        _activeGameMode.value = ActiveGameMode.BOTS
        _botDifficulty.value = difficulty

        val profile = currentProfileOrDefault()
        val rules = customRules ?: _preferences.value.rules
        val names = if (playerCount == 2) {
            listOf(profile.displayName.take(14), difficulty.label)
        } else {
            listOf(profile.displayName.take(14), "El Flaco", "Tu Pareja", "La Jefa")
        }
        val state = DominoEngine.createNewMatch(names, rules, playerCount)
        _gameState.value = state
        audioEngine.playTileSlam()
        scheduleBotIfNeeded(state)
    }

    fun startStoryChapter(chapter: StoryChapter) {
        botTurnJob?.cancel()
        matchResultRecordedForCurrentMatch = false
        _activeRoomId.value = null
        _activeStoryChapter.value = chapter
        _activeGameMode.value = ActiveGameMode.STORY
        _botDifficulty.value = chapter.difficulty

        val profile = currentProfileOrDefault()
        val rules = DominoRulesConfig(
            capicuaEnabled = chapter.capicuaRequired,
            zapateraEnabled = chapter.zapateraEnabled,
            mesaGrandeEnabled = true,
            targetScore = chapter.targetScore,
        )
        val names = listOf(profile.displayName.take(14), chapter.rivalName, "Compadre Tito", "Sombra RD")
        val state = DominoEngine.createNewMatch(names, rules, playerCount = 4)
        _gameState.value = state
        audioEngine.playTileSlam()
        scheduleBotIfNeeded(state)
    }

    fun playHumanTile(tile: DominoTile, side: PlaySide) {
        if (_activeGameMode.value == ActiveGameMode.ONLINE) {
            playOnlineTile(tile, side)
            return
        }
        val cur = _gameState.value ?: return
        if (cur.currentTurn != 0 || cur.roundSummary != null) return
        val next = DominoEngine.applyMove(cur, 0, tile, side)
        if (next === cur) return
        _gameState.value = next
        if (next.lastHighlightEffect.isNotBlank()) audioEngine.playCapicuaFanfare() else audioEngine.playTileSlam()
        checkAndRecordMatchCompletion(next)
        scheduleBotIfNeeded(next)
    }

    fun passOrDrawHuman() {
        if (_activeGameMode.value == ActiveGameMode.ONLINE) {
            passOrDrawOnline()
            return
        }
        val cur = _gameState.value ?: return
        if (cur.currentTurn != 0 || cur.roundSummary != null) return
        val next = DominoEngine.applyPassOrDraw(cur, 0)
        _gameState.value = next
        audioEngine.playPassTick()
        checkAndRecordMatchCompletion(next)
        scheduleBotIfNeeded(next)
    }

    fun startNextRound() {
        if (_activeGameMode.value == ActiveGameMode.ONLINE) {
            startNextOnlineRound()
            return
        }
        val cur = _gameState.value ?: return
        val next = DominoEngine.dealRound(cur, cur.roundNumber + 1, cur.lastLeaderSeat)
        _gameState.value = next
        audioEngine.playTileSlam()
        scheduleBotIfNeeded(next)
    }

    private fun scheduleBotIfNeeded(state: DominoGameState) {
        if (state.roundSummary != null || state.currentTurn == 0) return
        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            delay(560L)
            val latest = _gameState.value ?: return@launch
            if (latest.roundSummary != null || latest.currentTurn == 0) return@launch
            val seat = latest.currentTurn
            val chosen = DominoEngine.chooseBotMove(latest, seat, _botDifficulty.value)
            val next = if (chosen != null) {
                DominoEngine.applyMove(latest, seat, chosen.tile, chosen.side)
            } else {
                DominoEngine.applyPassOrDraw(latest, seat)
            }
            _gameState.value = next
            when {
                next.lastHighlightEffect.isNotBlank() -> audioEngine.playCapicuaFanfare()
                chosen != null -> audioEngine.playTileSlam()
                else -> audioEngine.playPassTick()
            }
            checkAndRecordMatchCompletion(next)
            scheduleBotIfNeeded(next)
        }
    }

    private fun checkAndRecordMatchCompletion(state: DominoGameState) {
        val summary = state.roundSummary ?: return
        if (!summary.matchFinished || matchResultRecordedForCurrentMatch) return
        matchResultRecordedForCurrentMatch = true
        val won = state.teamAScore >= state.teamBScore
        val chapter = _activeStoryChapter.value
        val mode = if (chapter != null) "historia" else "bots"
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            repository.recordMatchResult(
                profile = profile,
                mode = mode,
                nosotrosScore = state.teamAScore,
                ellosScore = state.teamBScore,
                won = won,
                capicuaCount = state.capicuaCountMatch,
                zapatera = state.zapateraTriggeredMatch,
                summary = if (chapter != null) "${chapter.title}: ${state.teamAScore}-${state.teamBScore}" else "Mesa ${_botDifficulty.value.label}: ${state.teamAScore}-${state.teamBScore}",
                storyStageCleared = chapter?.id,
                bonusCoins = if (chapter != null && won) chapter.rewardCoins.toLong() else 0L,
            )
        }
    }

    // --- ONLINE MULTIPLAYER ---

    fun createAndEnterOnlineRoom(maxPlayers: Int = 2, onRoomReady: (String) -> Unit) {
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            val res = repository.createMultiplayerRoom(profile, maxPlayers, _preferences.value)
            res.onSuccess { roomId ->
                _activeRoomId.value = roomId
                _activeGameMode.value = ActiveGameMode.ONLINE
                matchResultRecordedForCurrentMatch = false
                onRoomReady(roomId)
            }.onFailure {
                _statusBanner.value = it.message ?: "No se pudo crear la mesa en línea."
            }
        }
    }

    fun joinOnlineRoom(roomId: String, onRoomReady: (String) -> Unit) {
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            val res = repository.joinRoomById(roomId, profile)
            res.onSuccess { id ->
                _activeRoomId.value = id
                _activeGameMode.value = ActiveGameMode.ONLINE
                matchResultRecordedForCurrentMatch = false
                onRoomReady(id)
            }.onFailure {
                _statusBanner.value = it.message ?: "No se pudo unir a la mesa."
            }
        }
    }

    fun joinOnlineRoomByCode(code: String, onRoomReady: (String) -> Unit) {
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            val res = repository.joinRoomByCode(code, profile)
            res.onSuccess { id ->
                _activeRoomId.value = id
                _activeGameMode.value = ActiveGameMode.ONLINE
                matchResultRecordedForCurrentMatch = false
                onRoomReady(id)
            }.onFailure {
                _statusBanner.value = it.message ?: "Código inválido o sala llena."
            }
        }
    }

    fun openActiveRoom(roomId: String) {
        _activeRoomId.value = roomId
        _activeGameMode.value = ActiveGameMode.ONLINE
    }

    fun roomToDominoState(room: MultiplayerRoomDto): DominoGameState {
        val mySeat = room.memberUids.indexOf(currentUserId).coerceAtLeast(0)
        val count = room.maxPlayers.toInt().coerceIn(2, 4)
        val hands = List(count) { seatIdx ->
            room.hands[seatIdx.toString()].orEmpty().mapNotNull { DominoTile.parse(it) }
        }
        val board = room.boardTiles.mapNotNull { raw ->
            DominoTile.parse(raw)?.let { BoardPlacement(it, 0) }
        }
        val rules = DominoRulesConfig(
            capicuaEnabled = room.capicuaEnabled,
            zapateraEnabled = room.zapateraEnabled,
            mesaGrandeEnabled = room.mesaGrandeEnabled,
            targetScore = room.targetScore.toInt(),
        )
        val names = List(count) { idx -> room.memberNames.getOrElse(idx) { "Esperando..." } }
        val finished = room.status == "finished"
        val summary = if (finished) {
            DominoRoundSummary(
                winnerTeam = if (room.winnerTeam == "A") "Nosotros" else "Ellos",
                reason = room.lastAction,
                pointsAwarded = 0,
                isCapicua = false,
                isZapatera = false,
                matchFinished = true,
            )
        } else null

        return DominoGameState(
            playerCount = count,
            playerNames = names,
            hands = hands,
            board = board,
            leftEnd = room.leftEnd.toInt(),
            rightEnd = room.rightEnd.toInt(),
            currentTurn = room.currentTurnIndex.toInt(),
            teamAScore = room.teamAScore.toInt(),
            teamBScore = room.teamBScore.toInt(),
            roundNumber = room.roundNumber.toInt(),
            passStreak = room.passStreak.toInt(),
            lastActionBanner = room.lastAction,
            rules = rules,
            roundSummary = summary,
        ).also {
            // Keep track of local seat via helper below
            myOnlineSeat = mySeat
        }
    }

    private var myOnlineSeat: Int = 0

    fun getMyOnlineSeat(room: MultiplayerRoomDto?): Int {
        return room?.memberUids?.indexOf(currentUserId)?.coerceAtLeast(0) ?: 0
    }

    private fun playOnlineTile(tile: DominoTile, side: PlaySide) {
        val room = activeRoomState.value ?: return
        if (room.status != "playing") return
        val mySeat = getMyOnlineSeat(room)
        if (room.currentTurnIndex.toInt() != mySeat) return

        val state = roomToDominoState(room)
        val next = DominoEngine.applyMove(state, mySeat, tile, side)
        if (next === state) return

        audioEngine.playTileSlam()
        pushOnlineState(room, next)
    }

    private fun passOrDrawOnline() {
        val room = activeRoomState.value ?: return
        if (room.status != "playing") return
        val mySeat = getMyOnlineSeat(room)
        if (room.currentTurnIndex.toInt() != mySeat) return

        val state = roomToDominoState(room)
        // For online 2p mode, keep any unused tiles as implicit draw or pass cleanly
        val next = DominoEngine.applyPassOrDraw(state, mySeat)
        audioEngine.playPassTick()
        pushOnlineState(room, next)
    }

    private fun startNextOnlineRound() {
        val room = activeRoomState.value ?: return
        val state = roomToDominoState(room)
        val next = DominoEngine.dealRound(state, state.roundNumber + 1, state.lastLeaderSeat)
        pushOnlineState(room, next)
    }

    private fun pushOnlineState(room: MultiplayerRoomDto, next: DominoGameState) {
        val summary = next.roundSummary
        val isMatchOver = summary?.matchFinished == true
        val newStatus = if (isMatchOver) "finished" else "playing"
        val winnerTeam = when {
            !isMatchOver -> ""
            next.teamAScore >= next.teamBScore -> "A"
            else -> "B"
        }

        // If a round ended but match isn't over, deal next round immediately so online play stays fluid
        val stateToWrite = if (summary != null && !isMatchOver) {
            val dealt = DominoEngine.dealRound(next, next.roundNumber + 1, next.lastLeaderSeat)
            dealt.copy(lastActionBanner = "${summary.reason} • Ronda ${dealt.roundNumber}")
        } else {
            next
        }

        val handsMap = stateToWrite.hands.mapIndexed { idx, hand ->
            idx.toString() to hand.map { it.keyString }
        }.toMap()

        viewModelScope.launch {
            repository.submitOnlineMove(
                roomId = room.id,
                boardTiles = stateToWrite.board.map { it.tile.keyString },
                leftEnd = stateToWrite.leftEnd,
                rightEnd = stateToWrite.rightEnd,
                currentTurnIndex = stateToWrite.currentTurn,
                hands = handsMap,
                teamAScore = stateToWrite.teamAScore,
                teamBScore = stateToWrite.teamBScore,
                roundNumber = stateToWrite.roundNumber,
                passStreak = stateToWrite.passStreak,
                lastAction = stateToWrite.lastActionBanner,
                status = newStatus,
                winnerTeam = winnerTeam,
            )
            if (isMatchOver && !matchResultRecordedForCurrentMatch) {
                matchResultRecordedForCurrentMatch = true
                val mySeat = getMyOnlineSeat(room)
                val myTeamA = mySeat % 2 == 0
                val won = (myTeamA && next.teamAScore >= next.teamBScore) || (!myTeamA && next.teamBScore > next.teamAScore)
                repository.recordMatchResult(
                    profile = currentProfileOrDefault(),
                    mode = "online",
                    nosotrosScore = if (myTeamA) next.teamAScore else next.teamBScore,
                    ellosScore = if (myTeamA) next.teamBScore else next.teamAScore,
                    won = won,
                    capicuaCount = next.capicuaCountMatch,
                    zapatera = next.zapateraTriggeredMatch,
                    summary = "Mesa en línea ${room.roomCode}: ${next.teamAScore}-${next.teamBScore}",
                )
            }
        }
    }

    // --- CHAT & TOURNAMENT ---

    fun sendRoomChat(text: String) {
        val room = activeRoomState.value ?: return
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            repository.sendRoomMessage(room.id, room.memberUids, profile.displayName, text)
        }
    }

    fun sendColmadonChat(text: String) {
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            val res = repository.sendColmadonMessage(profile, text)
            if (res.isFailure) {
                _statusBanner.value = "No se pudo enviar el mensaje."
            }
        }
    }

    fun joinWeeklyTournament() {
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            val res = repository.joinCurrentTournament(profile)
            res.onSuccess {
                _statusBanner.value = "¡Inscrito en el Torneo Semanal del Colmadón!"
            }.onFailure {
                _statusBanner.value = it.message ?: "Error al inscribirse al torneo."
            }
        }
    }

    fun currentWeekId(): String = repository.currentWeekId()

    override fun onCleared() {
        super.onCleared()
        botTurnJob?.cancel()
    }

    companion object {
        private const val TAG = "DominoVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
