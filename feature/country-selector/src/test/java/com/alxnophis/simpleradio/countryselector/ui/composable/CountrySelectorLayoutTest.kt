package com.alxnophis.simpleradio.countryselector.ui.composable

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.width
import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.countryselector.ui.contract.CountrySelectorStatus
import com.alxnophis.simpleradio.countryselector.ui.contract.CountrySelectorUiState
import kotlinx.collections.immutable.persistentListOf
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInRange
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
internal class CountrySelectorLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun `GIVEN tablet WHEN displayed THEN content is 600dp wide and centered`() {
        show()

        val root = rootBounds()
        val content = contentBounds()
        content.width.value shouldBeInRange 599f..601f
        (content.left - root.left).value shouldBeInRange (root.right - content.right).value - 1f..(root.right - content.right).value + 1f
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN phone portrait WHEN displayed THEN content fills the width`() {
        show()

        contentBounds().width shouldBeEqualTo rootBounds().width
    }

    private fun show() {
        composeRule.setContent {
            AppTheme {
                CountrySelectorScreen(
                    uiState =
                        CountrySelectorUiState(
                            status = CountrySelectorStatus.Content,
                            query = "",
                            selectedCountryCode = "ES",
                            countries = persistentListOf(Country("AD", "Andorra"), Country("ES", "Spain")),
                        ),
                    onCountrySelected = {},
                    onBack = {},
                    handleEvent = {},
                )
            }
        }
    }

    private fun rootBounds(): DpRect = composeRule.onRoot().getUnclippedBoundsInRoot()

    private fun contentBounds(): DpRect = composeRule.onNodeWithTag(CountrySelectorTags.TAG_CONTENT).getUnclippedBoundsInRoot()
}
