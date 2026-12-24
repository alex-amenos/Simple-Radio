package com.alxnophis.simpleradio.countryselector.ui.composable

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.height
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.collections.immutable.toImmutableList
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeGreaterThan
import org.amshove.kluent.shouldBeLessThan
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.countryselector.ui.contract.CountrySelectorEvent
import com.alxnophis.simpleradio.countryselector.ui.contract.CountrySelectorStatus
import com.alxnophis.simpleradio.countryselector.ui.contract.CountrySelectorUiState

private const val KEYBOARD_HEIGHT_PX = 220

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
internal class CountrySelectorBehaviorTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val countries = (10..69).map { Country("C$it", "Country $it") }.toImmutableList()
    private val content =
        CountrySelectorUiState(
            status = CountrySelectorStatus.Content,
            query = "",
            selectedCountryCode = null,
            countries = countries,
        )
    private val events = mutableListOf<CountrySelectorEvent>()
    private var uiState by mutableStateOf(content)
    private lateinit var view: View

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun `GIVEN a short window WHEN the list is scrolled THEN All countries scrolls away with it`() {
        show()

        composeRule.onNodeWithTag(CountrySelectorTags.TAG_LIST).performScrollToIndex(30)

        composeRule.onNodeWithTag(CountrySelectorTags.TAG_ALL_COUNTRIES).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun `GIVEN a short window WHEN the list is swiped up THEN the top bar makes room`() {
        show()
        val before = searchFieldTop()

        composeRule.onNodeWithTag(CountrySelectorTags.TAG_LIST).performTouchInput { swipeUp() }

        searchFieldTop() shouldBeLessThan before
    }

    @Test
    @Config(qualifiers = "w640dp-h240dp-land")
    fun `GIVEN a very short window with an error WHEN scrolled THEN Retry can be used`() {
        uiState = content.copy(status = CountrySelectorStatus.Error)
        show()

        composeRule
            .onNodeWithText("Retry")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        events.last() shouldBeEqualTo CountrySelectorEvent.Retry
    }

    @Test
    fun `GIVEN the state has not caught up WHEN typing THEN the field already shows the text`() {
        show()

        composeRule.onNodeWithTag(CountrySelectorTags.TAG_SEARCH_FIELD).performTextInput("spa")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CountrySelectorTags.TAG_SEARCH_FIELD).assertTextContains("spa")
        events.last() shouldBeEqualTo CountrySelectorEvent.QueryChanged("spa")
    }

    @Test
    fun `GIVEN a restored query WHEN the clear button is clicked THEN the query is cleared`() {
        uiState = content.copy(query = "xy")
        show()

        composeRule.onNodeWithTag(CountrySelectorTags.TAG_CLEAR_BUTTON).performClick()
        composeRule.waitForIdle()

        events.last() shouldBeEqualTo CountrySelectorEvent.QueryChanged("")
        composeRule.onNodeWithTag(CountrySelectorTags.TAG_CLEAR_BUTTON).assertDoesNotExist()
    }

    @Test
    fun `GIVEN a scrolled list WHEN the search changes THEN the list starts from the top`() {
        show { event ->
            if (event is CountrySelectorEvent.QueryChanged) uiState = content.copy(query = event.query)
        }
        composeRule.onNodeWithTag(CountrySelectorTags.TAG_LIST).performScrollToIndex(30)

        composeRule.onNodeWithTag(CountrySelectorTags.TAG_SEARCH_FIELD).performTextInput("C")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Country 10").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN a short window WHEN the keyboard opens THEN the top bar leaves room for the field and the results`() {
        show()

        openKeyboard()

        composeRule.onNodeWithText("Select country").assertDoesNotExist()
        composeRule
            .onNodeWithTag(CountrySelectorTags.TAG_SEARCH_FIELD)
            .getUnclippedBoundsInRoot()
            .height.value shouldBeGreaterThan 55f
        composeRule
            .onNodeWithTag(CountrySelectorTags.TAG_LIST)
            .getUnclippedBoundsInRoot()
            .height.value shouldBeGreaterThan 24f
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN a short window with the keyboard WHEN the results are dragged THEN the field loses focus to close it`() {
        show()
        composeRule.onNodeWithTag(CountrySelectorTags.TAG_SEARCH_FIELD).performClick()
        openKeyboard()

        composeRule.onNodeWithTag(CountrySelectorTags.TAG_LIST).performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CountrySelectorTags.TAG_SEARCH_FIELD).assertIsNotFocused()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN a tall window WHEN the keyboard opens and the results are dragged THEN the top bar and the focus stay`() {
        show()
        composeRule.onNodeWithTag(CountrySelectorTags.TAG_SEARCH_FIELD).performClick()
        openKeyboard()

        composeRule.onNodeWithText("Select country").assertIsDisplayed()
        composeRule.onNodeWithTag(CountrySelectorTags.TAG_LIST).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CountrySelectorTags.TAG_SEARCH_FIELD).assertIsFocused()
    }

    /** Robolectric shows no keyboard, so the insets it would report are dispatched by hand. */
    private fun openKeyboard() {
        composeRule.runOnUiThread {
            val insets =
                WindowInsetsCompat
                    .Builder()
                    .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, KEYBOARD_HEIGHT_PX))
                    .setVisible(WindowInsetsCompat.Type.ime(), true)
                    .build()
            ViewCompat.dispatchApplyWindowInsets(view, insets)
        }
        composeRule.waitForIdle()
    }

    private fun searchFieldTop(): Float =
        composeRule
            .onNodeWithTag(CountrySelectorTags.TAG_SEARCH_FIELD)
            .getUnclippedBoundsInRoot()
            .top.value

    private fun show(onEvent: (CountrySelectorEvent) -> Unit = {}) {
        composeRule.setContent {
            view = LocalView.current
            AppTheme {
                CountrySelectorScreen(
                    uiState = uiState,
                    onCountrySelected = {},
                    onBack = {},
                    handleEvent = {
                        events += it
                        onEvent(it)
                    },
                )
            }
        }
    }
}
