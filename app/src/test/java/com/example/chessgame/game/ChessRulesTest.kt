package com.example.chessgame.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessRulesTest {
    @Test
    fun initialPositionHasStandardMoveCounts() {
        val state = GameState.initial()
        val moves = ChessRules.legalMoves(state.position)

        assertEquals(20, moves.size)
        assertEquals(400, moves.sumOf { move ->
            ChessRules.legalMoves(ChessRules.play(state, move).position).size
        })
    }

    @Test
    fun pinnedRookCanMoveAlongPinButCannotExposeKing() {
        val state = state("e1" to "K", "e2" to "R", "e8" to "r", "a8" to "k")
        val moves = ChessRules.legalMoves(state.position, square("e2"))

        assertEquals(listOf("e3", "e4", "e5", "e6", "e7", "e8").map(::square).toSet(), moves.map { it.to }.toSet())
        assertSame(state, ChessRules.play(state, move("e2", "d2")))

        val next = ChessRules.play(state, move("e2", "e8")).position
        assertNull(next[square("e2")])
        assertEquals(Piece(PieceColor.WHITE, PieceType.ROOK), next[square("e8")])
        assertEquals(PieceColor.BLACK, next.sideToMove)
        assertEquals(0, next.halfmoveClock)
    }

    @Test
    fun checkedSideMustBlockCaptureOrMoveKingToSafety() {
        val state = state(
            "e1" to "K", "c3" to "B", "b5" to "B", "a2" to "P",
            "e8" to "r", "a8" to "k",
        )
        val moves = ChessRules.legalMoves(state.position)

        assertTrue(move("c3", "e5") in moves)
        assertTrue(move("b5", "e8") in moves)
        assertTrue(move("e1", "d1") in moves)
        assertFalse(move("e1", "e2") in moves)
        assertSame(state, ChessRules.play(state, move("a2", "a3")))
        assertEquals(PieceColor.BLACK, ChessRules.play(state, move("c3", "e5")).position.sideToMove)
    }

    @Test
    fun slidingPiecesStopAtFriendlyPiecesAndAtCaptures() {
        val state = state("a1" to "K", "h8" to "k", "d4" to "Q", "d6" to "P", "f6" to "p")
        val moves = ChessRules.legalMoves(state.position, square("d4"))

        assertTrue(move("d4", "d5") in moves)
        assertFalse(move("d4", "d6") in moves)
        assertFalse(move("d4", "d7") in moves)
        assertTrue(move("d4", "f6") in moves)
        assertFalse(move("d4", "g7") in moves)
    }

    @Test
    fun pawnCannotJumpOverBlockerOrCaptureStraightAhead() {
        val state = state("a1" to "K", "h8" to "k", "e2" to "P", "e3" to "p", "f3" to "n")

        assertEquals(listOf(move("e2", "f3")), ChessRules.legalMoves(state.position, square("e2")))
    }

    @Test
    fun enPassantUpdatesBoardAndCannotExposeOwnKing() {
        val setup = arrayOf("e1" to "K", "e5" to "P", "d5" to "p", "a8" to "k")
        val capture = move("e5", "d6")
        val open = state(*setup, enPassantTarget = "d6")
        val pinned = state(*setup, "e8" to "r", enPassantTarget = "d6")

        assertSame(pinned, ChessRules.play(pinned, capture))
        val next = ChessRules.play(open, capture).position
        assertNull(next[square("d5")])
        assertEquals(Piece(PieceColor.WHITE, PieceType.PAWN), next[square("d6")])
        assertEquals(PieceColor.BLACK, next.sideToMove)
        assertNull(next.enPassantTarget)
    }

    @Test
    fun enPassantIsAvailableOnlyInImmediateReplyToDoubleStep() {
        val start = state("e1" to "K", "e5" to "P", "d7" to "p", "a8" to "k", sideToMove = PieceColor.BLACK)
        val afterDoubleStep = ChessRules.play(start, move("d7", "d5"))
        val capture = move("e5", "d6")

        assertEquals(square("d6"), afterDoubleStep.position.enPassantTarget)
        assertTrue(capture in ChessRules.legalMoves(afterDoubleStep.position, capture.from))

        val afterKingMove = ChessRules.play(afterDoubleStep, move("e1", "d1"))
        val whiteToMove = ChessRules.play(afterKingMove, move("a8", "b8"))
        assertNull(whiteToMove.position.enPassantTarget)
        assertSame(whiteToMove, ChessRules.play(whiteToMove, capture))
    }

    @Test
    fun castlingMovesRookAndRejectsAttackedTransitSquare() {
        val setup = arrayOf("e1" to "K", "h1" to "R", "a8" to "k")
        val rights = CastlingRights(true, false, false, false)
        val castle = move("e1", "g1")
        val open = state(*setup, rights = rights)
        val attacked = state(*setup, "f8" to "r", rights = rights)

        assertSame(attacked, ChessRules.play(attacked, castle))
        val next = ChessRules.play(open, castle).position
        assertEquals(Piece(PieceColor.WHITE, PieceType.KING), next[square("g1")])
        assertEquals(Piece(PieceColor.WHITE, PieceType.ROOK), next[square("f1")])
        assertNull(next[square("h1")])
        assertFalse(next.castlingRights.whiteKingside)
    }

    @Test
    fun blackQueensideCastlingRequiresAnUnattackedDestination() {
        val rights = CastlingRights(false, false, false, true)
        val setup = arrayOf("e1" to "K", "a8" to "r", "e8" to "k")
        val open = state(*setup, rights = rights, sideToMove = PieceColor.BLACK)
        val attacked = state(*setup, "c1" to "R", rights = rights, sideToMove = PieceColor.BLACK)
        val castle = move("e8", "c8")

        assertSame(attacked, ChessRules.play(attacked, castle))
        val next = ChessRules.play(open, castle).position
        assertEquals(Piece(PieceColor.BLACK, PieceType.KING), next[square("c8")])
        assertEquals(Piece(PieceColor.BLACK, PieceType.ROOK), next[square("d8")])
        assertNull(next[square("a8")])
        assertFalse(next.castlingRights.blackQueenside)
    }

    @Test
    fun promotionRequiresOneOfFourPieceTypes() {
        val state = state("a1" to "K", "h8" to "k", "d7" to "P")
        val move = move("d7", "d8")
        val choices = setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

        assertEquals(choices.map { move.copy(promotion = it) }.toSet(), ChessRules.legalMoves(state.position, move.from).toSet())
        assertSame(state, ChessRules.play(state, move))
        val next = ChessRules.play(state, move.copy(promotion = PieceType.KNIGHT)).position
        assertEquals(Piece(PieceColor.WHITE, PieceType.KNIGHT), next[move.to])
    }

    @Test
    fun lastMoveDistinguishesCheckmateFromStalemate() {
        val start = state("c6" to "K", "b6" to "Q", "a8" to "k")

        val mate = ChessRules.play(start, move("b6", "b7"))
        assertEquals(GameOutcome.Checkmate(PieceColor.WHITE), mate.outcome)
        assertTrue(ChessRules.legalMoves(mate.position).isEmpty())

        val draw = ChessRules.play(start, move("b6", "c7"))
        assertEquals(GameOutcome.Stalemate, draw.outcome)
        assertTrue(ChessRules.legalMoves(draw.position).isEmpty())

        val reply = move("a8", "a7")
        assertSame(mate, ChessRules.play(mate, reply))
        assertSame(draw, ChessRules.play(draw, reply))
    }

    @Test
    fun promotionChoiceDeterminesWhetherTheGameEnds() {
        val start = state("c6" to "K", "c7" to "P", "a7" to "k")
        val advance = move("c7", "c8")

        val queen = ChessRules.play(start, advance.copy(promotion = PieceType.QUEEN))
        val knight = ChessRules.play(start, advance.copy(promotion = PieceType.KNIGHT))

        assertEquals(GameOutcome.InProgress, start.outcome)
        assertEquals(GameOutcome.Stalemate, queen.outcome)
        assertEquals(GameOutcome.Draw(DrawReason.DEAD_POSITION), knight.outcome)
    }

    @Test
    fun threefoldCanBeClaimedBeforeTheMoveOrAfterThePositionAppears() {
        val beforeThird = knightShuffle(7)
        val intendedMove = move("f6", "g8")
        val intended = DrawClaim(DrawReason.THREEFOLD_REPETITION, intendedMove)

        assertEquals(GameOutcome.InProgress, beforeThird.outcome)
        assertEquals(listOf(intended), beforeThird.drawClaims)
        assertSame(beforeThird, ChessRules.claimDraw(beforeThird, DrawClaim(DrawReason.FIFTY_MOVE_RULE)))

        val declared = ChessRules.claimDraw(beforeThird, intended)
        assertEquals(GameOutcome.Draw(DrawReason.THREEFOLD_REPETITION), declared.outcome)
        assertSame(beforeThird.position, declared.position)
        assertSame(declared, ChessRules.play(declared, intendedMove))

        val third = ChessRules.play(beforeThird, intendedMove)
        assertEquals(GameOutcome.InProgress, third.outcome)
        val current = third.drawClaims.single { it.intendedMove == null }
        assertEquals(DrawReason.THREEFOLD_REPETITION, current.reason)
        assertEquals(GameOutcome.Draw(current.reason), ChessRules.claimDraw(third, current).outcome)
    }

    @Test
    fun fivefoldIsAutomaticAndCountsTheStartingPosition() {
        assertEquals(GameOutcome.InProgress, knightShuffle(15).outcome)
        val fifth = knightShuffle(16)
        assertEquals(GameOutcome.Draw(DrawReason.FIVEFOLD_REPETITION), fifth.outcome)
        assertTrue(fifth.drawClaims.isEmpty())
        assertSame(fifth, ChessRules.play(fifth, move("e2", "e4")))
    }

    @Test
    fun repetitionKeyIncludesTurnCastlingRightsAndOnlyLegalEnPassant() {
        val pieces = arrayOf("e1" to "K", "h1" to "R", "e5" to "P", "d5" to "p", "a8" to "k")
        fun key(game: GameState) = ChessRules.repetitionKey(game.position)
        val plain = key(state(*pieces))
        assertFalse(plain == key(state(*pieces, sideToMove = PieceColor.BLACK)))
        assertFalse(plain == key(state(*pieces, rights = CastlingRights(true, false, false, false))))
        assertFalse(plain == key(state(*pieces, enPassantTarget = "d6")))
        assertEquals(
            key(state(*pieces, "e8" to "r")),
            key(state(*pieces, "e8" to "r", enPassantTarget = "d6")),
        )
    }

    @Test
    fun fiftyMoveClaimUsesBothPliesAndExcludesPawnMovesAndCaptures() {
        val start = state("e1" to "K", "a1" to "R", "h8" to "k", "b2" to "P", "a3" to "p", halfmoveClock = 99)
        val quiet = DrawClaim(DrawReason.FIFTY_MOVE_RULE, move("a1", "a2"))
        assertTrue(quiet in start.drawClaims)
        assertFalse(start.drawClaims.any { it.intendedMove in setOf(null, move("a1", "a3"), move("b2", "b3")) })
        assertEquals(0, ChessRules.play(start, move("a1", "a3")).position.halfmoveClock)
        assertEquals(0, ChessRules.play(start, move("b2", "b3")).position.halfmoveClock)
        assertSame(start.position, ChessRules.claimDraw(start, quiet).position)

        val reached = ChessRules.play(start, requireNotNull(quiet.intendedMove))
        assertEquals(100, reached.position.halfmoveClock)
        assertEquals(GameOutcome.InProgress, reached.outcome)
        val current = reached.drawClaims.single { it.intendedMove == null }
        assertEquals(GameOutcome.Draw(DrawReason.FIFTY_MOVE_RULE), ChessRules.claimDraw(reached, current).outcome)
    }

    @Test
    fun seventyFiveMovesEndAutomaticallyButCheckmateTakesPrecedence() {
        val quiet = state("e1" to "K", "a1" to "R", "h8" to "k", halfmoveClock = 149)
        val mate = state("c6" to "K", "b6" to "Q", "a8" to "k", halfmoveClock = 149)

        assertEquals(GameOutcome.InProgress, quiet.outcome)
        assertEquals(
            GameOutcome.Draw(DrawReason.SEVENTY_FIVE_MOVE_RULE),
            ChessRules.play(quiet, move("a1", "a2")).outcome,
        )
        assertEquals(GameOutcome.Checkmate(PieceColor.WHITE), ChessRules.play(mate, move("b6", "b7")).outcome)
    }

    @Test
    fun deadMaterialEndsTheGameAndCooperativeMateMaterialDoesNot() {
        val dead = GameOutcome.Draw(DrawReason.DEAD_POSITION)
        val kings = arrayOf("e1" to "K", "a8" to "k")
        assertEquals(dead, state(*kings).outcome)
        assertEquals(dead, state(*kings, "c1" to "B", "f8" to "b").outcome)
        assertEquals(GameOutcome.InProgress, state(*kings, "c1" to "B", "c8" to "b").outcome)
        assertEquals(GameOutcome.InProgress, state(*kings, "b1" to "N", "g1" to "N").outcome)

        val capture = state(*kings, "g1" to "N", "f3" to "b")
        assertEquals(dead, ChessRules.play(capture, move("g1", "f3")).outcome)
    }

    @Test
    fun lockedPawnBarrierCanBeDeadEvenWithBothKingsAbleToMove() {
        val wall = ('a'..'h').flatMapIndexed { file, name ->
            val whiteRank = if (file % 2 == 0) 4 else 5
            listOf("$name$whiteRank" to "P", "$name${whiteRank + 1}" to "p")
        }
        val blocked = state("a1" to "K", "h8" to "k", *wall.toTypedArray())
        val open = state("a1" to "K", "h8" to "k", *wall.dropLast(1).toTypedArray())

        assertTrue(ChessRules.legalMoves(blocked.position).isNotEmpty())
        assertEquals(GameOutcome.Draw(DrawReason.DEAD_POSITION), blocked.outcome)
        assertEquals(GameOutcome.InProgress, open.outcome)
    }

    @Test
    fun aForcedCaptureThatLeavesBareKingsIsAlreadyDead() {
        val start = state("c7" to "K", "a7" to "R", "a8" to "k", sideToMove = PieceColor.BLACK)

        assertEquals(listOf(move("a8", "a7")), ChessRules.legalMoves(start.position))
        assertEquals(GameOutcome.Draw(DrawReason.DEAD_POSITION), start.outcome)
    }

    private fun knightShuffle(plies: Int): GameState {
        val cycle = listOf(move("g1", "f3"), move("g8", "f6"), move("f3", "g1"), move("f6", "g8"))
        return (0 until plies).fold(GameState.initial()) { game, ply ->
            ChessRules.play(game, cycle[ply % cycle.size])
        }
    }

    private fun state(
        vararg pieces: Pair<String, String>,
        rights: CastlingRights = CastlingRights(false, false, false, false),
        enPassantTarget: String? = null,
        sideToMove: PieceColor = PieceColor.WHITE,
        halfmoveClock: Int = 3,
    ): GameState {
        val board = pieces.associate { (location, symbol) ->
            val color = if (symbol.single().isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            val type = when (symbol.uppercase()) {
                "K" -> PieceType.KING
                "Q" -> PieceType.QUEEN
                "R" -> PieceType.ROOK
                "B" -> PieceType.BISHOP
                "N" -> PieceType.KNIGHT
                "P" -> PieceType.PAWN
                else -> error("Unknown piece: $symbol")
            }
            square(location) to Piece(color, type)
        }
        return GameState(Position(board, sideToMove, rights, enPassantTarget?.let(::square), halfmoveClock))
    }

    private fun move(from: String, to: String): Move = Move(square(from), square(to))

    private fun square(name: String): Square = Square(name[0] - 'a', name[1] - '1')
}
