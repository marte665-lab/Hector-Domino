package com.example.data

import com.example.domain.DominoPreferences
import com.example.domain.DominoTile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

class DominoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Usuario debe iniciar sesión con Google primero.")
    }

    fun currentWeekId(): String {
        val cal = Calendar.getInstance(Locale.US)
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR).coerceIn(1, 53)
        return String.format(Locale.US, "%d-W%02d", year, week)
    }

    fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    fun observeProfile(userId: String): Flow<UserProfileDto?> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfileDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileExists(defaultDisplayName: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = defaultDisplayName.trim().ifBlank { "Jugador RD" }.take(40)
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val existing = userRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "country" to "RD",
                    "skillLevel" to "Colmadero",
                    "coins" to 250L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "capicuas" to 0L,
                    "zapateras" to 0L,
                    "eloRating" to 1000L,
                    "streakDays" to 0L,
                    "lastClaimEpochDay" to 0L,
                    "storyStageUnlocked" to 1L,
                    "textScaleKey" to "normal",
                    "numberScaleKey" to "large",
                    "tileStyleKey" to "ivory",
                    "tableThemeKey" to "colmadon_green",
                    "musicEnabled" to true,
                    "sfxEnabled" to true,
                    "musicVolume" to 0.55,
                    "capicuaRule" to true,
                    "zapateraRule" to true,
                    "mesaGrandeRule" to true,
                    "targetScore" to 200L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userRef.set(payload).await()
            }

            val lbRef = db.collection("leaderboard").document(uid)
            val lbExisting = lbRef.get().await()
            if (!lbExisting.exists()) {
                val lbPayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "country" to "RD",
                    "skillLevel" to "Colmadero",
                    "eloRating" to 1000L,
                    "wins" to 0L,
                    "capicuas" to 0L,
                    "zapateras" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                lbRef.set(lbPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        prefs: DominoPreferences,
        displayName: String,
        country: String,
        skillLevel: String,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifBlank { "Jugador RD" }.take(40)
            val safeCountry = if (country in listOf("RD", "US", "PR", "ES", "CO", "MX", "GLOBAL")) country else "RD"
            val safeSkill = if (skillLevel in listOf("Principiante", "Colmadero", "Maestro", "Leyenda")) skillLevel else "Colmadero"
            val safeTarget = if (prefs.rules.targetScore in listOf(100, 150, 200, 300)) prefs.rules.targetScore.toLong() else 200L

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "displayName" to safeName,
                    "country" to safeCountry,
                    "skillLevel" to safeSkill,
                    "textScaleKey" to prefs.textScale.key,
                    "numberScaleKey" to prefs.numberScale.key,
                    "tileStyleKey" to prefs.tileStyle.key,
                    "tableThemeKey" to prefs.tableTheme.key,
                    "musicEnabled" to prefs.musicEnabled,
                    "sfxEnabled" to prefs.sfxEnabled,
                    "musicVolume" to prefs.musicVolume.toDouble().coerceIn(0.0, 1.0),
                    "capicuaRule" to prefs.rules.capicuaEnabled,
                    "zapateraRule" to prefs.rules.zapateraEnabled,
                    "mesaGrandeRule" to prefs.rules.mesaGrandeEnabled,
                    "targetScore" to safeTarget,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val lbRef = db.collection("leaderboard").document(uid)
            if (lbRef.get().await().exists()) {
                lbRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "country" to safeCountry,
                        "skillLevel" to safeSkill,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimDailyReward(currentProfile: UserProfileDto): Result<Pair<Int, Long>> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val today = currentEpochDay()
            if (currentProfile.lastClaimEpochDay >= today) {
                return Result.failure(IllegalStateException("Ya reclamaste la recompensa de hoy."))
            }
            val nextStreak = if (currentProfile.lastClaimEpochDay == today - 1L) {
                (currentProfile.streakDays + 1L).coerceAtMost(3650L)
            } else {
                1L
            }
            val rewardCoins = (50 + ((nextStreak - 1) % 7) * 25).toLong()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "coins" to (currentProfile.coins + rewardCoins),
                    "streakDays" to nextStreak,
                    "lastClaimEpochDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(nextStreak.toInt() to rewardCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        profile: UserProfileDto,
        mode: String,
        nosotrosScore: Int,
        ellosScore: Int,
        won: Boolean,
        capicuaCount: Int,
        zapatera: Boolean,
        summary: String,
        storyStageCleared: Int? = null,
        bonusCoins: Long = 0L,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val safeMode = if (mode in listOf("apunte", "bots", "historia", "online", "torneo")) mode else "bots"
            val matchRef = db.collection("users").document(uid).collection("matches").document()
            docPath = matchRef.path
            matchRef.set(
                mapOf(
                    "userId" to uid,
                    "mode" to safeMode,
                    "nosotrosScore" to nosotrosScore.coerceIn(0, 1000).toLong(),
                    "ellosScore" to ellosScore.coerceIn(0, 1000).toLong(),
                    "won" to won,
                    "capicuaCount" to capicuaCount.coerceIn(0, 50).toLong(),
                    "zapatera" to zapatera,
                    "summary" to summary.trim().ifBlank { "Partida de dominó" }.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val nextWins = profile.wins + if (won) 1L else 0L
            val nextLosses = profile.losses + if (!won) 1L else 0L
            val nextCapicuas = profile.capicuas + capicuaCount.toLong()
            val nextZapateras = profile.zapateras + if (zapatera && won) 1L else 0L
            val eloDelta = when {
                won && zapatera -> 35L
                won && capicuaCount > 0 -> 28L
                won -> 20L
                else -> -10L
            }
            val nextElo = (profile.eloRating + eloDelta).coerceIn(100L, 10000L)
            val earnedCoins = bonusCoins + if (won) 60L + capicuaCount * 25L else 15L
            val nextStory = if (storyStageCleared != null && won) {
                maxOf(profile.storyStageUnlocked, (storyStageCleared + 1L).coerceAtMost(5L))
            } else {
                profile.storyStageUnlocked
            }
            val autoSkill = when {
                nextElo >= 1800L -> "Leyenda"
                nextElo >= 1400L -> "Maestro"
                nextElo >= 1100L -> "Colmadero"
                else -> profile.skillLevel
            }

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "wins" to nextWins,
                    "losses" to nextLosses,
                    "capicuas" to nextCapicuas,
                    "zapateras" to nextZapateras,
                    "eloRating" to nextElo,
                    "coins" to (profile.coins + earnedCoins),
                    "storyStageUnlocked" to nextStory,
                    "skillLevel" to autoSkill,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val lbRef = db.collection("leaderboard").document(uid)
            docPath = lbRef.path
            if (lbRef.get().await().exists()) {
                lbRef.update(
                    mapOf(
                        "displayName" to profile.displayName,
                        "country" to profile.country,
                        "skillLevel" to autoSkill,
                        "eloRating" to nextElo,
                        "wins" to nextWins,
                        "capicuas" to nextCapicuas,
                        "zapateras" to nextZapateras,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // Update weekly tournament points on online/torneo/bots wins
            if (safeMode == "torneo" || safeMode == "online" || won) {
                val weekId = currentWeekId()
                val tId = "${weekId}_$uid"
                val tRef = db.collection("tournament_entries").document(tId)
                docPath = tRef.path
                val tSnap = tRef.get().await()
                val addPoints = (if (won) 100L else 25L) + capicuaCount * 30L + if (zapatera && won) 50L else 0L
                if (tSnap.exists()) {
                    val prevPoints = tSnap.getLong("points") ?: 0L
                    val prevMatches = tSnap.getLong("matchesPlayed") ?: 0L
                    val prevCap = tSnap.getLong("capicuaBonusCount") ?: 0L
                    tRef.update(
                        mapOf(
                            "displayName" to profile.displayName,
                            "country" to profile.country,
                            "points" to (prevPoints + addPoints).coerceAtMost(100000L),
                            "matchesPlayed" to (prevMatches + 1L).coerceAtMost(5000L),
                            "capicuaBonusCount" to (prevCap + capicuaCount.toLong()).coerceAtMost(1000L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    tRef.set(
                        mapOf(
                            "userId" to uid,
                            "weekId" to weekId,
                            "displayName" to profile.displayName,
                            "country" to profile.country,
                            "points" to addPoints,
                            "matchesPlayed" to 1L,
                            "capicuaBonusCount" to capicuaCount.toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeMatchHistory(userId: String): Flow<List<MatchRecordDto>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/matches"
        emitAll(
            db.collection("users").document(userId).collection("matches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRecordDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(30)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntryDto>> = flow {
        requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection(path)
                .whereGreaterThanOrEqualTo("eloRating", 0L)
                .orderBy("eloRating", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntryDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWeeklyTournament(): Flow<List<TournamentEntryDto>> = flow {
        requireUserId()
        val weekId = currentWeekId()
        val path = "tournament_entries"
        emitAll(
            db.collection(path)
                .whereEqualTo("weekId", weekId)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentEntryDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.points }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun joinCurrentTournament(profile: UserProfileDto): Result<Unit> {
        var docPath = "tournament_entries"
        return try {
            val uid = requireUserId()
            val weekId = currentWeekId()
            val tId = "${weekId}_$uid"
            val ref = db.collection("tournament_entries").document(tId)
            docPath = ref.path
            if (!ref.get().await().exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "weekId" to weekId,
                        "displayName" to profile.displayName.take(40),
                        "country" to profile.country,
                        "points" to 10L,
                        "matchesPlayed" to 0L,
                        "capicuaBonusCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- MULTIPLAYER ROOMS ---

    fun observeWaitingRooms(): Flow<List<MultiplayerRoomDto>> = flow {
        requireUserId()
        val path = "rooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "waiting")
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MultiplayerRoomDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String): Flow<MultiplayerRoomDto?> = flow {
        requireUserId()
        val path = "rooms/$roomId"
        emitAll(
            db.collection("rooms").document(roomId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(MultiplayerRoomDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createMultiplayerRoom(
        profile: UserProfileDto,
        maxPlayers: Int = 2,
        prefs: DominoPreferences,
    ): Result<String> {
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document()
            docPath = roomRef.path
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val code = buildString { repeat(6) { append(chars[Random.nextInt(chars.length)]) } }
            val deck = DominoTile.fullDoubleSixDeck().shuffled().map { it.keyString }
            val handsMap = mapOf(
                "0" to deck.subList(0, 7),
                "1" to deck.subList(7, 14),
            )
            val safeTarget = if (prefs.rules.targetScore in listOf(100, 150, 200, 300)) prefs.rules.targetScore.toLong() else 200L
            roomRef.set(
                mapOf(
                    "roomCode" to code,
                    "hostId" to uid,
                    "hostName" to profile.displayName.take(40),
                    "status" to "waiting",
                    "maxPlayers" to maxPlayers.coerceIn(2, 4).toLong(),
                    "memberUids" to listOf(uid),
                    "memberNames" to listOf(profile.displayName.take(40)),
                    "capicuaEnabled" to prefs.rules.capicuaEnabled,
                    "zapateraEnabled" to prefs.rules.zapateraEnabled,
                    "mesaGrandeEnabled" to prefs.rules.mesaGrandeEnabled,
                    "targetScore" to safeTarget,
                    "boardTiles" to emptyList<String>(),
                    "leftEnd" to -1L,
                    "rightEnd" to -1L,
                    "currentTurnIndex" to 0L,
                    "hands" to handsMap,
                    "teamAScore" to 0L,
                    "teamBScore" to 0L,
                    "roundNumber" to 1L,
                    "passStreak" to 0L,
                    "lastAction" to "Mesa creada • Código $code",
                    "winnerTeam" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(roomRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoomById(roomId: String, profile: UserProfileDto): Result<String> {
        var docPath = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(roomId)
            docPath = ref.path
            val snap = ref.get().await()
            val room = snap.toObject(MultiplayerRoomDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Sala no encontrada."))
            if (uid in room.memberUids) return Result.success(room.id)
            if (room.status != "waiting" || room.memberUids.size >= room.maxPlayers) {
                return Result.failure(IllegalStateException("La mesa ya está llena o en juego."))
            }
            val updatedUids = room.memberUids + uid
            val updatedNames = room.memberNames + profile.displayName.take(40)
            val newStatus = if (updatedUids.size >= room.maxPlayers.toInt()) "playing" else "waiting"
            ref.update(
                mapOf(
                    "memberUids" to updatedUids,
                    "memberNames" to updatedNames,
                    "status" to newStatus,
                    "lastAction" to "${profile.displayName} se sentó a la mesa",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(room.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(code: String, profile: UserProfileDto): Result<String> {
        return try {
            requireUserId()
            val normalized = code.trim().uppercase(Locale.US)
            val querySnap = db.collection("rooms")
                .whereEqualTo("status", "waiting")
                .limit(20)
                .get()
                .await()
            val match = querySnap.toObjects(MultiplayerRoomDto::class.java)
                .firstOrNull { it.roomCode.equals(normalized, ignoreCase = true) }
                ?: return Result.failure(IllegalStateException("Código de sala no encontrado o sala ya iniciada."))
            joinRoomById(match.id, profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "rooms")
            Result.failure(e)
        }
    }

    suspend fun submitOnlineMove(
        roomId: String,
        boardTiles: List<String>,
        leftEnd: Int,
        rightEnd: Int,
        currentTurnIndex: Int,
        hands: Map<String, List<String>>,
        teamAScore: Int,
        teamBScore: Int,
        roundNumber: Int,
        passStreak: Int,
        lastAction: String,
        status: String,
        winnerTeam: String,
    ): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "status" to status,
                    "boardTiles" to boardTiles,
                    "leftEnd" to leftEnd.toLong(),
                    "rightEnd" to rightEnd.toLong(),
                    "currentTurnIndex" to currentTurnIndex.toLong(),
                    "hands" to hands,
                    "teamAScore" to teamAScore.toLong(),
                    "teamBScore" to teamBScore.toLong(),
                    "roundNumber" to roundNumber.toLong(),
                    "passStreak" to passStreak.toLong(),
                    "lastAction" to lastAction.take(140),
                    "winnerTeam" to winnerTeam,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- REAL-TIME CHAT (ROOM + GLOBAL COLMADÓN) ---

    fun observeRoomMessages(roomId: String, uid: String): Flow<List<RoomChatMessageDto>> = flow {
        require(uid.isNotBlank())
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomChatMessageDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendRoomMessage(
        roomId: String,
        memberUids: List<String>,
        authorName: String,
        text: String,
    ): Result<Unit> {
        var docPath = "rooms/$roomId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(200)
            require(cleanText.isNotEmpty()) { "El mensaje no puede estar vacío" }
            val ref = db.collection("rooms").document(roomId).collection("messages").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "roomId" to roomId,
                    "authorId" to uid,
                    "authorName" to authorName.take(40),
                    "text" to cleanText,
                    "memberUids" to memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeColmadonChat(): Flow<List<LobbyChatMessageDto>> = flow {
        requireUserId()
        val path = "colmadon_chat"
        emitAll(
            db.collection(path)
                .whereEqualTo("channel", "colmadon")
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LobbyChatMessageDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendColmadonMessage(profile: UserProfileDto, text: String): Result<Unit> {
        var docPath = "colmadon_chat"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(200)
            require(cleanText.isNotEmpty()) { "El mensaje no puede estar vacío" }
            val ref = db.collection("colmadon_chat").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to profile.displayName.take(40),
                    "country" to profile.country,
                    "text" to cleanText,
                    "channel" to "colmadon",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
