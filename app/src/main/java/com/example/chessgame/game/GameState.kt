package com.example.chessgame.game

sealed interface GameOutcome {
    data object InProgress : GameOutcome
    data class Checkmate(val winner: PieceColor) : GameOutcome
    data object Stalemate : GameOutcome
    data class Draw(val reason: DrawReason) : GameOutcome
}

enum class DrawReason {
    DEAD_POSITION,
    THREEFOLD_REPETITION,
    FIFTY_MOVE_RULE,
    FIVEFOLD_REPETITION,
    SEVENTY_FIVE_MOVE_RULE,
}

data class DrawClaim(val reason: DrawReason, val intendedMove: Move? = null)

internal data class RepetitionKey(
    val board: Map<Square, Piece>,
    val sideToMove: PieceColor,
    val castlingRights: CastlingRights,
    val enPassantTarget: Square?,
)

class GameState internal constructor(
    val position: Position,
    internal val repetitionCounts: Map<RepetitionKey, Int>,
    internal val claimedDraw: DrawReason? = null,
) {
    constructor(position: Position) : this(position, mapOf(ChessRules.repetitionKey(position) to 1))

    val outcome: GameOutcome = claimedDraw?.let { GameOutcome.Draw(it) } ?: ChessRules.outcome(this)

    val drawClaims: List<DrawClaim> by lazy { ChessRules.drawClaims(this) }

    companion object {
        fun initial(): GameState = GameState(Position.initial())
    }
}
