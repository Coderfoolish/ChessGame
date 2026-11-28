package com.example.chessgame.game

/** Uses zero-based coordinates, with a1 at (0, 0) and h8 at (7, 7). */
data class Square(val file: Int, val rank: Int) {
    init {
        require(file in 0..7 && rank in 0..7) { "Square must be on the board" }
    }
}
