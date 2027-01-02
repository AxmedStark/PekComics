package az.pekstudios.pekcomics

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick

/** The dev app starts with the new comics. */
internal fun ComposeTestRule.openComicsTab() {
    waitUntil(timeoutMillis = 5_000) { runCatching { onNodeWithText("Comics").assertIsDisplayed() }.isSuccess }
    onNodeWithText("Comics").performClick()
}
