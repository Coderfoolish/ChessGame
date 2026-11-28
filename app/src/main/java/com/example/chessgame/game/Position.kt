package com.example.chessgame.game

import java.util.Collections

data class CastlingRights(
    val whiteKingside: Boolean,
    val whiteQueenside: Boolean,
    val blackKingside: Boolean,
    val blackQueenside: Boolean,
)

class Position(
    board: Map<Square, Piece>,
    val sideToMove: PieceColor,
    val castlingRights: CastlingRights,
    val enPassantTarget: Square?,
    val halfmoveClock: Int,
) {
    val board: Map<Square, Piece> = Collections.unmodifiableMap(board.toMap())

    operator fun get(square: Square): Piece? = board[square]

    companion object {
        fun initial(): Position {
            val backRank = listOf(
                PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
                PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK,
            )
            val board = buildMap {
                backRank.forEachIndexed { file, type ->
                    put(Square(file, 0), Piece(PieceColor.WHITE, type))
                    put(Square(file, 1), Piece(PieceColor.WHITE, PieceType.PAWN))
                    put(Square(file, 6), Piece(PieceColor.BLACK, PieceType.PAWN))
                    put(Square(file, 7), Piece(PieceColor.BLACK, type))
                }
            }
            return Position(
                board = board,
                sideToMove = PieceColor.WHITE,
                castlingRights = CastlingRights(
                    whiteKingside = true,
                    whiteQueenside = true,
                    blackKingside = true,
                    blackQueenside = true,
                ),
                enPassantTarget = null,
                halfmoveClock = 0,
            )
        }
    }
}
