package com.example.chessgame

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import org.junit.Rule
import org.junit.Test

class GameScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun playersAlternateByTappingHighlightedDestinations() {
        compose.onNodeWithText("White to move").assertIsDisplayed()
        compose.onNodeWithContentDescription("e2, White pawn").performTouchInput { click() }.assertIsSelected()

        val e4 = compose.onNodeWithContentDescription("e4, empty")
        e4.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Legal destination"))
        compose.onNodeWithContentDescription("e5, empty").performTouchInput { click() }
        compose.onNodeWithText("White to move").assertIsDisplayed()

        e4.performTouchInput { click() }
        compose.onNodeWithContentDescription("e4, White pawn").assertIsDisplayed()
        compose.onNodeWithText("Black to move").assertIsDisplayed()

        compose.onNodeWithContentDescription("e7, Black pawn").performTouchInput { click() }
        compose.onNodeWithContentDescription("e5, empty").performTouchInput { click() }
        compose.onNodeWithContentDescription("e5, Black pawn").assertIsDisplayed()
        compose.onNodeWithText("White to move").assertIsDisplayed()
    }

    @Test
    fun promotionShowsFourChoicesAndPlacesTheChosenPiece() {
        tapMove("a2, White pawn", "a4, empty")
        tapMove("h7, Black pawn", "h5, empty")
        tapMove("a4, White pawn", "a5, empty")
        tapMove("h5, Black pawn", "h4, empty")
        tapMove("a5, White pawn", "a6, empty")
        tapMove("h4, Black pawn", "h3, empty")
        tapMove("a6, White pawn", "b7, Black pawn")
        tapMove("h3, Black pawn", "g2, White pawn")
        tapMove("b7, White pawn", "a8, Black rook")

        compose.onNodeWithText("Choose a promotion piece").assertIsDisplayed()
        for (piece in listOf("queen", "rook", "bishop", "knight")) {
            compose.onNodeWithText(piece).assertIsDisplayed()
        }
        compose.onNodeWithText("knight").performClick()
        compose.onNodeWithContentDescription("a8, White knight").assertIsDisplayed()
        compose.onNodeWithText("Black to move").assertIsDisplayed()
    }

    @Test
    fun checkmateShowsWinnerAndAllowsPlayingAgain() {
        tapMove("f2, White pawn", "f3, empty")
        tapMove("e7, Black pawn", "e5, empty")
        tapMove("g2, White pawn", "g4, empty")
        tapMove("d8, Black queen", "h4, empty")

        compose.onNodeWithText("Black wins by checkmate").assertIsDisplayed()
        compose.onNodeWithText("White to move").assertDoesNotExist()
        compose.onNodeWithContentDescription("e2, White pawn").assertIsNotEnabled()
        compose.onNodeWithContentDescription("e4, empty").assertIsNotEnabled()

        compose.onNodeWithText("Play again").performClick()
        compose.onNodeWithText("White to move").assertIsDisplayed()
        compose.onNodeWithContentDescription("d8, Black queen").assertIsDisplayed()
        tapMove("e2, White pawn", "e4, empty")
        compose.onNodeWithText("Black to move").assertIsDisplayed()
    }

    @Test
    fun intendedMoveClaimEndsGameWithoutPlayingTheMove() {
        knightCycle()
        tapMove("g1, White knight", "f3, empty")
        tapMove("g8, Black knight", "f6, empty")
        tapMove("f3, White knight", "g1, empty")

        compose.onNodeWithText("Claim draw").performClick()
        compose.onNodeWithText("Declare f6–g8").performClick()
        compose.onNodeWithText("Draw by threefold repetition").assertIsDisplayed()
        compose.onNodeWithContentDescription("f6, Black knight").assertIsNotEnabled()
        compose.onNodeWithContentDescription("g8, empty").assertIsDisplayed()
    }

    @Test
    fun ignoringClaimsEventuallyDrawsAutomatically() {
        repeat(4) { knightCycle() }

        compose.onNodeWithText("Automatic draw by fivefold repetition").assertIsDisplayed()
        compose.onNodeWithText("Claim draw").assertDoesNotExist()
        compose.onNodeWithText("Play again").performClick()
        compose.onNodeWithText("Claim draw").assertDoesNotExist()
        compose.onNodeWithText("White to move").assertIsDisplayed()
    }

    private fun knightCycle() {
        tapMove("g1, White knight", "f3, empty")
        tapMove("g8, Black knight", "f6, empty")
        tapMove("f3, White knight", "g1, empty")
        tapMove("f6, Black knight", "g8, empty")
    }

    private fun tapMove(from: String, to: String) {
        compose.onNodeWithContentDescription(from).performTouchInput { click() }
        compose.onNodeWithContentDescription(to).performTouchInput { click() }
    }
}
