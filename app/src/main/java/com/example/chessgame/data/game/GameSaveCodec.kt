package com.example.chessgame.data.game

import com.example.chessgame.game.CastlingRights
import com.example.chessgame.game.ChessRules
import com.example.chessgame.game.DrawReason
import com.example.chessgame.game.GameState
import com.example.chessgame.game.Piece
import com.example.chessgame.game.PieceColor
import com.example.chessgame.game.PieceType
import com.example.chessgame.game.Position
import com.example.chessgame.game.RepetitionKey
import com.example.chessgame.game.Square
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream

internal object GameSaveCodec {
    private const val MAGIC = 0x43485353
    private const val VERSION = 1
    private const val BOARD_SIZE = 64
    private const val MAX_HALFMOVES = 150

    // Explicit on-disk order so enum declaration order can change independently.
    private val pieceTypes = listOf(
        PieceType.PAWN, PieceType.KNIGHT, PieceType.BISHOP,
        PieceType.ROOK, PieceType.QUEEN, PieceType.KING,
    )
    private val pieces = listOf(null) + listOf(PieceColor.WHITE, PieceColor.BLACK).flatMap { color ->
        pieceTypes.map { Piece(color, it) }
    }
    private val squares = List(BOARD_SIZE) { index -> Square(index % 8, index / 8) }

    fun encode(game: GameState): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(MAGIC)
            output.writeByte(VERSION)
            val position = game.position
            output.writePosition(
                RepetitionKey(position.board, position.sideToMove, position.castlingRights, position.enPassantTarget),
            )
            output.writeByte(position.halfmoveClock)
            output.writeByte(
                when (game.claimedDraw) {
                    null -> 0
                    DrawReason.THREEFOLD_REPETITION -> 1
                    DrawReason.FIFTY_MOVE_RULE -> 2
                    else -> error("Unexpected claimed draw")
                },
            )
            output.writeByte(game.repetitionCounts.size)
            for ((key, count) in game.repetitionCounts) {
                output.writePosition(key)
                output.writeByte(count)
            }
        }
        return bytes.toByteArray()
    }

    fun read(source: InputStream): GameState {
        val input = DataInputStream(source.buffered())
        try {
            require(input.readInt() == MAGIC && input.readUnsignedByte() == VERSION)
            val current = input.readPosition()
            val halfmoves = input.readUnsignedByte()
            require(halfmoves <= MAX_HALFMOVES)
            val claim = when (input.readUnsignedByte()) {
                0 -> null
                1 -> DrawReason.THREEFOLD_REPETITION
                2 -> DrawReason.FIFTY_MOVE_RULE
                else -> errorInSnapshot()
            }
            val size = input.readUnsignedByte()
            require(size in 1..halfmoves + 1)
            val counts = buildMap {
                repeat(size) {
                    val key = input.readPosition()
                    val count = input.readUnsignedByte()
                    require(count in 1..5 && key.castlingRights == current.castlingRights)
                    require(put(key, count) == null)
                }
            }
            require(counts.values.sum() <= halfmoves + 1 && input.read() == -1)

            val position = Position(
                current.board, current.sideToMove, current.castlingRights, current.enPassantTarget, halfmoves,
            )
            require(ChessRules.repetitionKey(position) in counts)
            val game = GameState(position, counts)
            if (claim == null) return game
            require(game.drawClaims.any { it.reason == claim })
            return GameState(position, counts, claim)
        } catch (error: IllegalArgumentException) {
            throw IOException("Invalid saved game", error)
        }
    }

    private fun DataOutputStream.writePosition(key: RepetitionKey) {
        for (square in squares) writeByte(pieces.indexOf(key.board[square]))
        writeByte(if (key.sideToMove == PieceColor.WHITE) 0 else 1)
        val rights = key.castlingRights
        val flags = listOf(rights.whiteKingside, rights.whiteQueenside, rights.blackKingside, rights.blackQueenside)
        writeByte(flags.foldIndexed(0) { index, mask, enabled -> if (enabled) mask or (1 shl index) else mask })
        writeByte(key.enPassantTarget?.let { it.rank * 8 + it.file } ?: BOARD_SIZE)
    }

    private fun DataInputStream.readPosition(): RepetitionKey {
        val board = buildMap {
            for (square in squares) {
                val code = readUnsignedByte()
                require(code in pieces.indices)
                pieces[code]?.let { put(square, it) }
            }
        }
        for (color in listOf(PieceColor.WHITE, PieceColor.BLACK)) {
            require(board.values.count { it == Piece(color, PieceType.KING) } == 1)
        }
        require(board.none { (square, piece) -> piece.type == PieceType.PAWN && (square.rank == 0 || square.rank == 7) })
        val side = when (readUnsignedByte()) {
            0 -> PieceColor.WHITE
            1 -> PieceColor.BLACK
            else -> errorInSnapshot()
        }
        val flags = readUnsignedByte()
        require(flags in 0..15)
        val rights = CastlingRights(flags and 1 != 0, flags and 2 != 0, flags and 4 != 0, flags and 8 != 0)
        val target = readUnsignedByte()
        require(target <= BOARD_SIZE)
        return RepetitionKey(board, side, rights, squares.getOrNull(target))
    }

    private fun errorInSnapshot(): Nothing = throw IllegalArgumentException("Invalid snapshot value")
}
