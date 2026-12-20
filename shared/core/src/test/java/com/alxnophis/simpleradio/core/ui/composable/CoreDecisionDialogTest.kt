package com.alxnophis.simpleradio.core.ui.composable

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import org.amshove.kluent.shouldBeEqualTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class CoreDecisionDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var confirmCount = 0
    private var dismissCount = 0

    private fun text(id: Int): String = ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    private fun setContent() {
        composeRule.setContent {
            AppTheme {
                CoreDecisionDialogContent(
                    title = android.R.string.dialog_alert_title,
                    message = android.R.string.untitled,
                    confirmText = android.R.string.ok,
                    dismissText = android.R.string.cancel,
                    onConfirm = { confirmCount++ },
                    onDismiss = { dismissCount++ },
                )
            }
        }
    }

    @Test
    fun `GIVEN a decision dialog WHEN shown THEN title, message and both buttons are displayed`() {
        setContent()

        composeRule.onNodeWithText(text(android.R.string.dialog_alert_title)).assertIsDisplayed()
        composeRule.onNodeWithText(text(android.R.string.untitled)).assertIsDisplayed()
        composeRule.onNodeWithText(text(android.R.string.ok)).assertIsDisplayed()
        composeRule.onNodeWithText(text(android.R.string.cancel)).assertIsDisplayed()
    }

    @Test
    fun `GIVEN a decision dialog WHEN the confirm button is clicked THEN only onConfirm is called`() {
        setContent()

        composeRule.onNodeWithText(text(android.R.string.ok)).performClick()

        confirmCount shouldBeEqualTo 1
        dismissCount shouldBeEqualTo 0
    }

    @Test
    fun `GIVEN a decision dialog WHEN the dismiss button is clicked THEN only onDismiss is called`() {
        setContent()

        composeRule.onNodeWithText(text(android.R.string.cancel)).performClick()

        dismissCount shouldBeEqualTo 1
        confirmCount shouldBeEqualTo 0
    }
}
