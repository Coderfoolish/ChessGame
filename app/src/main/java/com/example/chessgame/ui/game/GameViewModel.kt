package com.example.chessgame.ui.game

import androidx.lifecycle.ViewModel
import com.example.chessgame.game.ChessRules
import com.example.chessgame.game.DrawClaim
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
    val showDrawClaims: Boolean = false,
) {
    val canClaimDraw: Boolean get() = selectedSquare == null && game.drawClaims.isNotEmpty()
    val legalTargets: Set<Square> = selectedMoves.mapTo(mutableSetOf()) { it.to }
}

class GameViewModel : ViewModel() {
    private val mutableUiState = MutableStateFlow(GameUiState())
    val uiState = mutableUiState.asStateFlow()

    fun onSquareTapped(square: Square) {
        val current = mutableUiState.value
        if (current.game.outcome != GameOutcome.InProgress ||
            current.promotionMoves.isNotEmpty() || current.showDrawClaims
        ) return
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

    fun onDrawClaimsRequested() {
        val current = mutableUiState.value
        if (current.canClaimDraw) mutableUiState.value = current.copy(showDrawClaims = true)
    }

    fun onDrawClaimsDismissed() {
        val current = mutableUiState.value
        mutableUiState.value = current.copy(showDrawClaims = false)
    }

    fun onDrawClaimSelected(claim: DrawClaim) {
        val current = mutableUiState.value
        if (!current.showDrawClaims) return
        val game = ChessRules.claimDraw(current.game, claim)
        if (game !== current.game) mutableUiState.value = GameUiState(game = game)
    }

    fun onPlayAgain() {
        if (mutableUiState.value.game.outcome != GameOutcome.InProgress) {
            mutableUiState.value = GameUiState()
        }
    }

    private fun GameUiState.play(move: Move): GameUiState = GameUiState(game = ChessRules.play(game, move))
}
