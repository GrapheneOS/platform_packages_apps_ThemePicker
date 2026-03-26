/*
 * Copyright (C) 2023 The Android Open Source Project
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
package com.android.customization.picker.color.shared.model

enum class ColorType {
    /** Color created by the user using the freeform color picker */
    FREEFORM_COLOR,

    /** Colors generated based on the current wallpaper */
    WALLPAPER_COLOR,

    /** Colors based on the device's color, material, and finish (aka CMF) */
    HARDWARE_COLOR,

    /** Preset colors */
    PRESET_COLOR,
}
