package com.bilgebahce.app

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.bilgebahce.core.model.DeviceFormFactor
import com.bilgebahce.core.ui.BilgeBahceTheme
import com.bilgebahce.core.ui.adaptiveClickable
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TvFocusNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tvAdaptiveClickableRespondsAndRenders() {
        var clicked = false
        composeRule.setContent {
            BilgeBahceTheme(formFactor = DeviceFormFactor.TV) {
                Text(
                    text = "Matematik",
                    modifier = Modifier
                        .testTag("math_tile")
                        .adaptiveClickable { clicked = true }
                )
            }
        }
        composeRule.onNodeWithTag("math_tile").assertIsDisplayed().performClick()
        assertTrue(clicked)
    }
}
