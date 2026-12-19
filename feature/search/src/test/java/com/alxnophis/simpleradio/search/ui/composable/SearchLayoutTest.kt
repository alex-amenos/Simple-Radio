package com.alxnophis.simpleradio.search.ui.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.alxnophis.simpleradio.core.ui.adaptive.LocalBottomOverlayPadding
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.search.ui.contract.SearchStatus
import com.alxnophis.simpleradio.search.ui.contract.SearchUiState
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeGreaterOrEqualTo
import org.amshove.kluent.shouldBeLessOrEqualTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
internal class SearchLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape phone WHEN Content state is shown THEN filters pane is left of results pane and both are displayed`() {
        show(contentState())

        assertFiltersLeftOfResults()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN portrait phone WHEN Content state is shown THEN filters are above results`() {
        show(contentState())

        composeRule.onNodeWithTag(SearchTags.FILTERS).assertIsDisplayed()
        composeRule.onNodeWithTag(SearchTags.RESULTS).assertIsDisplayed()
        filtersBounds().bottom.value shouldBeLessOrEqualTo resultsBounds().top.value
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun `GIVEN tablet portrait WHEN Content state is shown THEN filters are left of results`() {
        show(contentState())

        assertFiltersLeftOfResults()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape and status Loading WHEN shown THEN the name field is displayed and results pane is present`() {
        show(stateWithStatus(SearchStatus.Loading))

        composeRule.onNodeWithText("Station name").assertIsDisplayed()
        composeRule.onNodeWithTag(SearchTags.RESULTS).assertIsDisplayed()
        assertFiltersLeftOfResults()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape and status Empty WHEN shown THEN the name field is displayed and the empty message is inside the results pane`() {
        show(stateWithStatus(SearchStatus.Empty))

        composeRule.onNodeWithText("Station name").assertIsDisplayed()
        assertInsideResults("No stations found. Try another name or country.")
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape and status Offline WHEN shown THEN the name field is displayed and the offline content is inside the results pane`() {
        show(stateWithStatus(SearchStatus.Offline))

        composeRule.onNodeWithText("Station name").assertIsDisplayed()
        assertInsideResults("Could not load the stations. Check your connection.")
        assertInsideResults("Retry")
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape and status Error WHEN shown THEN the server error copy is inside the results pane`() {
        show(stateWithStatus(SearchStatus.Error))

        assertInsideResults("Could not load the stations. Try again in a moment.")
        assertInsideResults("Retry")
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape WHEN the country field is clicked THEN onSelectCountry is invoked`() {
        var clicks = 0
        show(contentState(), onSelectCountry = { clicks++ })

        countryField().performClick()

        clicks shouldBeEqualTo 1
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun `GIVEN short landscape WHEN shown THEN name and country fields are reachable inside the scrollable filters pane`() {
        var clicks = 0
        show(contentState(), onSelectCountry = { clicks++ })

        composeRule.onNodeWithText("Station name").performScrollTo().assertIsDisplayed()
        countryField().performScrollTo().assertIsDisplayed()
        countryField().performClick()

        clicks shouldBeEqualTo 1
    }

    @Test
    @Config(qualifiers = "w600dp-h960dp-port")
    fun `GIVEN 600dp wide window with an 80dp rail WHEN shown THEN results pane is at least 300dp wide`() {
        composeRule.setContent {
            AppTheme {
                Row(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.width(80.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        SearchScreen(uiState = contentState(), onStationSelected = { _, _ -> }, handleEvent = {})
                    }
                }
            }
        }

        assertFiltersLeftOfResults()
        val results = resultsBounds()
        (results.right - results.left).value shouldBeGreaterOrEqualTo 300f
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun `GIVEN tablet landscape WHEN shown THEN filters pane is at most 340dp wide`() {
        show(contentState())

        val filters = filtersBounds()
        (filters.right - filters.left).value shouldBeLessOrEqualTo 340f
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN portrait and a bottom overlay WHEN scrolled to the last station THEN it is fully above the overlay`() {
        show(manyStationsState(), bottomOverlay = OVERLAY)

        assertLastStationAboveOverlay()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape and a bottom overlay WHEN scrolled to the last station THEN it is fully above the overlay`() {
        show(manyStationsState(), bottomOverlay = OVERLAY)

        assertLastStationAboveOverlay()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN portrait and no bottom overlay WHEN scrolled to the last station THEN it stays within the root bounds`() {
        show(manyStationsState())

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(39)

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        composeRule
            .onNodeWithText("Station 39")
            .getUnclippedBoundsInRoot()
            .bottom.value shouldBeLessOrEqualTo root.bottom.value
    }

    @Test
    @Config(qualifiers = "w640dp-h180dp-land")
    fun `GIVEN very short landscape and a bottom overlay WHEN the filters pane is scrolled to the end THEN the country field is above the overlay`() {
        show(manyStationsState(), bottomOverlay = OVERLAY)

        composeRule.onNodeWithTag(SearchTags.FILTERS).performTouchInput {
            swipeUp()
            swipeUp()
        }

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        countryField().getUnclippedBoundsInRoot().bottom.value shouldBeLessOrEqualTo root.bottom.value - OVERLAY.value + 1f
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN portrait and status Error and a bottom overlay WHEN shown THEN the retry button is above the overlay`() {
        show(stateWithStatus(SearchStatus.Error), bottomOverlay = OVERLAY)

        assertRetryAboveOverlay()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape and status Error and a bottom overlay WHEN shown THEN the retry button is above the overlay`() {
        show(stateWithStatus(SearchStatus.Error), bottomOverlay = OVERLAY)

        assertRetryAboveOverlay()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN results scrolled down WHEN a new search goes through Loading THEN the new results start at the top`() {
        val uiState = mutableStateOf(manyStationsState())
        composeRule.setContent {
            AppTheme {
                SearchScreen(uiState = uiState.value, onStationSelected = { _, _ -> }, handleEvent = {})
            }
        }
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
        composeRule.onNodeWithText("Station 30").assertIsDisplayed()

        uiState.value = stateWithStatus(SearchStatus.Loading)
        composeRule.waitForIdle()
        uiState.value = manyStationsState()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Station 0").assertIsDisplayed()
    }

    private fun assertRetryAboveOverlay() {
        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        val retry = composeRule.onNodeWithText("Retry").getUnclippedBoundsInRoot()
        retry.bottom.value shouldBeLessOrEqualTo root.bottom.value - OVERLAY.value + 1f
    }

    private fun assertLastStationAboveOverlay() {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(39)

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        val last = composeRule.onNodeWithText("Station 39").getUnclippedBoundsInRoot()
        last.bottom.value shouldBeLessOrEqualTo root.bottom.value - OVERLAY.value + 1f
    }

    private fun show(
        uiState: SearchUiState,
        onSelectCountry: () -> Unit = {},
        bottomOverlay: Dp = 0.dp,
    ) {
        composeRule.setContent {
            AppTheme {
                CompositionLocalProvider(LocalBottomOverlayPadding provides bottomOverlay) {
                    SearchScreen(
                        uiState = uiState,
                        onStationSelected = { _, _ -> },
                        onSelectCountry = onSelectCountry,
                        handleEvent = {},
                    )
                }
            }
        }
    }

    private fun countryField() = composeRule.onNode(hasText("Spain") and hasAnyAncestor(hasTestTag(SearchTags.FILTERS)))

    private fun filtersBounds(): DpRect = composeRule.onNodeWithTag(SearchTags.FILTERS).getUnclippedBoundsInRoot()

    private fun resultsBounds(): DpRect = composeRule.onNodeWithTag(SearchTags.RESULTS).getUnclippedBoundsInRoot()

    private fun assertFiltersLeftOfResults() {
        composeRule.onNodeWithTag(SearchTags.FILTERS).assertIsDisplayed()
        composeRule.onNodeWithTag(SearchTags.RESULTS).assertIsDisplayed()
        filtersBounds().right.value shouldBeLessOrEqualTo resultsBounds().left.value
    }

    private companion object {
        val OVERLAY = 80.dp
    }

    private fun assertInsideResults(text: String) {
        val results = resultsBounds()
        val node = composeRule.onNodeWithText(text)
        node.assertIsDisplayed()
        val bounds = node.getUnclippedBoundsInRoot()
        (bounds.left.value >= results.left.value && bounds.right.value <= results.right.value) shouldBeEqualTo true
        (bounds.top.value >= results.top.value && bounds.bottom.value <= results.bottom.value) shouldBeEqualTo true
    }
}
