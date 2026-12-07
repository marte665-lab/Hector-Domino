package com.example

import com.example.domain.BoardPlacement
import com.example.domain.BotDifficulty
import com.example.domain.DominoEngine
import com.example.domain.DominoGameState
import com.example.domain.DominoRulesConfig
import com.example.domain.DominoTile
import com.example.domain.PlaySide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DominoEngineTest {

    @Test
    fun dealAndStartWithDoubleSix() {
        val state = DominoEngine.createNewMatch(
            playerNames = listOf("Yo", "Bot1", "Pareja", "Bot2"),
            rules = DominoRulesConfig(),
            playerCount = 4,
            seed = 42L,
        )
        assertEquals(4, state.hands.size)
        assertTrue(state.hands.all { it.size == 7 })
        val starterHand = state.hands[state.currentTurn]
        assertTrue(starterHand.any { it.left == 6 && it.right == 6 })
    }

    @Test
    fun capicuaGrantsBonusPoints() {
        val state = DominoGameState(
            playerCount = 4,
            playerNames = listOf("Yo", "B1", "Pareja", "B2"),
            hands = listOf(
                listOf(DominoTile(4, 2)), // matches both ends 4 and 2 -> Capicua!
                listOf(DominoTile(1, 0)),
                listOf(DominoTile(0, 0)),
                listOf(DominoTile(5, 0)),
            ),
            board = listOf(BoardPlacement(DominoTile(4, 2), 1)),
            leftEnd = 4,
            rightEnd = 2,
            currentTurn = 0,
            rules = DominoRulesConfig(capicuaEnabled = true, capicuaBonus = 30, targetScore = 200),
        )
        val next = DominoEngine.applyMove(state, 0, DominoTile(4, 2), PlaySide.LEFT)
        val summary = next.roundSummary
        assertNotNull(summary)
        assertTrue(summary!!.isCapicua)
        // Remaining pips: 1 + 0 + 5 = 6, plus 30 Capicua = 36
        assertEquals(36, next.teamAScore)
    }

    @Test
    fun zapateraDoublesPointsWhenOpponentAtZero() {
        val state = DominoGameState(
            playerCount = 2,
            playerNames = listOf("Yo", "Rival"),
            hands = listOf(
                listOf(DominoTile(6, 5)),
                listOf(DominoTile(6, 4)),
            ),
            board = listOf(BoardPlacement(DominoTile(5, 3), 1)),
            leftEnd = 5,
            rightEnd = 3,
            currentTurn = 0,
            teamAScore = 195,
            teamBScore = 0,
            rules = DominoRulesConfig(capicuaEnabled = false, zapateraEnabled = true, targetScore = 200),
        )
        val next = DominoEngine.applyMove(state, 0, DominoTile(6, 5), PlaySide.LEFT)
        val summary = next.roundSummary
        assertNotNull(summary)
        assertTrue(summary!!.isZapatera)
        assertTrue(summary.matchFinished)
        // 10 remaining pips * 2 (zapatera) = 20 added to 195 -> 215
        assertEquals(215, next.teamAScore)
    }

    @Test
    fun tiburonBotPicksValidMove() {
        val state = DominoEngine.createNewMatch(
            playerNames = listOf("Yo", "B1", "Pareja", "B2"),
            rules = DominoRulesConfig(),
            playerCount = 4,
            seed = 7L,
        )
        val move = DominoEngine.chooseBotMove(state, state.currentTurn, BotDifficulty.TIBURON)
        assertNotNull(move)
    }
}
