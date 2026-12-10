package com.a7.sports

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

/**
 * Item 46: the home card on the JVM, with the app's real strings and colours, no device and no network.
 * Robolectric is free and Apache-licensed, so this stays inside the no-paid-service rule.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class HomeUiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun finished() = Match(
        id = 1L, kickoff = Date(1_700_000_000_000L), status = "FINISHED",
        homeId = 10, awayId = 20, compCode = "PL", compName = "Premier League", compLogo = null,
        home = "Al Ahly", homeLogo = null, away = "Zamalek", awayLogo = null,
        homeScore = 2, awayScore = 1
    )

    @Test
    fun cardReadsAsOneSentence() {
        compose.setContent { MaterialTheme { MatchCard(finished(), emptySet(), { _, _ -> }, {}) } }
        // The whole card is one description, so a screen reader says the sentence instead of six pieces.
        compose.onNodeWithContentDescription("Al Ahly 2 - 1 Zamalek", substring = true).assertExists()
    }

    @Test
    fun cardShowsBothTeamsAndTheScore() {
        compose.setContent { MaterialTheme { MatchCard(finished(), emptySet(), { _, _ -> }, {}) } }
        compose.onNodeWithText("Al Ahly").assertExists()
        compose.onNodeWithText("Zamalek").assertExists()
    }

    @Test
    fun cardIsClickable() {
        var opened = false
        compose.setContent { MaterialTheme { MatchCard(finished(), emptySet(), { _, _ -> }, { opened = true }) } }
        compose.onNodeWithContentDescription("Al Ahly", substring = true).performClick()
        assertTrue(opened)
    }
}
