package com.example.chessgame.ui.game

import com.example.chessgame.data.game.GameRepository
import com.example.chessgame.data.game.createTestGameRepository
import com.example.chessgame.game.DrawReason
import com.example.chessgame.game.GameOutcome
import com.example.chessgame.game.GameState
import com.example.chessgame.game.Piece
import com.example.chessgame.game.PieceColor
import com.example.chessgame.game.PieceType
import com.example.chessgame.game.Square
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GameViewModelTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val path get() = temp.root.resolve("game.bin")
    private val viewModel by lazy { newViewModel() }
    private val state get() = viewModel.uiState.value

    @Test
    fun tapsSelectLegalTargetsAndAlternateTurns() {
        val initial = state
        viewModel.onSquareTapped(square("e7"))
        assertSame(initial, state)

        viewModel.onSquareTapped(square("e2"))
        assertEquals(square("e2"), state.selectedSquare)
        assertEquals(setOf(square("e3"), square("e4")), state.legalTargets)

        val selected = state
        viewModel.onSquareTapped(square("e5"))
        assertSame(selected, state)

        viewModel.onSquareTapped(square("e4"))
        assertEquals(Piece(PieceColor.WHITE, PieceType.PAWN), state.game.position[square("e4")])
        assertNull(state.game.position[square("e2")])
        assertEquals(PieceColor.BLACK, state.game.position.sideToMove)
        assertNull(state.selectedSquare)
        assertEquals(emptySet<Square>(), state.legalTargets)

        viewModel.onSquareTapped(square("e7"))
        viewModel.onSquareTapped(square("e5"))
        assertEquals(Piece(PieceColor.BLACK, PieceType.PAWN), state.game.position[square("e5")])
        assertEquals(PieceColor.WHITE, state.game.position.sideToMove)
    }

    @Test
    fun tappingAnotherFriendlyPieceReplacesSelectionAndTappingAgainClearsIt() {
        viewModel.onSquareTapped(square("e2"))
        viewModel.onSquareTapped(square("g1"))
        assertEquals(square("g1"), state.selectedSquare)
        assertEquals(setOf(square("f3"), square("h3")), state.legalTargets)

        viewModel.onSquareTapped(square("g1"))
        assertNull(state.selectedSquare)
        assertEquals(emptySet<Square>(), state.legalTargets)
    }

    @Test
    fun promotionWaitsForAChoiceAndAppliesTheChosenPiece() {
        play("a2", "a4")
        play("h7", "h5")
        play("a4", "a5")
        play("h5", "h4")
        play("a5", "a6")
        play("h4", "h3")
        play("a6", "b7")
        play("h3", "g2")

        val beforePromotion = state.game
        play("b7", "a8")
        assertSame(beforePromotion, state.game)
        assertEquals(
            setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT),
            state.promotionMoves.map { it.promotion }.toSet(),
        )

        viewModel.onPromotionDismissed()
        assertSame(beforePromotion, state.game)
        assertEquals(square("b7"), state.selectedSquare)
        viewModel.onSquareTapped(square("a8"))
        viewModel.onPromotionSelected(PieceType.KNIGHT)

        assertEquals(Piece(PieceColor.WHITE, PieceType.KNIGHT), state.game.position[square("a8")])
        assertEquals(PieceColor.BLACK, state.game.position.sideToMove)
        assertTrue(state.promotionMoves.isEmpty())
    }

    @Test
    fun checkmateClearsSelectionAndIgnoresFurtherBoardTaps() {
        play("f2", "f3")
        play("e7", "e5")
        play("g2", "g4")
        play("d8", "h4")

        val finished = state
        assertEquals(GameOutcome.Checkmate(PieceColor.BLACK), state.game.outcome)
        assertNull(state.selectedSquare)
        assertEquals(emptySet<Square>(), state.legalTargets)

        play("e2", "e4")
        assertSame(finished, state)
    }

    @Test
    fun declaringAnIntendedRepetitionEndsTheGameAndReplayRestoresTheOpening() {
        repeat(2) { cycle ->
            play("g1", "f3")
            play("g8", "f6")
            play("f3", "g1")
            if (cycle == 0) play("f6", "g8")
        }
        assertTrue(state.canClaimDraw)

        viewModel.onDrawClaimsRequested()
        assertTrue(state.showDrawClaims)
        val before = state.game.position
        viewModel.onDrawClaimSelected(state.game.drawClaims.single())
        assertEquals(GameOutcome.Draw(DrawReason.THREEFOLD_REPETITION), state.game.outcome)
        assertSame(before, state.game.position)

        viewModel.onPlayAgain()
        assertEquals(GameOutcome.InProgress, state.game.outcome)
        assertEquals(32, state.game.position.board.size)
        assertEquals(PieceColor.WHITE, state.game.position.sideToMove)
        assertEquals(0, state.game.position.halfmoveClock)
        assertTrue(state.game.drawClaims.isEmpty())
        assertTrue(!state.showDrawClaims)
        assertNull(state.selectedSquare)

        play("e2", "e4")
        assertEquals(PieceColor.BLACK, state.game.position.sideToMove)
    }

    @Test
    fun freshViewModelRequiresContinueAndRestoresTheLastCommittedPosition() {
        play("e2", "e4")
        play("a7", "a6")
        play("e4", "e5")
        play("d7", "d5")
        play("e5", "f6")

        val reopened = newViewModel()
        val saved = reopened.uiState.value
        assertEquals(GameStorageStatus.AWAITING_CONTINUE, saved.storageStatus)
        assertEquals(state.game.position.board, saved.game.position.board)
        assertEquals(PieceColor.WHITE, saved.game.position.sideToMove)
        assertEquals(square("d6"), saved.game.position.enPassantTarget)
        assertNull(saved.selectedSquare)
        reopened.onSquareTapped(square("e5"))
        assertSame(saved, reopened.uiState.value)

        reopened.onContinue()
        reopened.onSquareTapped(square("e5"))
        reopened.onSquareTapped(square("d6"))

        val savedAgain = newViewModel().uiState.value
        assertEquals(Piece(PieceColor.WHITE, PieceType.PAWN), savedAgain.game.position[square("d6")])
        assertNull(savedAgain.game.position[square("d5")])
        assertEquals(PieceColor.BLACK, savedAgain.game.position.sideToMove)
    }

    @Test
    fun failedWriteKeepsLastPositionAndAllowsRetryingTheMove() {
        val disk = createTestGameRepository(path)
        var fail = true
        val retryable = newViewModel(object : GameRepository by disk {
            override fun save(game: GameState) {
                if (fail) throw IOException("test write failure")
                disk.save(game)
            }
        })

        retryable.onSquareTapped(square("e2"))
        retryable.onSquareTapped(square("e4"))
        assertEquals(GameStorageStatus.SAVE_FAILED, retryable.uiState.value.storageStatus)
        assertEquals(PieceColor.WHITE, retryable.uiState.value.game.position.sideToMove)
        assertNull(disk.load())

        fail = false
        retryable.onSquareTapped(square("e4"))
        assertEquals(PieceColor.BLACK, disk.load()?.position?.sideToMove)
        assertEquals(GameStorageStatus.READY, retryable.uiState.value.storageStatus)
    }

    private fun newViewModel(repository: GameRepository = createTestGameRepository(path)) =
        GameViewModel(repository, Dispatchers.Unconfined, CoroutineScope(Dispatchers.Unconfined))

    private fun play(from: String, to: String) {
        viewModel.onSquareTapped(square(from))
        viewModel.onSquareTapped(square(to))
    }

    private fun square(name: String): Square = Square(name[0] - 'a', name[1] - '1')
}
