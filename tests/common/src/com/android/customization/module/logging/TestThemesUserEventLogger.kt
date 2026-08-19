/*
 * Copyright (C) 2019 The Android Open Source Project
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
package com.android.customization.module.logging

import android.stats.style.StyleEnums
import com.android.customization.model.grid.GridOptionModel
import com.android.customization.module.logging.ThemesUserEventLogger.ClockSize
import com.android.customization.module.logging.ThemesUserEventLogger.ColorSource
import com.android.wallpaper.module.logging.TestUserEventLogger
import javax.inject.Inject
import javax.inject.Singleton

/** Test implementation of [ThemesUserEventLogger]. */
@Singleton
class TestThemesUserEventLogger @Inject constructor() :
    TestUserEventLogger(), ThemesUserEventLogger {
    @ClockSize
    var clockSize: Int = StyleEnums.CLOCK_SIZE_UNSPECIFIED
        private set

    @ColorSource
    var themeColorSource: Int = StyleEnums.COLOR_SOURCE_UNSPECIFIED
        private set

    var themeColorStyle: Int = -1
        private set

    var themeSeedColor: Int = -1
        private set

    var shortcutLogs: List<Pair<String, String>> = emptyList()

    var useDarkTheme: Boolean = false
        private set

    var useThemedIcon: Boolean = false
        private set

    var iconStyle: Int = -1
        private set

    var shapeId: String? = null
        private set

    var clockId: String? = null
        private set

    var clockSeedColor: Int? = null
        private set

    override fun logThemeColorApplied(@ColorSource source: Int, style: Int, seedColor: Int) {
        this.themeColorSource = source
        this.themeColorStyle = style
        this.themeSeedColor = seedColor
    }

    override fun logGridApplied(grid: GridOptionModel) {}

    override fun logClockApplied(clockId: String, useClockCustomization: Boolean) {
        this.clockId = clockId
    }

    override fun logClockColorApplied(seedColor: Int) {
        this.clockSeedColor = seedColor
    }

    override fun logClockSizeApplied(@ClockSize clockSize: Int) {
        this.clockSize = clockSize
    }

    override fun logThemedIconApplied(useThemeIcon: Boolean) {
        this.useThemedIcon = useThemeIcon
    }

    override fun logIconStyleApplied(iconStyle: Int) {
        this.iconStyle = iconStyle
    }

    override fun logLockScreenNotificationApplied(showLockScreenNotifications: Boolean) {}

    override fun logShortcutApplied(shortcut: String, shortcutSlotId: String) {
        shortcutLogs = shortcutLogs.toMutableList().apply { add(shortcut to shortcutSlotId) }
    }

    override fun logDarkThemeApplied(useDarkTheme: Boolean) {
        this.useDarkTheme = useDarkTheme
    }

    override fun logShapeApplied(shapeId: String) {
        this.shapeId = shapeId
    }

    override fun logPromoCarouselTileClick(featureId: String) {}

    @ClockSize
    fun getLoggedClockSize(): Int {
        return clockSize
    }
}
