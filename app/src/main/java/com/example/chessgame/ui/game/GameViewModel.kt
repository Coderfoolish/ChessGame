package com.example.chessgame.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chessgame.data.game.GameRepository
import com.example.chessgame.game.ChessRules
import com.example.chessgame.game.DrawClaim
import com.example.chessgame.game.GameOutcome
import com.example.chessgame.game.GameState
import com.example.chessgame.game.Move
import com.example.chessgame.game.PieceType
import com.example.chessgame.game.Square
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class GameStorageStatus {
    LOADING, AWAITING_CONTINUE, READY, SAVING, LOAD_FAILED, SAVE_FAILED,
}

data class GameUiState(
    val game: GameState = GameState.initial(),
    val selectedSquare: Square? = null,
    val selectedMoves: List<Move> = emptyList(),
    val promotionMoves: List<Move> = emptyList(),
    val showDrawClaims: Boolean = false,
    val storageStatus: GameStorageStatus = GameStorageStatus.READY,
) {
    val boardReady: Boolean
        get() = storageStatus == GameStorageStatus.READY || storageStatus == GameStorageStatus.SAVE_FAILED
    val canClaimDraw: Boolean get() = boardReady && selectedSquare == null && game.drawClaims.isNotEmpty()
    val legalTargets: Set<Square> = selectedMoves.mapTo(mutableSetOf()) { it.to }
}

// A new Activity must read the save after any write still finishing in the previous Activity.
private val gameIoDispatcher = Dispatchers.IO.limitedParallelism(1)

class GameViewModel internal constructor(
    private val repository: GameRepository,
    private val ioDispatcher: CoroutineDispatcher = gameIoDispatcher,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : ViewModel(scope) {
    private val mutableUiState = MutableStateFlow(GameUiState(storageStatus = GameStorageStatus.LOADING))
    val uiState = mutableUiState.asStateFlow()

    init {
        loadSavedGame()
    }

    fun onContinue() {
        val current = mutableUiState.value
        if (current.storageStatus == GameStorageStatus.AWAITING_CONTINUE) {
            mutableUiState.value = current.copy(storageStatus = GameStorageStatus.READY)
        }
    }

    fun onRetryLoad() {
        if (mutableUiState.value.storageStatus == GameStorageStatus.LOAD_FAILED) loadSavedGame()
    }

    fun onStartNewGame() {
        if (mutableUiState.value.storageStatus == GameStorageStatus.LOAD_FAILED) save(GameState.initial())
    }

    fun onSquareTapped(square: Square) {
        val current = mutableUiState.value
        if (!current.boardReady || current.game.outcome != GameOutcome.InProgress ||
            current.promotionMoves.isNotEmpty() || current.showDrawClaims
        ) return
        val position = current.game.position
        val movesToSquare = current.selectedMoves.filter { it.to == square }

        when {
            movesToSquare.any { it.promotion != null } ->
                mutableUiState.value = current.copy(promotionMoves = movesToSquare)
            movesToSquare.isNotEmpty() -> play(movesToSquare.single())
            square == current.selectedSquare ->
                mutableUiState.value = current.copy(selectedSquare = null, selectedMoves = emptyList())
            position[square]?.color == position.sideToMove -> mutableUiState.value = current.copy(
                selectedSquare = square,
                selectedMoves = ChessRules.legalMoves(position, square),
            )
        }
    }

    fun onPromotionSelected(type: PieceType) {
        val current = mutableUiState.value
        if (!current.boardReady) return
        val move = current.promotionMoves.firstOrNull { it.promotion == type } ?: return
        play(move)
    }

    fun onPromotionDismissed() {
        val current = mutableUiState.value
        if (current.promotionMoves.isNotEmpty()) {
            mutableUiState.value = current.copy(promotionMoves = emptyList())
        }
    }

    fun onDrawClaimsRequested() {
        val current = mutableUiState.value
        if (current.canClaimDraw) mutableUiState.value = current.copy(showDrawClaims = true)
    }

    fun onDrawClaimsDismissed() {
        val current = mutableUiState.value
        if (current.showDrawClaims) mutableUiState.value = current.copy(showDrawClaims = false)
    }

    fun onDrawClaimSelected(claim: DrawClaim) {
        val current = mutableUiState.value
        if (!current.boardReady || !current.showDrawClaims) return
        val game = ChessRules.claimDraw(current.game, claim)
        if (game !== current.game) save(game)
    }

    fun onPlayAgain() {
        val current = mutableUiState.value
        if (current.boardReady && current.game.outcome != GameOutcome.InProgress) save(GameState.initial())
    }

    private fun play(move: Move) {
        val before = mutableUiState.value.game
        val after = ChessRules.play(before, move)
        if (after !== before) save(after)
    }

    private fun loadSavedGame() {
        val before = mutableUiState.value
        mutableUiState.value = before.copy(storageStatus = GameStorageStatus.LOADING)
        viewModelScope.launch {
            mutableUiState.value = try {
                val saved = withContext(ioDispatcher) { repository.load() }
                if (saved == null) GameUiState()
                else GameUiState(game = saved, storageStatus = GameStorageStatus.AWAITING_CONTINUE)
            } catch (_: IOException) {
                before.copy(storageStatus = GameStorageStatus.LOAD_FAILED)
            }
        }
    }

    private fun save(game: GameState) {
        val before = mutableUiState.value.copy(promotionMoves = emptyList(), showDrawClaims = false)
        mutableUiState.value = before.copy(storageStatus = GameStorageStatus.SAVING)
        viewModelScope.launch {
            mutableUiState.value = try {
                withContext(ioDispatcher) { repository.save(game) }
                GameUiState(game = game)
            } catch (_: IOException) {
                val status = if (before.storageStatus == GameStorageStatus.LOAD_FAILED) {
                    GameStorageStatus.LOAD_FAILED
                } else {
                    GameStorageStatus.SAVE_FAILED
                }
                before.copy(storageStatus = status)
            }
        }
    }
}
