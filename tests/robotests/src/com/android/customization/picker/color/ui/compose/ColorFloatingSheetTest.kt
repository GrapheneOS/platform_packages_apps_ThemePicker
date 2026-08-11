/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.customization.picker.color.ui.compose

import android.content.Context
import android.platform.test.annotations.EnableFlags
import android.platform.test.flag.junit.SetFlagsRule
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.filters.SmallTest
import androidx.test.platform.app.InstrumentationRegistry
import com.android.themepicker.R
import com.android.wallpaper.Flags.FLAG_ENABLE_FOCUS_RINGS
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@HiltAndroidTest
@SmallTest
@RunWith(RobolectricTestRunner::class)
class ColorFloatingSheetTest {

    @get:Rule(order = 0) var hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val setFlagsRule = SetFlagsRule()
    @get:Rule(order = 2) val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        hiltRule.inject()
        context = InstrumentationRegistry.getInstrumentation().targetContext
    }

    @Test
    @EnableFlags(FLAG_ENABLE_FOCUS_RINGS)
    fun colorFloatingSheetLanding_displaysPaletteButtonAndDarkModeToggle() {
        var freeformClicked = false
        var darkModeToggled = false

        setContent(
            isDarkMode = false,
            toggleIsDarkMode = { darkModeToggled = true },
            navigateToFreeformPicker = { freeformClicked = true },
        )

        val freeformButtonDesc = context.getString(R.string.freeform_color_picker_button)
        composeTestRule.onNodeWithContentDescription(freeformButtonDesc).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(freeformButtonDesc).performClick()
        assertThat(freeformClicked).isTrue()

        val darkModeTitle = context.getString(R.string.mode_title)
        composeTestRule.onNodeWithText(darkModeTitle).assertIsDisplayed()
        composeTestRule.onNodeWithText(darkModeTitle).performClick()
        assertThat(darkModeToggled).isTrue()
    }

    @Test
    fun colorFloatingSheetLanding_darkModeToggleDisabled_doesNotTriggerCallback() {
        var darkModeToggled = false

        setContent(
            isDarkMode = false,
            isDarkModeToggleEnabled = false,
            toggleIsDarkMode = { darkModeToggled = true },
        )

        val darkModeTitle = context.getString(R.string.mode_title)
        val darkModeNode = composeTestRule.onNodeWithText(darkModeTitle)
        darkModeNode.assertIsDisplayed()
        darkModeNode.performClick()
        assertThat(darkModeToggled).isFalse()
    }

    private fun setContent(
        isDarkMode: Boolean = false,
        toggleIsDarkMode: () -> Unit = {},
        isDarkModeToggleEnabled: Boolean = true,
        isUiColorPreviewEnabled: Boolean = true,
        navigateToFreeformPicker: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                ColorFloatingSheetLanding(
                    isDarkMode = isDarkMode,
                    toggleIsDarkMode = toggleIsDarkMode,
                    isDarkModeToggleEnabled = isDarkModeToggleEnabled,
                    isUiColorPreviewEnabled = isUiColorPreviewEnabled,
                    colorSeedOptions = emptyList(),
                    colorSectionIndices = emptyMap(),
                    selectedColorSeedKey = null,
                    lazyListState = rememberLazyListState(),
                    navigateToVariantPicker = {},
                    navigateToFreeformPicker = navigateToFreeformPicker,
                    modifier = Modifier,
                )
            }
        }
    }
}
