package com.example.chessgame

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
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
}
