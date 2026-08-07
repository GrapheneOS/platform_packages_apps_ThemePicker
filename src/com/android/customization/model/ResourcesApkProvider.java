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

package com.android.customization.model;

import android.graphics.drawable.Drawable;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;

public interface ResourcesApkProvider {

    /**
     * Gets a string array resource from the stub aok.
     */
    @Nullable
    String[] getItemsFromStub(String arrayName);

    /**
     * Gets a string resource from the stub aok.
     */
    @Nullable
    String getItemStringFromStub(String prefix, String itemName);

    /**
     * Gets a drawable resource from the stub aok.
     */
    @Nullable
    Drawable getItemDrawableFromStub(String prefix, String itemName);

    /**
     * Gets a color resource from the stub aok.
     */
    @Nullable
    @ColorInt
    Integer getItemColorFromStub(String prefix, String itemName);

    /**
     * Returns whether the resources are available.
     */
    boolean isAvailable();
}
