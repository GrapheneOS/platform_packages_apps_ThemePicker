/*
 * Copyright (C) 2022 The Android Open Source Project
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
 *
 */

package com.android.customization.model.picker.quickaffordance.data.repository

import android.app.PendingIntent
import android.content.Intent
import android.platform.test.annotations.EnableFlags
import androidx.test.filters.SmallTest
import com.android.customization.picker.quickaffordance.data.repository.KeyguardQuickAffordancePickerRepository
import com.android.systemui.shared.Flags
import com.android.systemui.shared.customization.data.content.CustomizationProviderClient
import com.android.systemui.shared.customization.data.content.FakeCustomizationProviderClient
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@SmallTest
@RunWith(RobolectricTestRunner::class)
class KeyguardQuickAffordancePickerRepositoryTest {

    private lateinit var repository: KeyguardQuickAffordancePickerRepository

    private lateinit var testScope: TestScope
    private lateinit var client: FakeCustomizationProviderClient

    @Before
    fun setUp() {
        client = FakeCustomizationProviderClient()
        val coroutineDispatcher = UnconfinedTestDispatcher()
        testScope = TestScope(coroutineDispatcher)
        Dispatchers.setMain(coroutineDispatcher)

        repository =
            KeyguardQuickAffordancePickerRepository(
                client = client,
                mainScope = testScope.backgroundScope,
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun refreshAffordancesDueToLocaleChange_callsClient() {
        val initialVersion = client.refreshVersion

        repository.refreshAffordancesDueToLocaleChange()

        assertThat(client.refreshVersion).isEqualTo(initialVersion + 1)
    }

    @Test
    fun affordances_updatesReactively() = testScope.runTest {
        assertThat(repository.affordances.first().size).isEqualTo(3)

        client.addAffordance(
            CustomizationProviderClient.Affordance(
                id = "affordance_4",
                name = "affordance_4",
                iconResourceId = 4,
            )
        )
        testScope.advanceUntilIdle()

        assertThat(repository.affordances.first().size).isEqualTo(4)
    }

    @Test
    fun affordances_mapsEnablementFields() = testScope.runTest {
        val id = "affordance_id"
        val title = "Title"
        val explanation = "Explanation"
        val actionText = "Action"
        val actionIntent = Intent("action")
        val cancelIntent = Intent("cancel")
        val configureIntent = Intent("configure")
        client.addAffordance(
            CustomizationProviderClient.Affordance(
                id = id,
                name = "name",
                iconResourceId = 10,
                isEnabled = false,
                enablementTitle = title,
                enablementExplanation = explanation,
                enablementActionText = actionText,
                enablementActionIntent = actionIntent,
                enablementCancelIntent = cancelIntent,
                configureIntent = configureIntent,
            )
        )

        testScope.advanceUntilIdle()

        val affordance = repository.affordances.first().find { it.id == id }
        assertThat(affordance).isNotNull()
        assertThat(affordance?.enablementTitle).isEqualTo(title)
        assertThat(affordance?.enablementExplanation).isEqualTo(explanation)
        assertThat(affordance?.enablementActionText).isEqualTo(actionText)
        assertThat(affordance?.enablementActionIntent).isEqualTo(actionIntent)
        assertThat(affordance?.enablementCancelIntent).isEqualTo(cancelIntent)
        assertThat(affordance?.configureIntent).isEqualTo(configureIntent)
    }

    @Test
    @EnableFlags(Flags.FLAG_APP_LAUNCH_QUICK_AFFORDANCES)
    fun affordances_mapsIconPackageName() = testScope.runTest {
        val id = "affordance_id"
        val packageName = "com.test.package"
        client.addAffordance(
            CustomizationProviderClient.Affordance(
                id = id,
                name = "name",
                iconResourceId = 10,
                iconPackageName = packageName,
            )
        )

        testScope.advanceUntilIdle()

        val affordance = repository.affordances.first().find { it.id == id }
        assertThat(affordance).isNotNull()
        assertThat(affordance?.iconPackageName).isEqualTo(packageName)
    }

    @Test
    @EnableFlags(Flags.FLAG_APP_LAUNCH_QUICK_AFFORDANCES)
    fun hasStagedAppLaunchShortcutChanges_emitsFromClient() = testScope.runTest {
        client.setHasStagedShortcutChanges(false)
        assertThat(repository.hasStagedAppLaunchShortcutChanges.first()).isFalse()

        client.setHasStagedShortcutChanges(true)
        assertThat(repository.hasStagedAppLaunchShortcutChanges.first()).isTrue()
    }

    @Test
    @EnableFlags(Flags.FLAG_APP_LAUNCH_QUICK_AFFORDANCES)
    fun affordances_mapsDeletionFields() = testScope.runTest {
        val id = "affordance_id"
        val deleteTitle = "Delete title"
        val deleteDescription = "Delete description"
        val pendingIntent = mock<PendingIntent>()
        client.addAffordance(
            CustomizationProviderClient.Affordance(
                id = id,
                name = "name",
                iconResourceId = 10,
                deleteTitle = deleteTitle,
                deleteDescription = deleteDescription,
                deleteConfirmationActionIntent = pendingIntent,
            )
        )

        testScope.advanceUntilIdle()

        val affordance = repository.affordances.first().find { it.id == id }
        assertThat(affordance).isNotNull()
        assertThat(affordance?.deleteTitle).isEqualTo(deleteTitle)
        assertThat(affordance?.deleteDescription).isEqualTo(deleteDescription)
        assertThat(affordance?.deleteConfirmationActionIntent).isEqualTo(pendingIntent)
    }
}
