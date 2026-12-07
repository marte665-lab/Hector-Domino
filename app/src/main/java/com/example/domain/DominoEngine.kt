package com.example.domain

import kotlin.random.Random

object DominoEngine {

    fun createNewMatch(
        playerNames: List<String>,
        rules: DominoRulesConfig,
        playerCount: Int = 4,
        seed: Long = System.currentTimeMillis(),
    ): DominoGameState {
        return dealRound(
            previousState = DominoGameState(
                playerCount = playerCount,
                playerNames = playerNames,
                rules = rules,
                roundNumber = 1,
                teamAScore = 0,
                teamBScore = 0,
            ),
            roundNumber = 1,
            lastWinnerSeat = 0,
            seed = seed,
        )
    }

    fun dealRound(
        previousState: DominoGameState,
        roundNumber: Int,
        lastWinnerSeat: Int,
        seed: Long = System.currentTimeMillis(),
    ): DominoGameState {
        val deck = DominoTile.fullDoubleSixDeck().shuffled(Random(seed))
        val count = previousState.playerCount.coerceIn(2, 4)
        val hands = MutableList(count) { idx ->
            deck.subList(idx * 7, (idx + 1) * 7).sortedWith(compareByDescending<DominoTile> { it.isDouble }.thenByDescending { it.pipSum })
        }
        val boneyard = if (count * 7 < deck.size) deck.subList(count * 7, deck.size) else emptyList()

        val starter = findStarterSeat(hands, roundNumber, lastWinnerSeat, previousState.rules.doubleSixLead)
        val starterName = previousState.playerNames.getOrElse(starter) { "Jugador ${starter + 1}" }
        val banner = if (roundNumber == 1 && previousState.rules.doubleSixLead) {
            "$starterName sale con la Doble 6"
        } else {
            "Ronda $roundNumber • Sale $starterName"
        }

        return previousState.copy(
            hands = hands,
            boneyard = boneyard,
            board = emptyList(),
            leftEnd = -1,
            rightEnd = -1,
            currentTurn = starter,
            roundNumber = roundNumber,
            passStreak = 0,
            lastLeaderSeat = starter,
            lastActionBanner = banner,
            lastHighlightEffect = "",
            roundSummary = null,
            dealEpoch = previousState.dealEpoch + 1,
        )
    }

    private fun findStarterSeat(
        hands: List<List<DominoTile>>,
        roundNumber: Int,
        lastWinnerSeat: Int,
        doubleSixLead: Boolean,
    ): Int {
        if (roundNumber == 1 && doubleSixLead) {
            val doubleSixOwner = hands.indexOfFirst { hand -> hand.any { it.left == 6 && it.right == 6 } }
            if (doubleSixOwner >= 0) return doubleSixOwner
            // If 2-player and double-six is in boneyard, highest double leads
            for (v in 5 downTo 0) {
                val owner = hands.indexOfFirst { hand -> hand.any { it.left == v && it.right == v } }
                if (owner >= 0) return owner
            }
        }
        return lastWinnerSeat.coerceIn(0, hands.lastIndex)
    }

    fun getValidMoves(state: DominoGameState, seat: Int): List<ValidMove> {
        if (state.roundSummary != null) return emptyList()
        val hand = state.hands.getOrNull(seat) ?: return emptyList()
        if (state.board.isEmpty()) {
            val mustPlaySix = state.roundNumber == 1 &&
                state.rules.doubleSixLead &&
                hand.any { it.left == 6 && it.right == 6 }
            val candidates = if (mustPlaySix) hand.filter { it.left == 6 && it.right == 6 } else hand
            return candidates.map { ValidMove(it, PlaySide.FIRST, wouldBeCapicua = false) }
        }

        val moves = mutableListOf<ValidMove>()
        val isLastTile = hand.size == 1
        for (tile in hand) {
            val matchesLeft = tile.matches(state.leftEnd)
            val matchesRight = tile.matches(state.rightEnd)
            val capicuaEligible = isLastTile && state.rules.capicuaEnabled &&
                !tile.isDouble && matchesLeft && matchesRight

            if (matchesLeft) {
                moves.add(ValidMove(tile, PlaySide.LEFT, wouldBeCapicua = capicuaEligible))
            }
            if (matchesRight) {
                // Avoid duplicate entry if board ends are identical AND tile is a double
                if (!(state.leftEnd == state.rightEnd && tile.isDouble && matchesLeft)) {
                    moves.add(ValidMove(tile, PlaySide.RIGHT, wouldBeCapicua = capicuaEligible))
                }
            }
        }
        return moves
    }

    fun applyMove(state: DominoGameState, seat: Int, tile: DominoTile, side: PlaySide): DominoGameState {
        if (state.roundSummary != null || seat != state.currentTurn) return state
        val hand = state.hands.getOrNull(seat) ?: return state
        if (tile !in hand) return state

        val newHands = state.hands.toMutableList()
        val updatedSeatHand = hand.toMutableList().apply { remove(tile) }
        newHands[seat] = updatedSeatHand

        val newBoard = state.board.toMutableList()
        var newLeft = state.leftEnd
        var newRight = state.rightEnd

        if (state.board.isEmpty() || side == PlaySide.FIRST) {
            newBoard.add(BoardPlacement(tile, seat))
            newLeft = tile.left
            newRight = tile.right
        } else if (side == PlaySide.LEFT) {
            if (!tile.matches(state.leftEnd)) return state
            val oriented = if (tile.right == state.leftEnd) tile else tile.flipped()
            newBoard.add(0, BoardPlacement(oriented, seat))
            newLeft = oriented.left
        } else {
            if (!tile.matches(state.rightEnd)) return state
            val oriented = if (tile.left == state.rightEnd) tile else tile.flipped()
            newBoard.add(BoardPlacement(oriented, seat))
            newRight = oriented.right
        }

        val playerName = state.playerNames.getOrElse(seat) { "Jugador ${seat + 1}" }
        val isTeamA = seat % 2 == 0

        // Check if seat just emptied hand ("Se pegó")
        if (updatedSeatHand.isEmpty()) {
            val isCapicua = state.board.isNotEmpty() &&
                state.rules.capicuaEnabled &&
                !tile.isDouble &&
                tile.matches(state.leftEnd) &&
                tile.matches(state.rightEnd)

            val opponentPips = newHands.withIndex()
                .filter { (idx, _) -> (idx % 2 == 0) != isTeamA }
                .sumOf { (_, h) -> h.sumOf { it.pipSum } }
            val partnerPips = newHands.withIndex()
                .filter { (idx, _) -> (idx % 2 == 0) == isTeamA }
                .sumOf { (_, h) -> h.sumOf { it.pipSum } }

            // Dominican street rule: winner collects ALL remaining pips on table
            val basePoints = opponentPips + partnerPips
            val capicuaBonus = if (isCapicua) state.rules.capicuaBonus else 0
            var totalAwarded = basePoints + capicuaBonus

            val nextTeamAScore = if (isTeamA) state.teamAScore + totalAwarded else state.teamAScore
            val nextTeamBScore = if (!isTeamA) state.teamBScore + totalAwarded else state.teamBScore

            val loserScore = if (isTeamA) nextTeamBScore else nextTeamAScore
            val winnerScore = if (isTeamA) nextTeamAScore else nextTeamBScore
            val matchWon = winnerScore >= state.rules.targetScore
            val isZapatera = matchWon && state.rules.zapateraEnabled && loserScore == 0
            if (isZapatera) {
                totalAwarded *= 2
            }

            val finalTeamA = if (isTeamA && isZapatera) state.teamAScore + totalAwarded else nextTeamAScore
            val finalTeamB = if (!isTeamA && isZapatera) state.teamBScore + totalAwarded else nextTeamBScore

            val winnerTeam = if (isTeamA) "Nosotros" else "Ellos"
            val highlight = when {
                isZapatera -> "¡ZAPATERA!"
                isCapicua -> "¡CAPICÚA!"
                else -> "¡DOMINÓ!"
            }
            val reason = buildString {
                append("$playerName cerró la mano (+$basePoints pts)")
                if (isCapicua) append(" + Capicúa (+$capicuaBonus)")
                if (isZapatera) append(" • ¡Zapatero doble!")
            }

            return state.copy(
                hands = newHands,
                board = newBoard,
                leftEnd = newLeft,
                rightEnd = newRight,
                teamAScore = finalTeamA,
                teamBScore = finalTeamB,
                passStreak = 0,
                lastLeaderSeat = seat,
                lastActionBanner = reason,
                lastHighlightEffect = highlight,
                capicuaCountMatch = state.capicuaCountMatch + if (isCapicua && isTeamA) 1 else 0,
                zapateraTriggeredMatch = state.zapateraTriggeredMatch || (isZapatera && isTeamA),
                roundSummary = DominoRoundSummary(
                    winnerTeam = winnerTeam,
                    reason = reason,
                    pointsAwarded = totalAwarded,
                    isCapicua = isCapicua,
                    isZapatera = isZapatera,
                    matchFinished = finalTeamA >= state.rules.targetScore || finalTeamB >= state.rules.targetScore,
                ),
            )
        }

        // Normal move continues turn counter-clockwise (Dominican standard: right-hand rotation)
        val nextTurn = (seat + 1) % state.playerCount
        return state.copy(
            hands = newHands,
            board = newBoard,
            leftEnd = newLeft,
            rightEnd = newRight,
            currentTurn = nextTurn,
            passStreak = 0,
            lastActionBanner = "$playerName jugó [${tile.left}|${tile.right}]",
            lastHighlightEffect = "",
        )
    }

