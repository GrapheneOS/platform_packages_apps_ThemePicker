/*
 * Copyright (C) 2025 The Android Open Source Project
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

package com.android.customization.picker.quickaffordance.ui.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Looper
import android.platform.test.annotations.DisableFlags
import android.platform.test.annotations.EnableFlags
import android.platform.test.flag.junit.SetFlagsRule
import androidx.test.filters.SmallTest
import androidx.test.platform.app.InstrumentationRegistry
import com.android.customization.module.logging.TestThemesUserEventLogger
import com.android.customization.picker.quickaffordance.data.repository.KeyguardQuickAffordancePickerRepository
import com.android.customization.picker.quickaffordance.domain.interactor.KeyguardQuickAffordancePickerInteractor
import com.android.systemui.shared.Flags
import com.android.systemui.shared.Flags.FLAG_ENABLE_LOCKSCREEN_SHORTCUT_ENABLEMENT_DIALOG_CUSTOMIZATION
import com.android.systemui.shared.customization.data.content.CustomizationProviderClient
import com.android.systemui.shared.customization.data.content.FakeCustomizationProviderClient
import com.android.systemui.shared.keyguard.shared.model.KeyguardQuickAffordanceSlots
import com.android.systemui.shared.quickaffordance.shared.model.KeyguardPreviewConstants
import com.android.themepicker.R
import com.android.wallpaper.picker.broadcast.BroadcastDispatcher
import com.android.wallpaper.picker.common.icon.ui.viewmodel.Icon
import com.android.wallpaper.picker.common.text.ui.viewmodel.Text
import com.android.wallpaper.picker.customization.ui.viewmodel.FloatingToolbarTabViewModel
import com.android.wallpaper.picker.option.ui.viewmodel.OptionItemViewModel2
import com.android.wallpaper.testing.collectLastValue
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.spy
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@SmallTest
@RunWith(RobolectricTestRunner::class)
class KeyguardQuickAffordancePickerViewModel2Test {

    @get:Rule val setFlagsRule = SetFlagsRule()

    private val logger = TestThemesUserEventLogger()

    private lateinit var underTest: KeyguardQuickAffordancePickerViewModel2

    private lateinit var context: Context
    private lateinit var testDispatcher: TestDispatcher
    private lateinit var testScope: TestScope
    private lateinit var client: FakeCustomizationProviderClient
    private lateinit var broadcastDispatcher: BroadcastDispatcher

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        broadcastDispatcher = BroadcastDispatcher(context, Looper.getMainLooper())
        testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        testScope = TestScope(testDispatcher)
        client = spy(FakeCustomizationProviderClient())
        val quickAffordanceInteractor =
            KeyguardQuickAffordancePickerInteractor(
                repository =
                    KeyguardQuickAffordancePickerRepository(
                        client = client,
                        mainScope = testScope.backgroundScope,
                    ),
                client = client,
            )
        underTest =
            KeyguardQuickAffordancePickerViewModel2(
                applicationContext = context,
                quickAffordanceInteractor = quickAffordanceInteractor,
                logger = logger,
                broadcastDispatcher = broadcastDispatcher,
                viewModelScope = testScope.backgroundScope,
                initialDeepLinkShortcutSlotId = null,
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun selectedSlotIdUpdates_whenClickingOnTabsAndCallingResetPreview() = testScope.runTest {
        val selectedSlotId = collectLastValue(underTest.selectedSlotId)
        val tabs = collectLastValue(underTest.tabs)

        // Default selected slot ID is bottom_start
        assertThat(selectedSlotId()).isEqualTo(KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START)

        // Click on tab1
        val tab1 = tabs()?.get(1) ?: throw NullPointerException("secondTab should not be null.")
        tab1.onClick?.invoke()
        assertThat(selectedSlotId()).isEqualTo(KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END)

        underTest.resetPreview()
        assertThat(selectedSlotId()).isEqualTo(KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START)
    }

    @Test
    fun selectedQuickAffordancesMapUpdates_whenClickingOnQuickAffordanceOptionsAndCallingResetPreview() =
        testScope.runTest {
            val previewingQuickAffordances = collectLastValue(underTest.previewingQuickAffordances)

            val tabs = collectLastValue(underTest.tabs)
            val quickAffordances = collectLastValue(underTest.quickAffordances)

            // Default selectedQuickAffordances is an empty map
            assertThat(previewingQuickAffordances())
                .isEqualTo(
                    mapOf(
                        KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START to
                            KeyguardPreviewConstants.KEYGUARD_QUICK_AFFORDANCE_ID_NONE,
                        KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END to
                            KeyguardPreviewConstants.KEYGUARD_QUICK_AFFORDANCE_ID_NONE,
                    )
                )

            // Click on quick affordance 1 when selected slot ID is bottom_start
            val onClickAffordance1 =
                collectLastValue(quickAffordances()?.get(1)?.onClicked ?: emptyFlow())
            onClickAffordance1()?.invoke()
            assertThat(previewingQuickAffordances())
                .isEqualTo(
                    mapOf(
                        KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START to
                            FakeCustomizationProviderClient.AFFORDANCE_1,
                        KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END to
                            KeyguardPreviewConstants.KEYGUARD_QUICK_AFFORDANCE_ID_NONE,
                    )
                )

            // Click on tab 1 to change the selected slot ID to bottom_end and click on quick
            // affordance 2
            tabs()?.get(1)?.onClick?.invoke()
            val onClickAffordance2 =
                collectLastValue(quickAffordances()?.get(2)?.onClicked ?: emptyFlow())
            onClickAffordance2()?.invoke()
            assertThat(previewingQuickAffordances())
                .isEqualTo(
                    mapOf(
                        KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START to
                            FakeCustomizationProviderClient.AFFORDANCE_1,
                        KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END to
                            FakeCustomizationProviderClient.AFFORDANCE_2,
                    )
                )

            underTest.resetPreview()
            assertThat(previewingQuickAffordances())
                .isEqualTo(
                    mapOf(
                        KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START to
                            KeyguardPreviewConstants.KEYGUARD_QUICK_AFFORDANCE_ID_NONE,
                        KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END to
                            KeyguardPreviewConstants.KEYGUARD_QUICK_AFFORDANCE_ID_NONE,
                    )
                )
        }

    @Test
    fun tabsUpdates_whenClickingOnTabsAndQuickAffordanceOptions() = testScope.runTest {
        val tabs = collectLastValue(underTest.tabs)

        val quickAffordances = collectLastValue(underTest.quickAffordances)

        // Default state of the 2 tabs
        assertTabUiState(
            tab = tabs()?.get(0),
            icon = Icon.Resource(R.drawable.link_off, null),
            text = "Left shortcut",
            isSelected = true,
        )
        assertTabUiState(
            tab = tabs()?.get(1),
            icon = Icon.Resource(R.drawable.link_off, null),
            text = "Right shortcut",
            isSelected = false,
        )

        // Click on tab 1
        tabs()?.get(1)?.onClick?.invoke()
        assertTabUiState(
            tab = tabs()?.get(0),
            icon = Icon.Resource(R.drawable.link_off, null),
            text = "Left shortcut",
            isSelected = false,
        )
        val tab1 = tabs()?.get(1)
        assertTabUiState(
            tab = tab1,
            icon = Icon.Resource(R.drawable.link_off, null),
            text = "Right shortcut",
            isSelected = true,
        )

        // Click on quick affordance 1 when tab 1 is selected. Icon should change
        val clickOnQuickAffordance1 =
            collectLastValue(quickAffordances()?.get(1)?.onClicked ?: emptyFlow())
        clickOnQuickAffordance1()?.invoke()
        assertTabUiState(
            tab = tabs()?.get(1),
            icon =
                Icon.Loaded(FakeCustomizationProviderClient.ICON_1, Text.Loaded("Right shortcut")),
            text = "Right shortcut",
            isSelected = true,
        )
    }

    @Test
    @EnableFlags(FLAG_ENABLE_LOCKSCREEN_SHORTCUT_ENABLEMENT_DIALOG_CUSTOMIZATION)
    fun disabledAffordanceClick_flagOn_customHeadlineApplied() = testScope.runTest {
        val title = "Title"
        client.addAffordance(
            CustomizationProviderClient.Affordance(
                id = "disabled_affordance",
                name = "Disabled Affordance",
                iconResourceId = 10,
                isEnabled = false,
                enablementTitle = title,
            )
        )

        val quickAffordances = collectLastValue(underTest.quickAffordances)
        val disabledAffordance = quickAffordances()?.lastOrNull()
        assertThat(disabledAffordance).isNotNull()
        val onClick = collectLastValue(disabledAffordance!!.onClicked)
        onClick()?.invoke()

        val dialog = collectLastValue(underTest.dialog)
        assertThat(dialog()).isNotNull()
        assertThat(dialog()?.headline?.asString(context)).isEqualTo(title)
    }

    @Test
    @DisableFlags(FLAG_ENABLE_LOCKSCREEN_SHORTCUT_ENABLEMENT_DIALOG_CUSTOMIZATION)
    fun disabledAffordanceClick_flagOff_customHeadlineAndCancelIntentIgnored() = testScope.runTest {
        val title = "Title"
        val cancelIntent = Intent("action_cancel")
        client.addAffordance(
            CustomizationProviderClient.Affordance(
                id = "disabled_affordance",
                name = "Disabled Affordance",
                iconResourceId = 10,
                isEnabled = false,
                enablementTitle = title,
                enablementCancelIntent = cancelIntent,
            )
        )

        val quickAffordances = collectLastValue(underTest.quickAffordances)
        val disabledAffordance = quickAffordances()?.lastOrNull()
        assertThat(disabledAffordance).isNotNull()
        val onClick = collectLastValue(disabledAffordance!!.onClicked)
        onClick()?.invoke()

        val dialog = collectLastValue(underTest.dialog)
        assertThat(dialog()).isNotNull()
        assertThat(dialog()?.headline?.asString(context))
            .isEqualTo(context.getString(R.string.keyguard_affordance_enablement_dialog_headline))

        dialog()?.onCanceled?.invoke()
        val activityStartRequest = collectLastValue(underTest.activityStartRequests)
        assertThat(activityStartRequest()).isNull()

        val cancelButton = dialog()?.buttons?.firstOrNull()
        assertThat(cancelButton).isNotNull()
        cancelButton?.onClicked?.invoke()
        assertThat(activityStartRequest()).isNull()
    }

    @Test
    @EnableFlags(FLAG_ENABLE_LOCKSCREEN_SHORTCUT_ENABLEMENT_DIALOG_CUSTOMIZATION)
    fun disabledAffordanceClick_withCancelIntent_dialogCanceled_launchesCancelIntent() =
        testScope.runTest {
            val cancelIntent = Intent("action_cancel")
            client.addAffordance(
                CustomizationProviderClient.Affordance(
                    id = "disabled_affordance",
                    name = "Disabled Affordance",
                    iconResourceId = 10,
                    isEnabled = false,
                    enablementCancelIntent = cancelIntent,
                )
            )

            val quickAffordances = collectLastValue(underTest.quickAffordances)
            val disabledAffordance = quickAffordances()?.lastOrNull()
            assertThat(disabledAffordance).isNotNull()
            val onClick = collectLastValue(disabledAffordance!!.onClicked)
            onClick()?.invoke()
            val dialog = collectLastValue(underTest.dialog)
            assertThat(dialog()).isNotNull()
            dialog()?.onCanceled?.invoke()

            val activityStartRequest = collectLastValue(underTest.activityStartRequests)
            assertThat(activityStartRequest()).isEqualTo(cancelIntent)
        }

    @Test
    @EnableFlags(FLAG_ENABLE_LOCKSCREEN_SHORTCUT_ENABLEMENT_DIALOG_CUSTOMIZATION)
    fun disabledAffordanceClick_withCancelIntent_cancelClicked_launchesCancelIntent() =
        testScope.runTest {
            val cancelIntent = Intent("action_cancel")
            client.addAffordance(
                CustomizationProviderClient.Affordance(
                    id = "disabled_affordance",
                    name = "Disabled Affordance",
                    iconResourceId = 10,
                    isEnabled = false,
                    enablementCancelIntent = cancelIntent,
                )
            )

            val quickAffordances = collectLastValue(underTest.quickAffordances)
            val disabledAffordance = quickAffordances()?.lastOrNull()
            assertThat(disabledAffordance).isNotNull()
            val onClick = collectLastValue(disabledAffordance!!.onClicked)
            onClick()?.invoke()
            val dialog = collectLastValue(underTest.dialog)
            assertThat(dialog()).isNotNull()
            val cancelButton = dialog()?.buttons?.firstOrNull()
            assertThat(cancelButton).isNotNull()
            cancelButton?.onClicked?.invoke()

            val activityStartRequest = collectLastValue(underTest.activityStartRequests)
            assertThat(activityStartRequest()).isEqualTo(cancelIntent)
        }

    @Test
    fun quickAffordancesUpdates_whenClickingOnTabsAndQuickAffordanceOptions() = testScope.runTest {
        val quickAffordances = collectLastValue(underTest.quickAffordances)

        val tabs = collectLastValue(underTest.tabs)

        // The default quickAffordances snapshot
        assertThat(quickAffordances()?.size).isEqualTo(4)
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(0),
            key = "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START}::none",
            icon = Icon.Resource(R.drawable.link_off, null),
            text = Text.Resource(R.string.keyguard_affordance_none),
            isSelected = true,
        )
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(1),
            key =
                "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START}::${FakeCustomizationProviderClient.AFFORDANCE_1}",
            icon = Icon.Loaded(FakeCustomizationProviderClient.ICON_1, null),
            text = Text.Loaded(FakeCustomizationProviderClient.AFFORDANCE_1),
            isSelected = false,
        )
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(2),
            key =
                "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START}::${FakeCustomizationProviderClient.AFFORDANCE_2}",
            icon = Icon.Loaded(FakeCustomizationProviderClient.ICON_2, null),
            text = Text.Loaded(FakeCustomizationProviderClient.AFFORDANCE_2),
            isSelected = false,
        )
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(3),
            key =
                "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START}::${FakeCustomizationProviderClient.AFFORDANCE_3}",
            icon = Icon.Loaded(FakeCustomizationProviderClient.ICON_3, null),
            text = Text.Loaded(FakeCustomizationProviderClient.AFFORDANCE_3),
            isSelected = false,
        )

        // Click on quick affordance 2. Quick affordance 0 will be unselected and quick
        // affordance 2 will be selected.
        val onClickQuickAffordance2 =
            collectLastValue(quickAffordances()?.get(2)?.onClicked ?: emptyFlow())
        onClickQuickAffordance2()?.invoke()
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(0),
            key = "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START}::none",
            icon = Icon.Resource(R.drawable.link_off, null),
            text = Text.Resource(R.string.keyguard_affordance_none),
            isSelected = false,
        )
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(2),
            key =
                "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START}::${FakeCustomizationProviderClient.AFFORDANCE_2}",
            icon = Icon.Loaded(FakeCustomizationProviderClient.ICON_2, null),
            text = Text.Loaded(FakeCustomizationProviderClient.AFFORDANCE_2),
            isSelected = true,
        )

        tabs()?.get(1)?.onClick?.invoke()
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(0),
            key = "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END}::none",
            icon = Icon.Resource(R.drawable.link_off, null),
            text = Text.Resource(R.string.keyguard_affordance_none),
            isSelected = true,
        )
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(1),
            key =
                "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END}::${FakeCustomizationProviderClient.AFFORDANCE_1}",
            icon = Icon.Loaded(FakeCustomizationProviderClient.ICON_1, null),
            text = Text.Loaded(FakeCustomizationProviderClient.AFFORDANCE_1),
            isSelected = false,
        )
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(2),
            key =
                "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END}::${FakeCustomizationProviderClient.AFFORDANCE_2}",
            icon = Icon.Loaded(FakeCustomizationProviderClient.ICON_2, null),
            text = Text.Loaded(FakeCustomizationProviderClient.AFFORDANCE_2),
            isSelected = false,
        )
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(3),
            key =
                "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END}::${FakeCustomizationProviderClient.AFFORDANCE_3}",
            icon = Icon.Loaded(FakeCustomizationProviderClient.ICON_3, null),
            text = Text.Loaded(FakeCustomizationProviderClient.AFFORDANCE_3),
            isSelected = false,
        )

        // When tab 1 is selected, click on quick affordance 3. Quick affordance 0 will be
        // unselected and quick affordance 3 will be selected.
        val onClickQuickAffordance3 =
            collectLastValue(quickAffordances()?.get(3)?.onClicked ?: emptyFlow())
        onClickQuickAffordance3()?.invoke()
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(0),
            key = "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END}::none",
            icon = Icon.Resource(R.drawable.link_off, null),
            text = Text.Resource(R.string.keyguard_affordance_none),
            isSelected = false,
        )
        assertQuickAffordance(
            testScope = this,
            quickAffordance = quickAffordances()?.get(3),
            key =
                "${KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END}::${FakeCustomizationProviderClient.AFFORDANCE_3}",
            icon = Icon.Loaded(FakeCustomizationProviderClient.ICON_3, null),
            text = Text.Loaded(FakeCustomizationProviderClient.AFFORDANCE_3),
            isSelected = true,
        )
    }

    @Test
    fun loggerShouldLogAndClientShouldUpdate_whenOnApply() = testScope.runTest {
        val onApply = collectLastValue(underTest.onApply)

        val tabs = collectLastValue(underTest.tabs)
        val quickAffordances = collectLastValue(underTest.quickAffordances)

        // Select the preview quick affordances
        val onClickAffordance1 =
            collectLastValue(quickAffordances()?.get(1)?.onClicked ?: emptyFlow())
        onClickAffordance1()?.invoke()
        tabs()?.get(1)?.onClick?.invoke()
        val onClickAffordance2 =
            collectLastValue(quickAffordances()?.get(2)?.onClicked ?: emptyFlow())
        onClickAffordance2()?.invoke()

        onApply()?.invoke()
        assertThat(client.querySelections())
            .isEqualTo(
                listOf(
                    CustomizationProviderClient.Selection(
                        slotId = KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START,
                        affordanceId = FakeCustomizationProviderClient.AFFORDANCE_1,
                        affordanceName = FakeCustomizationProviderClient.AFFORDANCE_1,
                    ),
                    CustomizationProviderClient.Selection(
                        slotId = KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END,
                        affordanceId = FakeCustomizationProviderClient.AFFORDANCE_2,
                        affordanceName = FakeCustomizationProviderClient.AFFORDANCE_2,
                    ),
                )
            )
        assertThat(logger.shortcutLogs)
            .isEqualTo(
                listOf(
                    FakeCustomizationProviderClient.AFFORDANCE_1 to
                        KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_START,
                    FakeCustomizationProviderClient.AFFORDANCE_2 to
                        KeyguardQuickAffordanceSlots.SLOT_ID_BOTTOM_END,
                )
            )
    }

    @Test
    @EnableFlags(Flags.FLAG_APP_LAUNCH_QUICK_AFFORDANCES)
    fun resetPreview_resetsAppLaunchShortcutChanges() = testScope.runTest {
        client.setHasStagedShortcutChanges(true)
        underTest.resetPreview()
        verify(client).resetAppLaunchShortcutChanges()
    }

    @Test
    @EnableFlags(Flags.FLAG_APP_LAUNCH_QUICK_AFFORDANCES)
    fun onApply_appliesAppLaunchShortcutChanges() = testScope.runTest {
        val onApply = collectLastValue(underTest.onApply)
        client.setHasStagedShortcutChanges(true)

        onApply()?.invoke()
        verify(client).applyAppLaunchShortcutChanges()
    }

    @Test
    @EnableFlags(Flags.FLAG_APP_LAUNCH_QUICK_AFFORDANCES)
    fun onApply_isAvailable_whenStagedChangesAreTrue() = testScope.runTest {
        val onApply = collectLastValue(underTest.onApply)
        client.setHasStagedShortcutChanges(false)
        assertThat(onApply()).isNull()

        client.setHasStagedShortcutChanges(true)
        assertThat(onApply()).isNotNull()
    }

    private fun assertTabUiState(
        tab: FloatingToolbarTabViewModel?,
        icon: Icon?,
        text: String,
        isSelected: Boolean,
    ) {
        if (tab == null) {
            throw NullPointerException("tab is null.")
        }
        assertThat(tab.icon).isEqualTo(icon)
        assertThat(tab.text).isEqualTo(text)
        assertThat(tab.isSelected).isEqualTo(isSelected)
    }

    private fun assertQuickAffordance(
        testScope: TestScope,
        quickAffordance: OptionItemViewModel2<Icon>?,
        key: String,
        icon: Icon,
        text: Text,
        isSelected: Boolean,
    ) {
        if (quickAffordance == null) {
            throw NullPointerException("quickAffordance is null.")
        }
        assertThat(testScope.collectLastValue(quickAffordance.key)()).isEqualTo(key)
        assertThat(quickAffordance.payload).isEqualTo(icon)
        assertThat(quickAffordance.text).isEqualTo(text)
        assertThat(quickAffordance.isTextUserVisible).isEqualTo(true)
        assertThat(testScope.collectLastValue(quickAffordance.isSelected)()).isEqualTo(isSelected)
        assertThat(quickAffordance.isEnabled).isEqualTo(true)
    }

    @Test
    @EnableFlags(Flags.FLAG_APP_LAUNCH_QUICK_AFFORDANCES)
    fun quickAffordance_onDelete_emitsDialogViewModel() = testScope.runTest {
        val pendingIntent = mock<PendingIntent>()
        client.addAffordance(
            CustomizationProviderClient.Affordance(
                id = "custom_affordance_1",
                name = "Custom Affordance 1",
                iconResourceId = 1,
                deleteTitle = "Delete title",
                deleteDescription = "Delete description",
                deleteConfirmationActionIntent = pendingIntent,
            )
        )

        val selectedSlotId = collectLastValue(underTest.selectedSlotId)
        val quickAffordances = collectLastValue(underTest.quickAffordances)
        val dialog = collectLastValue(underTest.dialog)

        // Select the affordance
        val optionItems = quickAffordances()
        val item1 = optionItems?.find {
            testScope.collectLastValue(it.key)()?.endsWith("custom_affordance_1") == true
        }
        val isSelected = collectLastValue(item1!!.isSelected)
        val onDelete = collectLastValue(item1.onDelete!!)
        val onClicked = collectLastValue(item1.onClicked)

        // First click selects the affordance
        onClicked()?.invoke()
        testScope.testScheduler.advanceUntilIdle()

        assertThat(isSelected()).isTrue()
        assertThat(onDelete()).isNotNull()
        assertThat(onClicked()).isNotNull()

        // Second click on the selected item triggers deletion dialog
        onClicked()?.invoke()

        assertThat(dialog()).isNotNull()
    }

    @Test
    @EnableFlags(Flags.FLAG_APP_LAUNCH_QUICK_AFFORDANCES)
    fun quickAffordance_withConfigureIntent_onClicked_launchesActivity() = testScope.runTest {
        val configureIntent = Intent("action_configure")
        client.addAffordance(
            CustomizationProviderClient.Affordance(
                id = "create_app_launch",
                name = "App launch",
                iconResourceId = 1,
                configureIntent = configureIntent,
            )
        )

        val selectedSlotId = collectLastValue(underTest.selectedSlotId)
        val quickAffordances = collectLastValue(underTest.quickAffordances)
        val activityStartRequests = collectLastValue(underTest.activityStartRequests)

        val optionItems = quickAffordances()
        val item = optionItems?.find {
            testScope.collectLastValue(it.key)()?.endsWith("create_app_launch") == true
        }
        val isSelected = collectLastValue(item!!.isSelected)
        val onLongClicked = item.onLongClicked
        assertThat(onLongClicked).isNotNull()
        onLongClicked?.invoke()

        assertThat(activityStartRequests()).isEqualTo(configureIntent)
    }
}
