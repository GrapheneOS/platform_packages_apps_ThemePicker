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

package com.android.customization.picker.quickaffordance.shared.model

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.DrawableRes

/** Models a quick affordance. */
data class KeyguardQuickAffordancePickerAffordanceModel(
    val id: String,
    val name: String,
    /**
     * The resource ID for a drawable of the icon. This is in the namespace of system UI so it
     * should be queries from that package.
     */
    @DrawableRes val iconResourceId: Int,

    /** Optional package name where the icon resource is hosted. */
    val iconPackageName: String? = null,

    /** Whether this quick affordance is enabled. */
    val isEnabled: Boolean,
    /**
     * If not enabled, an optional title for a dialog that can be shown to the user when they click
     * on the disabled affordance.
     */
    val enablementTitle: String?,
    /** If not enabled, the user-visible message explaining why. */
    val enablementExplanation: String,
    /**
     * If not enabled, an optional label for a button that takes the user to a destination where
     * they can re-enable it.
     */
    val enablementActionText: String?,
    /**
     * If not enabled, an optional [Intent] for a button that takes the user to a destination where
     * they can re-enable it.
     */
    val enablementActionIntent: Intent?,
    /** Optional [Intent] to use to start an activity when the enablement dialog is canceled. */
    val enablementCancelIntent: Intent?,
    /**
     * If not enabled, an optional [Intent] to use to start an activity to configure this
     * affordance.
     */
    val configureIntent: Intent?,
    /** Optional title for deletion confirmation dialog. */
    val deleteTitle: String? = null,
    /** Optional description for deletion confirmation dialog. */
    val deleteDescription: String? = null,
    /** Optional [PendingIntent] to execute when deletion is confirmed. */
    val deleteConfirmationActionIntent: PendingIntent? = null,
)