    fun applyPassOrDraw(state: DominoGameState, seat: Int): DominoGameState {
        if (state.roundSummary != null || seat != state.currentTurn) return state
        if (getValidMoves(state, seat).isNotEmpty()) return state

        val playerName = state.playerNames.getOrElse(seat) { "Jugador ${seat + 1}" }

        // In 2-player mode with boneyard, draw until playable or empty
        if (state.playerCount == 2 && state.boneyard.isNotEmpty()) {
            val drawn = state.boneyard.first()
            val newBoneyard = state.boneyard.drop(1)
            val newHands = state.hands.toMutableList()
            newHands[seat] = newHands[seat] + drawn
            return state.copy(
                hands = newHands,
                boneyard = newBoneyard,
                lastActionBanner = "$playerName robó del montón",
                lastHighlightEffect = "",
            )
        }

        val newPassStreak = state.passStreak + 1

        // Paso Corrido bonus in 4-player Mesa Grande when 3 consecutive players pass and turn returns to who played!
        val pasoCorridoTriggered = state.playerCount == 4 &&
            state.rules.mesaGrandeEnabled &&
            newPassStreak == 3

        // Tranque: everyone passed consecutively
        if (newPassStreak >= state.playerCount) {
            return resolveTranque(state, seat)
        }

        var teamA = state.teamAScore
        var teamB = state.teamBScore
        var banner = "$playerName pasó"
        var highlight = ""

        if (pasoCorridoTriggered) {
            val lastPlayerSeat = (seat + 1) % state.playerCount
            val lastPlayerIsTeamA = lastPlayerSeat % 2 == 0
            val bonus = state.rules.pasoCorridoBonus
            if (lastPlayerIsTeamA) teamA += bonus else teamB += bonus
            val beneficiary = state.playerNames.getOrElse(lastPlayerSeat) { "Jugador" }
            banner = "¡Paso Corrido! +$bonus pts para $beneficiary"
            highlight = "¡PASO CORRIDO!"
            if (teamA >= state.rules.targetScore || teamB >= state.rules.targetScore) {
                val winnerTeam = if (teamA >= state.rules.targetScore) "Nosotros" else "Ellos"
                return state.copy(
                    teamAScore = teamA,
                    teamBScore = teamB,
                    passStreak = newPassStreak,
                    lastActionBanner = banner,
                    lastHighlightEffect = highlight,
                    roundSummary = DominoRoundSummary(
                        winnerTeam = winnerTeam,
                        reason = banner,
                        pointsAwarded = bonus,
                        isCapicua = false,
                        isZapatera = false,
                        matchFinished = true,
                    ),
                )
            }
        }

        val nextTurn = (seat + 1) % state.playerCount
        return state.copy(
            currentTurn = nextTurn,
            passStreak = newPassStreak,
            teamAScore = teamA,
            teamBScore = teamB,
            lastActionBanner = banner,
            lastHighlightEffect = highlight,
        )
    }

