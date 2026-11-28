package com.example.chessgame.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameStateTest {
    @Test
    fun initialBoardMatchesAll64Squares() {
        val position = GameState.initial().position
        val expectedRanks = listOf(
            "RNBQKBNR",
            "PPPPPPPP",
            "........",
            "........",
            "........",
            "........",
            "pppppppp",
            "rnbqkbnr",
        )
        val symbols = mapOf(
            PieceType.ROOK to 'R',
            PieceType.KNIGHT to 'N',
            PieceType.BISHOP to 'B',
            PieceType.QUEEN to 'Q',
            PieceType.KING to 'K',
            PieceType.PAWN to 'P',
        )

        assertEquals(32, position.board.size)
        expectedRanks.forEachIndexed { rank, expectedRank ->
            expectedRank.forEachIndexed { file, expected ->
                val square = Square(file, rank)
                val piece = position[square]
                val actual = if (piece == null) {
                    '.'
                } else {
                    val symbol = symbols.getValue(piece.type)
                    if (piece.color == PieceColor.WHITE) symbol else symbol.lowercaseChar()
                }
                assertEquals("file=$file, rank=$rank", expected, actual)
            }
        }
    }

    @Test
    fun initialPositionStartsWithWhiteAndStandardMoveMetadata() {
        val position = GameState.initial().position

        assertEquals(PieceColor.WHITE, position.sideToMove)
        assertEquals(CastlingRights(true, true, true, true), position.castlingRights)
        assertNull(position.enPassantTarget)
        assertEquals(0, position.halfmoveClock)
    }
}
