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

package com.android.customization.model

import android.graphics.drawable.Drawable

class FakeResourcesApkProvider : ResourcesApkProvider {

    private var items: Map<String, Array<String>> = mutableMapOf()

    fun setItems(items: Map<String, Array<String>>) {
        this.items = items
    }

    override fun getItemsFromStub(arrayName: String?): Array<String>? {
        return items[arrayName]
    }

    private var strings: Map<String, String> = mutableMapOf()

    fun setStrings(strings: Map<String, String>) {
        this.strings = strings
    }

    override fun getItemStringFromStub(prefix: String?, itemName: String?): String? {
        return strings[prefix + itemName]
    }

    override fun getItemDrawableFromStub(prefix: String?, itemName: String?): Drawable? {
        TODO("Not yet implemented")
    }

    private var colors: Map<String, Int> = mutableMapOf()

    fun setColors(colors: Map<String, Int>) {
        this.colors = colors
    }

    override fun getItemColorFromStub(prefix: String?, itemName: String?): Int? {
        return colors[prefix + itemName]
    }

    override fun isAvailable(): Boolean {
        return true
    }
}
