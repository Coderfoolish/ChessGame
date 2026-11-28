package com.example.chessgame.game

data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
)
