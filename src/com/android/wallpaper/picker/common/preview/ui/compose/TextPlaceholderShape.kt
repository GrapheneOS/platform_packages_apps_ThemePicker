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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle

@Composable
fun TextPlaceholderShape(
    style: TextStyle,
    widthFraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val fontSizeDp = with(LocalDensity.current) { style.fontSize.toDp() }
    val lineHeightDp = with(LocalDensity.current) { style.lineHeight.toDp() }
    val fontSizePx = with(LocalDensity.current) { style.fontSize.toPx() }
    Box(modifier = modifier.fillMaxWidth().height(lineHeightDp).alpha(0.3f)) {
        Box(
            modifier =
                Modifier.fillMaxWidth(widthFraction)
                    .height(fontSizeDp)
                    .align(Alignment.CenterStart)
                    .drawBehind {
                        drawRoundRect(color = color, cornerRadius = CornerRadius(fontSizePx))
                    }
        )
    }
}