    private fun resolveTranque(state: DominoGameState, blockerSeat: Int): DominoGameState {
        val teamAPips = state.hands.withIndex()
            .filter { it.index % 2 == 0 }
            .sumOf { it.value.sumOf { t -> t.pipSum } }
        val teamBPips = state.hands.withIndex()
            .filter { it.index % 2 != 0 }
            .sumOf { it.value.sumOf { t -> t.pipSum } }

        val totalTablePips = teamAPips + teamBPips
        return when {
            teamAPips < teamBPips -> {
                val nextA = state.teamAScore + totalTablePips
                val isZap = nextA >= state.rules.targetScore && state.rules.zapateraEnabled && state.teamBScore == 0
                val finalA = if (isZap) state.teamAScore + totalTablePips * 2 else nextA
                val reason = "¡Tranque! Nosotros ganamos con $teamAPips vs $teamBPips tantos (+$totalTablePips pts)"
                state.copy(
                    teamAScore = finalA,
                    passStreak = state.playerCount,
                    lastLeaderSeat = 0,
                    lastActionBanner = reason,
                    lastHighlightEffect = if (isZap) "¡ZAPATERA!" else "¡TRANQUE!",
                    zapateraTriggeredMatch = state.zapateraTriggeredMatch || isZap,
                    roundSummary = DominoRoundSummary(
                        winnerTeam = "Nosotros",
                        reason = reason,
                        pointsAwarded = if (isZap) totalTablePips * 2 else totalTablePips,
                        isCapicua = false,
                        isZapatera = isZap,
                        matchFinished = finalA >= state.rules.targetScore,
                    ),
                )
            }
            teamBPips < teamAPips -> {
                val nextB = state.teamBScore + totalTablePips
                val isZap = nextB >= state.rules.targetScore && state.rules.zapateraEnabled && state.teamAScore == 0
                val finalB = if (isZap) state.teamBScore + totalTablePips * 2 else nextB
                val reason = "¡Tranque! Ellos ganan con $teamBPips vs $teamAPips tantos (+$totalTablePips pts)"
                state.copy(
                    teamBScore = finalB,
                    passStreak = state.playerCount,
                    lastLeaderSeat = 1,
                    lastActionBanner = reason,
                    lastHighlightEffect = if (isZap) "¡ZAPATERA!" else "¡TRANQUE!",
                    roundSummary = DominoRoundSummary(
                        winnerTeam = "Ellos",
                        reason = reason,
                        pointsAwarded = if (isZap) totalTablePips * 2 else totalTablePips,
                        isCapicua = false,
                        isZapatera = isZap,
                        matchFinished = finalB >= state.rules.targetScore,
                    ),
                )
            }
            else -> {
                val reason = "¡Tranque empatado ($teamAPips-$teamBPips)! Nadie suma puntos."
                state.copy(
                    passStreak = state.playerCount,
                    lastLeaderSeat = blockerSeat,
                    lastActionBanner = reason,
                    lastHighlightEffect = "¡EMPATE!",
                    roundSummary = DominoRoundSummary(
                        winnerTeam = "Empate",
                        reason = reason,
                        pointsAwarded = 0,
                        isCapicua = false,
                        isZapatera = false,
                        matchFinished = false,
                    ),
                )
            }
        }
    }

    fun chooseBotMove(
        state: DominoGameState,
        seat: Int,
        difficulty: BotDifficulty,
    ): ValidMove? {
        val moves = getValidMoves(state, seat)
        if (moves.isEmpty()) return null
        if (moves.size == 1) return moves.first()

        // Always take Capicúa win if available
        moves.firstOrNull { it.wouldBeCapicua }?.let { return it }

        val hand = state.hands.getOrNull(seat) ?: return moves.first()
        val suitCounts = IntArray(7)
        for (t in hand) {
            suitCounts[t.left]++
            if (t.right != t.left) suitCounts[t.right]++
        }

        val playedCounts = IntArray(7)
        for (p in state.board) {
            playedCounts[p.tile.left]++
            if (p.tile.right != p.tile.left) playedCounts[p.tile.right]++
        }

        return when (difficulty) {
            BotDifficulty.COLMADERO -> {
                moves.maxByOrNull { it.tile.pipSum + if (it.tile.isDouble) 3 else 0 }
            }
            BotDifficulty.AVENTAJADO -> {
                moves.maxByOrNull { move ->
                    val newEnd = when (move.side) {
                        PlaySide.FIRST -> move.tile.left
                        PlaySide.LEFT -> move.tile.otherValue(state.leftEnd)
                        PlaySide.RIGHT -> move.tile.otherValue(state.rightEnd)
                    }
                    val doublePriority = if (move.tile.isDouble) 8 else 0
                    val keepStrongSuit = suitCounts[newEnd] * 4
                    move.tile.pipSum + doublePriority + keepStrongSuit
                }
            }
            BotDifficulty.TIBURON -> {
                moves.maxByOrNull { move ->
                    val newEnd = when (move.side) {
                        PlaySide.FIRST -> move.tile.left
                        PlaySide.LEFT -> move.tile.otherValue(state.leftEnd)
                        PlaySide.RIGHT -> move.tile.otherValue(state.rightEnd)
                    }
                    val otherEnd = when (move.side) {
                        PlaySide.LEFT -> state.rightEnd
                        PlaySide.RIGHT -> state.leftEnd
                        PlaySide.FIRST -> move.tile.right
                    }
                    val doubleScore = if (move.tile.isDouble) 12 else 0
                    val controlScore = suitCounts[newEnd] * 6
                    // Prefer leaving scarce suits on board when hand is low in pips
                    val scarcityPressure = playedCounts[newEnd] * 3
                    // Prefer square-up ("cuadre") if both ends become our strongest suit
                    val cuadreBonus = if (newEnd == otherEnd && suitCounts[newEnd] >= 2) 14 else 0
                    move.tile.pipSum + doubleScore + controlScore + scarcityPressure + cuadreBonus
                }
            }
        }
    }
}
