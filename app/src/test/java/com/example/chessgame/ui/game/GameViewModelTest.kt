package com.example.chessgame.ui.game

import com.example.chessgame.game.Piece
import com.example.chessgame.game.PieceColor
import com.example.chessgame.game.PieceType
import com.example.chessgame.game.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class GameViewModelTest {
    private val viewModel = GameViewModel()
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

    private fun square(name: String): Square = Square(name[0] - 'a', name[1] - '1')
}
