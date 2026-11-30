package com.example.chessgame.game

import kotlin.math.abs

object ChessRules {
    private val orthogonal = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
    private val diagonal = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
    private val adjacent = orthogonal + diagonal
    private val knightOffsets = listOf(
        1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2,
    )
    private val promotions = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

    fun legalMoves(position: Position): List<Move> = legalMoveSequence(position).toList()

    internal fun legalMoveSequence(position: Position): Sequence<Move> =
        position.board.keys.asSequence().flatMap { legalMoves(position, it).asSequence() }

    fun legalMoves(position: Position, from: Square): List<Move> {
        val piece = position[from] ?: return emptyList()
        if (piece.color != position.sideToMove) return emptyList()
        return candidateMoves(position, from, piece).filter { move ->
            kingIsSafe(boardAfter(position, move, piece), piece.color)
        }
    }

    internal fun repetitionKey(position: Position): RepetitionKey {
        val target = position.enPassantTarget?.takeIf { to ->
            val pawn = Piece(position.sideToMove, PieceType.PAWN)
            listOf(-1, 1).any { file ->
                val from = to.offset(file, -pawn.color.forward())
                from != null && position[from] == pawn && Move(from, to) in legalMoves(position, from)
            }
        }
        return RepetitionKey(position.board, position.sideToMove, position.castlingRights, target)
    }

    internal fun outcome(state: GameState): GameOutcome {
        val position = state.position
        val firstMoves = legalMoveSequence(position).take(2).toList()
        if (firstMoves.isEmpty()) {
            val sideToMove = position.sideToMove
            return if (kingIsSafe(position.board, sideToMove)) {
                GameOutcome.Stalemate
            } else {
                GameOutcome.Checkmate(sideToMove.opponent())
            }
        }

        return when {
            DeadPosition.isProven(position, firstMoves.singleOrNull()) -> GameOutcome.Draw(DrawReason.DEAD_POSITION)
            (state.repetitionCounts[repetitionKey(position)] ?: 0) >= 5 ->
                GameOutcome.Draw(DrawReason.FIVEFOLD_REPETITION)
            position.halfmoveClock >= 150 -> GameOutcome.Draw(DrawReason.SEVENTY_FIVE_MOVE_RULE)
            else -> GameOutcome.InProgress
        }
    }

    internal fun drawClaims(state: GameState): List<DrawClaim> {
        if (state.outcome != GameOutcome.InProgress) return emptyList()
        val position = state.position
        val canRepeat = state.repetitionCounts.values.any { it >= 2 }
        if (!canRepeat && position.halfmoveClock < 99) return emptyList()

        return buildList {
            claimReason(state, position, canRepeat, intended = false)?.let { add(DrawClaim(it)) }
            for (move in legalMoves(position)) {
                val next = positionAfter(position, move)
                claimReason(state, next, canRepeat, intended = true)?.let { add(DrawClaim(it, move)) }
            }
        }
    }

    private fun claimReason(
        state: GameState,
        position: Position,
        canRepeat: Boolean,
        intended: Boolean,
    ): DrawReason? {
        val previousOccurrencesNeeded = if (intended) 2 else 3
        return when {
            canRepeat && (state.repetitionCounts[repetitionKey(position)] ?: 0) >= previousOccurrencesNeeded ->
                DrawReason.THREEFOLD_REPETITION
            position.halfmoveClock >= 100 -> DrawReason.FIFTY_MOVE_RULE
            else -> null
        }
    }

    /** A verified claim ends the game before the intended move is played. */
    fun claimDraw(state: GameState, claim: DrawClaim): GameState =
        if (claim in state.drawClaims) GameState(state.position, state.repetitionCounts, claim.reason) else state

    /** Returns the original state when the move is illegal or the game has ended. */
    fun play(state: GameState, move: Move): GameState {
        if (state.outcome != GameOutcome.InProgress) return state
        val position = state.position
        if (move !in legalMoves(position, move.from)) return state

        val next = positionAfter(position, move)
        val key = repetitionKey(next)
        val counts = if (next.halfmoveClock == 0 || next.castlingRights != position.castlingRights) {
            mapOf(key to 1)
        } else {
            state.repetitionCounts + (key to ((state.repetitionCounts[key] ?: 0) + 1))
        }
        return GameState(next, counts)
    }

