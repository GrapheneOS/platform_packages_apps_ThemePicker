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

package com.android.wallpaper.picker.common.preview.ui.compose

import android.content.Context
import android.icu.text.DisplayContext
import android.icu.text.SimpleDateFormat
import android.text.format.DateFormat
import java.time.Instant
import java.util.Date
import java.util.Locale

object DateTimeUtil {

    /** Time as formatted on the shade, with a set date */
    fun getSkeletonDate(locale: Locale): String {
        val date = Date(Instant.parse("2026-02-16T09:30:00Z").toEpochMilli())
        val dateFormat = getFormatFromPattern(locale = locale)
        return dateFormat.format(date)
    }

    private fun getFormatFromPattern(locale: Locale): android.icu.text.DateFormat {
        return android.icu.text.DateFormat.getInstanceForSkeleton("EEEMMMd", locale).apply {
            setContext(DisplayContext.CAPITALIZATION_FOR_STANDALONE)
        }
    }

    /** Time as formatted on the shade, with a set time */
    fun getSkeletonTime(context: Context, locale: Locale): String {
        val date = Date(Instant.parse("2026-02-16T09:30:00Z").toEpochMilli())
        val timeFormat =
            SimpleDateFormat(
                getClockTextFormatString(context = context, userHandle = context.userId),
                locale,
            )
        return timeFormat.format(date)
    }

    private fun getClockTextFormatString(context: Context, userHandle: Int): String {
        val is24HourFormat = DateFormat.is24HourFormat(context, userHandle)
        val formatString =
            if (is24HourFormat) {
                "H:mm"
            } else {
                "h:mm"
            }
        return formatString
    }
}
