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
        compose.waitUntil(30_000) { compose.onAllNodesWithText("Daily stamp").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Daily stamp").assertExists()
        go("Archive", "Favorites")
        go("Growth", "+ New goal")
        go("Rewards", "Available balance")
        go("Yearbook", "Annual retrospective")
        compose.onNodeWithText("Collection").performClick()
        compose.onNodeWithText("Browse the archive").assertExists()
        go("Today", "Daily stamp")
    }

    private fun go(tab: String, landmark: String) {
        val node = compose.onAllNodesWithText(tab)[0]
        node.performClick()
        compose.onNodeWithText(landmark).assertExists()
    }
}
