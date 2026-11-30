package com.example.chessgame.data.game

import com.example.chessgame.game.ChessRules
import com.example.chessgame.game.DrawReason
import com.example.chessgame.game.GameOutcome
import com.example.chessgame.game.GameState
import com.example.chessgame.game.Move
import com.example.chessgame.game.PieceColor
import com.example.chessgame.game.Square
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalGameRepositoryTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val path get() = temp.root.resolve("game.bin")

    @Test
    fun reopenedFilePreservesCastlingRightsAndHalfmoveClock() {
        val game = applyMoves(
            GameState.initial(),
            move("h2", "h4"), move("a7", "a6"), move("h1", "h3"),
            move("a6", "a5"), move("h3", "h1"),
        )
        assertNull(createTestGameRepository(path).load())
        createTestGameRepository(path).save(game)

        val reopened = checkNotNull(createTestGameRepository(path).load()).position
        assertEquals(game.position.board, reopened.board)
        assertEquals(PieceColor.BLACK, reopened.sideToMove)
        assertEquals(1, reopened.halfmoveClock)
        assertEquals(game.position.castlingRights, reopened.castlingRights)
        assertFalse(reopened.castlingRights.whiteKingside)
        assertTrue(reopened.castlingRights.whiteQueenside)
        assertTrue(reopened.castlingRights.blackKingside)
        assertTrue(reopened.castlingRights.blackQueenside)
    }

    @Test
    fun repetitionCountsAndAClaimedResultSurviveReopening() {
        val cycle = arrayOf(move("g1", "f3"), move("g8", "f6"), move("f3", "g1"), move("f6", "g8"))
        val third = applyMoves(applyMoves(GameState.initial(), *cycle), *cycle)
        createTestGameRepository(path).save(third)

        val reopened = checkNotNull(createTestGameRepository(path).load())
        val claim = reopened.drawClaims.single { it.intendedMove == null }
        assertEquals(DrawReason.THREEFOLD_REPETITION, claim.reason)
        assertEquals(8, reopened.position.halfmoveClock)
        assertEquals(third.repetitionCounts, reopened.repetitionCounts)
        val fifth = applyMoves(applyMoves(reopened, *cycle), *cycle)
        assertEquals(GameOutcome.Draw(DrawReason.FIVEFOLD_REPETITION), fifth.outcome)

        createTestGameRepository(path).save(ChessRules.claimDraw(reopened, claim))
        val ended = checkNotNull(createTestGameRepository(path).load())
        assertEquals(GameOutcome.Draw(DrawReason.THREEFOLD_REPETITION), ended.outcome)
        assertSame(ended, ChessRules.play(ended, cycle.first()))
    }

    @Test
    fun inProgressAtomicWriteDoesNotReplaceCommittedSave() {
        val committed = applyMoves(GameState.initial(), move("e2", "e4"))
        createTestGameRepository(path).save(committed)
        path.resolveSibling("game.bin.new").writeBytes(byteArrayOf(0, 1))

        val reopened = checkNotNull(createTestGameRepository(path).load())
        assertEquals(committed.position.board, reopened.position.board)
        assertEquals(committed.position.enPassantTarget, reopened.position.enPassantTarget)
    }

    @Test
    fun truncatedSaveFailsToLoadAndCanBeExplicitlyReplaced() {
        path.writeBytes(GameSaveCodec.encode(GameState.initial()).dropLast(1).toByteArray())
        assertThrows(IOException::class.java) { createTestGameRepository(path).load() }

        createTestGameRepository(path).save(GameState.initial())
        val reopened = checkNotNull(createTestGameRepository(path).load())
        assertEquals(GameState.initial().position.board, reopened.position.board)
    }

    @Test
    fun failedReplacementLeavesThePreviousSnapshotIntact() {
        val original = applyMoves(GameState.initial(), move("e2", "e4"))
        val next = applyMoves(original, move("e7", "e5"))
        createTestGameRepository(path).save(original)
        val failing = LocalGameRepository(path) { _, _ -> throw IOException("test replacement failure") }

        assertThrows(IOException::class.java) { failing.save(next) }
        assertEquals(original.position.board, createTestGameRepository(path).load()?.position?.board)
        assertFalse(path.resolveSibling("game.bin.new").exists())
    }

    private fun applyMoves(game: GameState, vararg moves: Move): GameState =
        moves.fold(game, ChessRules::play)

    private fun move(from: String, to: String): Move = Move(square(from), square(to))

    private fun square(name: String): Square = Square(name[0] - 'a', name[1] - '1')
}

internal fun createTestGameRepository(path: File): LocalGameRepository =
    LocalGameRepository(path) { staged, target ->
        Files.move(staged.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }
