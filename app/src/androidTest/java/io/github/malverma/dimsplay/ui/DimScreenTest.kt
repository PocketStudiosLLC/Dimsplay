package io.github.malverma.dimsplay.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.malverma.dimsplay.data.ScreenFilter
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DimScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var level by mutableIntStateOf(40)
    private var dimming by mutableStateOf(false)
    private var extraDark by mutableStateOf(false)
    private var filter by mutableStateOf(ScreenFilter.OFF)
    private var filterStrength by mutableIntStateOf(60)

    private fun setScreen(showPermissionBanner: Boolean = false) {
        compose.setContent {
            DimsplayTheme {
                DimScreen(
                    level = level,
                    dimming = dimming,
                    extraDark = extraDark,
                    extraDarkAvailable = true,
                    filter = filter,
                    filterStrength = filterStrength,
                    showPermissionBanner = showPermissionBanner,
                    onLevelChange = { level = it },
                    onLevelChangeFinished = {},
                    onExtraDarkChange = { extraDark = it },
                    onFilterChange = { filter = it },
                    onFilterStrengthChange = { filterStrength = it },
                    onFilterStrengthChangeFinished = {},
                    onGrantPermission = {},
                )
            }
        }
    }

    @Test
    fun sliderUpdatesValueLabel() {
        setScreen()

        compose.onNodeWithTag(TAG_SLIDER)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(75f) }

        compose.onNodeWithTag(TAG_LEVEL_VALUE).assertTextEquals("75%")
        compose.onNodeWithTag(TAG_SLIDER).assertRangeInfoEquals(ProgressBarRangeInfo(75f, 0f..100f, steps = 99))
    }

    @Test
    fun ringShowsOverlayState() {
        setScreen()
        compose.onNodeWithTag(TAG_RING_CAPTION).assertTextEquals("OVERLAY OFF")

        dimming = true
        compose.onNodeWithTag(TAG_RING_CAPTION).assertTextEquals("DIM LEVEL")
    }

    @Test
    fun extraDarkSwitchReflectsState() {
        setScreen()

        compose.onNodeWithTag(TAG_EXTRA_DARK).assertIsOff()
        compose.onNodeWithTag(TAG_EXTRA_DARK).performClick().assertIsOn()
    }

    @Test
    fun permissionBannerShownWhenPermissionMissing() {
        setScreen(showPermissionBanner = true)

        compose.onNodeWithText("Grant permission").assertExists()
    }

    @Test
    fun strengthSliderOnlyShownWithFilter() {
        setScreen()

        compose.onNodeWithTag(filterTag(ScreenFilter.OFF)).assertIsSelected()
        compose.onNodeWithTag(TAG_FILTER_STRENGTH).assertDoesNotExist()

        compose.onNodeWithTag(filterTag(ScreenFilter.RED_LIGHT)).performClick().assertIsSelected()
        compose.onNodeWithTag(TAG_FILTER_STRENGTH)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(30f) }
        compose.onNodeWithTag(TAG_FILTER_STRENGTH_VALUE).assertTextEquals("30%")
    }
}