    internal fun positionAfter(position: Position, move: Move): Position {
        val piece = position.board.getValue(move.from)
        val captured = position[move.to]
        val pawnMove = piece.type == PieceType.PAWN
        return Position(
            board = boardAfter(position, move, piece),
            sideToMove = piece.color.opponent(),
            castlingRights = castlingRightsAfter(position, move, piece, captured),
            enPassantTarget = if (pawnMove && abs(move.to.rank - move.from.rank) == 2) {
                move.from.offset(0, piece.color.forward())
            } else {
                null
            },
            halfmoveClock = if (pawnMove || captured != null) 0 else position.halfmoveClock + 1,
        )
    }

    internal fun isInCheck(position: Position): Boolean =
        !kingIsSafe(position.board, position.sideToMove)

    private fun candidateMoves(position: Position, from: Square, piece: Piece): List<Move> =
        when (piece.type) {
            PieceType.PAWN -> pawnMoves(position, from, piece.color)
            PieceType.KNIGHT -> stepMoves(position, from, piece.color, knightOffsets)
            PieceType.BISHOP -> slidingMoves(position, from, piece.color, diagonal)
            PieceType.ROOK -> slidingMoves(position, from, piece.color, orthogonal)
            PieceType.QUEEN -> slidingMoves(position, from, piece.color, adjacent)
            PieceType.KING -> stepMoves(position, from, piece.color, adjacent) +
                castlingMoves(position, from, piece.color)
        }

    private fun stepMoves(
        position: Position,
        from: Square,
        color: PieceColor,
        offsets: List<Pair<Int, Int>>,
    ): List<Move> = offsets.mapNotNull { (file, rank) ->
        val to = from.offset(file, rank) ?: return@mapNotNull null
        val target = position[to]
        if (target == null || target.canBeCapturedBy(color)) Move(from, to) else null
    }

    private fun slidingMoves(
        position: Position,
        from: Square,
        color: PieceColor,
        directions: List<Pair<Int, Int>>,
    ): List<Move> = buildList {
        for ((file, rank) in directions) {
            var to = from.offset(file, rank)
            while (to != null) {
                val target = position[to]
                if (target == null || target.canBeCapturedBy(color)) add(Move(from, to))
                if (target != null) break
                to = to.offset(file, rank)
            }
        }
    }

    private fun pawnMoves(position: Position, from: Square, color: PieceColor): List<Move> =
        buildList {
            val forward = color.forward()
            val oneStep = from.offset(0, forward)
            if (oneStep != null && position[oneStep] == null) {
                addAll(pawnMovesTo(from, oneStep))
                val startRank = color.homeRank() + forward
                val twoSteps = from.offset(0, 2 * forward)
                if (from.rank == startRank && twoSteps != null && position[twoSteps] == null) {
                    add(Move(from, twoSteps))
                }
            }
            for (file in listOf(-1, 1)) {
                val to = from.offset(file, forward) ?: continue
                val target = position[to]
                if (target?.canBeCapturedBy(color) == true ||
                    (target == null && to == position.enPassantTarget &&
                        from.rank == color.homeRank() + 4 * forward &&
                        position[Square(to.file, from.rank)] == Piece(color.opponent(), PieceType.PAWN))
                ) {
                    addAll(pawnMovesTo(from, to))
                }
            }
        }

    private fun pawnMovesTo(from: Square, to: Square): List<Move> =
        if (to.rank == 0 || to.rank == 7) {
            promotions.map { Move(from, to, it) }
        } else {
            listOf(Move(from, to))
        }

    private fun castlingMoves(position: Position, from: Square, color: PieceColor): List<Move> {
        val rank = color.homeRank()
        val enemy = color.opponent()
        if (from != Square(4, rank) || isAttacked(position.board, from, enemy)) return emptyList()
        val rights = position.castlingRights
        val kingside = if (color == PieceColor.WHITE) rights.whiteKingside else rights.blackKingside
        val queenside = if (color == PieceColor.WHITE) rights.whiteQueenside else rights.blackQueenside
        val rook = Piece(color, PieceType.ROOK)
        return buildList {
            if (kingside && position[Square(7, rank)] == rook &&
                (5..6).all { position[Square(it, rank)] == null } &&
                !isAttacked(position.board, Square(5, rank), enemy)
            ) {
                add(Move(from, Square(6, rank)))
            }
            if (queenside && position[Square(0, rank)] == rook &&
                (1..3).all { position[Square(it, rank)] == null } &&
                !isAttacked(position.board, Square(3, rank), enemy)
            ) {
                add(Move(from, Square(2, rank)))
            }
        }
    }

