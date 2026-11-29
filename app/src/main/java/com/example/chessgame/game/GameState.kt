package com.example.chessgame.game

sealed interface GameOutcome {
    data object InProgress : GameOutcome
    data class Checkmate(val winner: PieceColor) : GameOutcome
    data object Stalemate : GameOutcome
}

data class GameState(val position: Position) {
    val outcome: GameOutcome = ChessRules.outcome(position)
    companion object {
        fun initial(): GameState = GameState(Position.initial())
    }
}
