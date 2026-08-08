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

package com.android.customization.module

import android.content.Context
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class DefaultCustomizationPreferencesTest {

    @get:Rule(order = 0) var hiltRule = HiltAndroidRule(this)

    @Inject @ApplicationContext lateinit var context: Context

    private lateinit var prefs: DefaultCustomizationPreferences

    @Before
    fun setUp() {
        hiltRule.inject()
        prefs = DefaultCustomizationPreferences(context)
    }

    @Test
    fun getSerializedCustomThemes_returnsNullByDefault() {
        assertThat(prefs.getSerializedCustomThemes()).isNull()
    }

    @Test
    fun storeCustomThemes_succeeds() {
        val serializedThemes = "{\"themes\":[]}"
        prefs.storeCustomThemes(serializedThemes)

        assertThat(prefs.getSerializedCustomThemes()).isEqualTo(serializedThemes)
    }

    @Test
    fun getTabVisited_returnsFalseByDefault() {
        assertThat(prefs.getTabVisited("tab_id")).isFalse()
    }

    @Test
    fun setTabVisited_succeeds() {
        prefs.setTabVisited("tab_id")

        assertThat(prefs.getTabVisited("tab_id")).isTrue()
    }

    @Test
    fun getThemedIconEnabled_returnsFalseByDefault() {
        assertThat(prefs.getThemedIconEnabled()).isFalse()
    }

    @Test
    fun setThemedIconEnabled_succeeds() {
        prefs.setThemedIconEnabled(true)

        assertThat(prefs.getThemedIconEnabled()).isTrue()

        prefs.setThemedIconEnabled(false)

        assertThat(prefs.getThemedIconEnabled()).isFalse()
    }

    @Test
    fun getFreeformColorHue_returnsNullByDefault() {
        assertThat(prefs.getFreeformColorHue()).isNull()
    }

    @Test
    fun setFreeformColorHue_succeeds() {
        prefs.setFreeformColorHue(123.4f)

        assertThat(prefs.getFreeformColorHue()).isEqualTo(123.4f)
    }
}
