package com.archive2027

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun opensArchiveGrowthRewardsAndYearbookFromToday() {
        compose.waitUntil(30_000) { compose.onAllNodesWithText("DAILY STAMP").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("DAILY STAMP").assertExists()
        go("Archive", "Favorites")
        go("Growth", "+ New goal")
        go("Rewards", "AVAILABLE BALANCE")
        go("Yearbook", "ANNUAL RETROSPECTIVE")
        compose.onNodeWithText("Collection").performClick()
        compose.onNodeWithText("Browse the archive").assertExists()
        go("Today", "DAILY STAMP")
    }

    private fun go(tab: String, landmark: String) {
        val node = compose.onAllNodesWithText(tab)[0]
        node.performClick()
        compose.onNodeWithText(landmark).assertExists()
    }
}
