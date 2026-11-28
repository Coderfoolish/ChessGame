package com.example.chessgame.game

enum class PieceColor {
    WHITE, BLACK
}

enum class PieceType {
    PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING
}

data class Piece(val color: PieceColor, val type: PieceType)
