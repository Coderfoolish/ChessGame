package com.example.chessgame.game

data class GameState(val position: Position) {
    companion object {
        fun initial(): GameState = GameState(Position.initial())
    }
}