    private fun boardAfter(position: Position, move: Move, piece: Piece): Map<Square, Piece> =
        position.board.toMutableMap().apply {
            remove(move.from)
            if (piece.type == PieceType.PAWN && move.from.file != move.to.file && position[move.to] == null) {
                remove(Square(move.to.file, move.from.rank))
            }
            if (piece.type == PieceType.KING && abs(move.to.file - move.from.file) == 2) {
                val kingside = move.to.file == 6
                val rookFrom = Square(if (kingside) 7 else 0, move.from.rank)
                val rookTo = Square(if (kingside) 5 else 3, move.from.rank)
                put(rookTo, getValue(rookFrom))
                remove(rookFrom)
            }
            put(move.to, piece.copy(type = move.promotion ?: piece.type))
        }

    private fun kingIsSafe(board: Map<Square, Piece>, color: PieceColor): Boolean {
        val king = board.entries.firstOrNull { it.value == Piece(color, PieceType.KING) } ?: return false
        return !isAttacked(board, king.key, color.opponent())
    }

    private fun isAttacked(board: Map<Square, Piece>, square: Square, by: PieceColor): Boolean {
        val pawn = Piece(by, PieceType.PAWN)
        val knight = Piece(by, PieceType.KNIGHT)
        val king = Piece(by, PieceType.KING)
        return listOf(-1, 1).any { board[square.offset(it, -by.forward())] == pawn } ||
            knightOffsets.any { (file, rank) -> board[square.offset(file, rank)] == knight } ||
            adjacent.any { (file, rank) -> board[square.offset(file, rank)] == king } ||
            orthogonal.any { (file, rank) -> rayAttacks(board, square, file, rank, by, PieceType.ROOK) } ||
            diagonal.any { (file, rank) -> rayAttacks(board, square, file, rank, by, PieceType.BISHOP) }
    }

    private fun rayAttacks(
        board: Map<Square, Piece>,
        from: Square,
        file: Int,
        rank: Int,
        by: PieceColor,
        slider: PieceType,
    ): Boolean {
        var square = from.offset(file, rank)
        while (square != null) {
            val piece = board[square]
            if (piece != null) return piece.color == by && (piece.type == slider || piece.type == PieceType.QUEEN)
            square = square.offset(file, rank)
        }
        return false
    }

    private fun castlingRightsAfter(
        position: Position,
        move: Move,
        piece: Piece,
        captured: Piece?,
    ): CastlingRights {
        fun retains(color: PieceColor, rookFile: Int): Boolean {
            val corner = Square(rookFile, color.homeRank())
            val kingMoved = piece.color == color && piece.type == PieceType.KING
            val rook = Piece(color, PieceType.ROOK)
            return !kingMoved && !(move.from == corner && piece == rook) &&
                !(move.to == corner && captured == rook)
        }

        val rights = position.castlingRights
        return CastlingRights(
            whiteKingside = rights.whiteKingside && retains(PieceColor.WHITE, 7),
            whiteQueenside = rights.whiteQueenside && retains(PieceColor.WHITE, 0),
            blackKingside = rights.blackKingside && retains(PieceColor.BLACK, 7),
            blackQueenside = rights.blackQueenside && retains(PieceColor.BLACK, 0),
        )
    }

    private fun Piece.canBeCapturedBy(attacker: PieceColor): Boolean =
        color != attacker && type != PieceType.KING

    private fun PieceColor.homeRank(): Int = if (this == PieceColor.WHITE) 0 else 7
}

internal fun PieceColor.opponent(): PieceColor =
    if (this == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

internal fun PieceColor.forward(): Int = if (this == PieceColor.WHITE) 1 else -1

internal fun Square.offset(fileDelta: Int, rankDelta: Int): Square? {
    val nextFile = file + fileDelta
    val nextRank = rank + rankDelta
    return if (nextFile in 0..7 && nextRank in 0..7) Square(nextFile, nextRank) else null
}
