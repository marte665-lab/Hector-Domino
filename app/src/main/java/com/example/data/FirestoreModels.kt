package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Jugador RD",
    val country: String = "RD",
    val skillLevel: String = "Colmadero",
    val coins: Long = 200L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val capicuas: Long = 0L,
    val zapateras: Long = 0L,
    val eloRating: Long = 1000L,
    val streakDays: Long = 0L,
    val lastClaimEpochDay: Long = 0L,
    val storyStageUnlocked: Long = 1L,
    val textScaleKey: String = "normal",
    val numberScaleKey: String = "large",
    val tileStyleKey: String = "ivory",
    val tableThemeKey: String = "colmadon_green",
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Double = 0.55,
    val capicuaRule: Boolean = true,
    val zapateraRule: Boolean = true,
    val mesaGrandeRule: Boolean = true,
    val targetScore: Long = 200L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MatchRecordDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "bots",
    val nosotrosScore: Long = 0L,
    val ellosScore: Long = 0L,
    val won: Boolean = false,
    val capicuaCount: Long = 0L,
    val zapatera: Boolean = false,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntryDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Jugador RD",
    val country: String = "RD",
    val skillLevel: String = "Colmadero",
    val eloRating: Long = 1000L,
    val wins: Long = 0L,
    val capicuas: Long = 0L,
    val zapateras: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TournamentEntryDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weekId: String = "",
    val displayName: String = "Jugador RD",
    val country: String = "RD",
    val points: Long = 0L,
    val matchesPlayed: Long = 0L,
    val capicuaBonusCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MultiplayerRoomDto(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val status: String = "waiting",
    val maxPlayers: Long = 4L,
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val capicuaEnabled: Boolean = true,
    val zapateraEnabled: Boolean = true,
    val mesaGrandeEnabled: Boolean = true,
    val targetScore: Long = 200L,
    val boardTiles: List<String> = emptyList(),
    val leftEnd: Long = -1L,
    val rightEnd: Long = -1L,
    val currentTurnIndex: Long = 0L,
    val hands: Map<String, List<String>> = emptyMap(),
    val teamAScore: Long = 0L,
    val teamBScore: Long = 0L,
    val roundNumber: Long = 1L,
    val passStreak: Long = 0L,
    val lastAction: String = "",
    val winnerTeam: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoomChatMessageDto(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LobbyChatMessageDto(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val country: String = "RD",
    val text: String = "",
    val channel: String = "colmadon",
    @ServerTimestamp val createdAt: Timestamp? = null,
)
