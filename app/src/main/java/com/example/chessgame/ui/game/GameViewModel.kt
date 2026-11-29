package com.example.chessgame.ui.game

import androidx.lifecycle.ViewModel
import com.example.chessgame.game.ChessRules
import com.example.chessgame.game.GameOutcome
import com.example.chessgame.game.GameState
import com.example.chessgame.game.Move
import com.example.chessgame.game.PieceType
import com.example.chessgame.game.Square
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GameUiState(
    val game: GameState = GameState.initial(),
    val selectedSquare: Square? = null,
    val selectedMoves: List<Move> = emptyList(),
    val promotionMoves: List<Move> = emptyList(),
) {
    val legalTargets: Set<Square> = selectedMoves.mapTo(mutableSetOf()) { it.to }
}

class GameViewModel : ViewModel() {
    private val mutableUiState = MutableStateFlow(GameUiState())
    val uiState = mutableUiState.asStateFlow()

    fun onSquareTapped(square: Square) {
        val current = mutableUiState.value
        if (current.game.outcome != GameOutcome.InProgress || current.promotionMoves.isNotEmpty()) return
        val position = current.game.position
        val movesToSquare = current.selectedMoves.filter { it.to == square }

        mutableUiState.value = when {
            movesToSquare.any { it.promotion != null } -> current.copy(promotionMoves = movesToSquare)
            movesToSquare.isNotEmpty() -> current.play(movesToSquare.single())
            square == current.selectedSquare -> current.copy(selectedSquare = null, selectedMoves = emptyList())
            position[square]?.color == position.sideToMove -> current.copy(
                selectedSquare = square,
                selectedMoves = ChessRules.legalMoves(position, square),
            )
            else -> current
        }
    }

    fun onPromotionSelected(type: PieceType) {
        val current = mutableUiState.value
        val move = current.promotionMoves.firstOrNull { it.promotion == type } ?: return
        mutableUiState.value = current.play(move)
    }

    fun onPromotionDismissed() {
        val current = mutableUiState.value
        mutableUiState.value = current.copy(promotionMoves = emptyList())
    }

    private fun GameUiState.play(move: Move): GameUiState = GameUiState(game = ChessRules.play(game, move))
}
