/*
 * Copyright (C) 2024 The Android Open Source Project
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
package com.android.customization.picker.clock.ui.view

import android.app.Activity
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.util.Log
import androidx.annotation.ColorInt
import androidx.lifecycle.LifecycleOwner
import com.android.systemui.customization.clocks.R as clocksR
import com.android.systemui.customization.clocks.utils.ContextUtils.getSafeStatusBarHeight
import com.android.systemui.plugins.keyguard.VRect
import com.android.systemui.plugins.keyguard.data.model.WeatherData
import com.android.systemui.plugins.keyguard.ui.clocks.ClockAxisStyle
import com.android.systemui.plugins.keyguard.ui.clocks.ClockController
import com.android.systemui.plugins.keyguard.ui.clocks.ClockFaceController.Companion.updateTheme
import com.android.systemui.plugins.keyguard.ui.clocks.TimeFormatKind
import com.android.systemui.shared.clocks.ClockRegistry
import com.android.wallpaper.util.ScreenSizeCalculator
import com.android.wallpaper.util.TimeUtils.TimeTicker
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

/**
 * Provide reusable clock view and related util functions.
 *
 * @property screenSize The Activity or Fragment's window size.
 */
class ThemePickerClockViewFactory
@Inject
constructor(
    private val activity: Activity,
    private val wallpaperManager: WallpaperManager,
    private val registry: ClockRegistry,
) : ClockViewFactory {
    private val appContext = activity.applicationContext
    private val resources = appContext.resources
    private val screenSize =
        ScreenSizeCalculator.getInstance().getScreenSize(activity.windowManager.defaultDisplay)
    private val timeTickListeners: ConcurrentHashMap<Int, TimeTicker> = ConcurrentHashMap()
    private val clockControllers: ConcurrentHashMap<String, ClockController> = ConcurrentHashMap()

    override fun getController(clockId: String): ClockController? {
        return clockControllers[clockId]
            ?: initClockController(clockId)?.also { clockControllers[clockId] = it }
    }

    private fun getSmallClockTopMargin() =
        activity.getSafeStatusBarHeight() +
            appContext.resources.getDimensionPixelSize(clocksR.dimen.small_clock_padding_top)

    private fun getSmallClockStartPadding() =
        appContext.resources.getDimensionPixelSize(clocksR.dimen.clock_padding_start) +
            appContext.resources.getDimensionPixelSize(clocksR.dimen.status_view_margin_horizontal)

    override fun updateColorForAllClocks(@ColorInt seedColor: Int?) {
        clockControllers.values.forEach {
            it.largeClock.updateTheme { it.copy(seedColor = seedColor) }
            it.smallClock.updateTheme { it.copy(seedColor = seedColor) }
        }
    }

    override fun updateColor(clockId: String, @ColorInt seedColor: Int?) {
        getController(clockId)?.let {
            it.largeClock.updateTheme { it.copy(seedColor = seedColor) }
            it.smallClock.updateTheme { it.copy(seedColor = seedColor) }
        }
    }

    override fun updateFontAxes(clockId: String, settings: ClockAxisStyle) {
        getController(clockId)?.let {
            it.largeClock.animations.onFontAxesChanged(settings)
            it.smallClock.animations.onFontAxesChanged(settings)
        }
    }

    override fun updateRegionDarkness() {
        val isRegionDark = isLockscreenWallpaperDark()
        clockControllers.values.forEach {
            it.largeClock.updateTheme { it.copy(isDarkTheme = isRegionDark) }
            it.smallClock.updateTheme { it.copy(isDarkTheme = isRegionDark) }
        }
    }

    private fun isLockscreenWallpaperDark(): Boolean {
        val colors = wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_LOCK)
        return (colors?.colorHints?.and(WallpaperColors.HINT_SUPPORTS_DARK_TEXT)) == 0
    }

    override fun updateTimeFormat(clockId: String) {
        val formatKind = TimeFormatKind.getFromContext(appContext)
        getController(clockId)?.events?.onTimeFormatChanged(formatKind)
    }

    override fun registerTimeTicker(owner: LifecycleOwner) {
        val hashCode = owner.hashCode()
        if (timeTickListeners.keys.contains(hashCode)) {
            return
        }

        timeTickListeners[hashCode] = TimeTicker.registerNewReceiver(appContext) { onTimeTick() }
    }

    override fun onDestroy() {
        timeTickListeners.forEach { (_, timeTicker) -> appContext.unregisterReceiver(timeTicker) }
        timeTickListeners.clear()
        clockControllers.clear()
    }

    private fun onTimeTick() {
        clockControllers.values.forEach {
            it.largeClock.events.onTimeTick()
            it.smallClock.events.onTimeTick()
        }
    }

    override fun unregisterTimeTicker(owner: LifecycleOwner) {
        val hashCode = owner.hashCode()
        timeTickListeners[hashCode]?.let {
            appContext.unregisterReceiver(it)
            timeTickListeners.remove(hashCode)
        }
    }

    private fun initClockController(clockId: String): ClockController? {
        try {
            val isWallpaperDark = isLockscreenWallpaperDark()
            return registry.createExampleClock(activity, clockId)?.also { controller ->
                controller.initialize(isWallpaperDark, 0f, 0f)

                // Initialize large clock
                controller.largeClock.events.onFontSettingChanged(
                    resources.getDimensionPixelSize(clocksR.dimen.large_clock_text_size).toFloat()
                )
                controller.largeClock.events.onTargetRegionChanged(getLargeClockRegion())

                // Initialize small clock
                controller.smallClock.events.onFontSettingChanged(
                    resources.getDimensionPixelSize(clocksR.dimen.small_clock_text_size).toFloat()
                )
                controller.smallClock.events.onTargetRegionChanged(getSmallClockRegion())
                controller.events.onWeatherDataChanged(WeatherData.getPlaceholderWeatherData())
            }
        } catch (e: Exception) {
            Log.wtf(
                "ThemePickerClockViewFactory",
                "caught clock init exception, proceeding without clocks",
                e,
            )
            return null
        }
    }

    /**
     * Simulate the function of getLargeClockRegion in KeyguardClockSwitch so that we can get a
     * proper region corresponding to lock screen in picker and for onTargetRegionChanged to scale
     * and position the clock view
     */
    private fun getLargeClockRegion(): VRect {
        val largeClockTopMargin =
            resources.getDimensionPixelSize(clocksR.dimen.keyguard_large_clock_top_margin)
        val targetHeight = resources.getDimensionPixelSize(clocksR.dimen.large_clock_text_size) * 2
        val top = (screenSize.y / 2 - targetHeight / 2 + largeClockTopMargin / 2)
        return VRect(0, top, screenSize.x, (top + targetHeight))
    }

    /**
     * Simulate the function of getSmallClockRegion in KeyguardClockSwitch so that we can get a
     * proper region corresponding to lock screen in picker and for onTargetRegionChanged to scale
     * and position the clock view
     */
    private fun getSmallClockRegion(): VRect {
        val topMargin = getSmallClockTopMargin()
        val targetHeight = resources.getDimensionPixelSize(clocksR.dimen.small_clock_height)
        return VRect(getSmallClockStartPadding(), topMargin, screenSize.x, topMargin + targetHeight)
    }

    override fun refreshSettings() {
        clockControllers.remove("DIGITAL_CLOCK_ATLAS")
        registry.refreshSettings()
    }
}
