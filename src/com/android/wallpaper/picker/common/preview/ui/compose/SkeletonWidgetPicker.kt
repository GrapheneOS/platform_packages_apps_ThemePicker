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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.customization.picker.color.ui.compose.CustomColorScheme
import com.android.customization.picker.color.ui.compose.LocalAnimatedColorScheme
import com.android.internal.policy.SystemBarUtils
import com.android.themepicker.R

/** An abstract version of the widget picker, intended for previewing colors in the color picker. */
@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun SkeletonWidgetPicker(isTwoPane: Boolean, modifier: Modifier = Modifier) {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(color = colorScheme.primaryContainer.copy(alpha = 0.5f))
    ) {
        // TODO (b/441279631): add scalable, translatable preview content with correct colors
        Spacer(
            modifier =
                Modifier.height(
                    with(LocalDensity.current) {
                        SystemBarUtils.getStatusBarHeight(LocalContext.current).toDp()
                    }
                )
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            text = stringResource(R.string.skeleton_widget_picker_title),
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxSize()) {
            if (isTwoPane) {
                Column(
                    modifier =
                        Modifier.fillMaxHeight().fillMaxWidth(0.37F).padding(horizontal = 16.dp)
                ) {
                    SearchBar()

                    Spacer(modifier = Modifier.height(32.dp))

                    WidgetAppHeader(
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_star),
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier =
                                    Modifier.clip(CircleShape)
                                        .drawBehind { drawRect(color = colorScheme.surfaceBright) }
                                        .minimumInteractiveComponentSize(),
                            )
                        },
                        title = stringResource(R.string.skeleton_widget_picker_featured_title),
                        subTitle =
                            stringResource(R.string.skeleton_widget_picker_featured_subtitle),
                        selected = true,
                    )

                    WidgetAppHeader(
                        leadingIcon = { WidgetAppHeaderIcon(MaterialShapes.Pentagon.toShape()) }
                    )

                    WidgetAppHeader(
                        leadingIcon = { WidgetAppHeaderIcon(MaterialShapes.Arch.toShape()) }
                    )

                    WidgetAppHeader(
                        leadingIcon = { WidgetAppHeaderIcon(MaterialShapes.Cookie4Sided.toShape()) }
                    )
                }
            }
            Column(
                modifier =
                    Modifier.fillMaxSize()
                        .verticalScroll(state = rememberScrollState(), enabled = false)
                        .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!isTwoPane) {
                    SearchBar()

                    Spacer(modifier = Modifier.height(32.dp))
                }

                Widget(
                    label = stringResource(R.string.skeleton_widget_picker_contacts),
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_contacts_filled),
                            tint = colorScheme.onPrimaryContainer,
                            contentDescription = null, // decorative
                        )
                    },
                    preview = { ContactsWidget() },
                )

                Spacer(modifier = Modifier.height(24.dp))

                Widget(
                    label = stringResource(R.string.skeleton_widget_picker_calendar),
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_timely),
                            tint = colorScheme.onPrimaryContainer,
                            contentDescription = null, // decorative
                        )
                    },
                    preview = { CalendarWidget() },
                )

                Spacer(modifier = Modifier.height(24.dp))

                Widget(
                    label = stringResource(R.string.skeleton_widget_picker_drive),
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_drive),
                            tint = colorScheme.onPrimaryContainer,
                            contentDescription = null, // decorative
                        )
                    },
                    preview = { DriveWidget() },
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SearchBar() {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    val interactionSource = remember { MutableInteractionSource() }
    BasicTextField(
        modifier = Modifier.heightIn(min = 52.dp).fillMaxWidth().clip(CircleShape),
        value = "",
        onValueChange = {},
        decorationBox = {
            TextFieldDefaults.DecorationBox(
                value = "",
                innerTextField = {},
                enabled = true,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                colors =
                    TextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surfaceBright,
                        unfocusedContainerColor = colorScheme.surfaceBright,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                leadingIcon = { SearchIcon() },
            )
        },
    )
}

@Composable
private fun SearchIcon() {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            tint = colorScheme.onSurfaceVariant,
            contentDescription = null, // decorative
        )
    }
}

@Composable
fun WidgetAppHeader(
    leadingIcon: @Composable () -> Unit,
    title: String? = null,
    subTitle: String? = null,
    selected: Boolean = false,
) {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier.height(height = 80.dp)
                .clip(RoundedCornerShape(24.dp))
                .drawBehind {
                    if (selected) {
                        drawRect(color = colorScheme.secondaryContainer)
                    }
                }
                .padding(horizontal = 16.dp),
    ) {
        leadingIcon()
        Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
            val titleStyle =
                if (selected) MaterialTheme.typography.titleMediumEmphasized
                else MaterialTheme.typography.titleMedium
            val titleColor =
                if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurface
            if (title != null) {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = titleColor,
                    style = titleStyle,
                )
            } else {
                TextPlaceholderShape(style = titleStyle, widthFraction = 0.7f, color = titleColor)
            }
            if (subTitle != null) {
                Text(
                    text = subTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleSmall,
                )
            } else {
                TextPlaceholderShape(
                    style = MaterialTheme.typography.titleSmall,
                    widthFraction = 0.3f,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WidgetAppHeaderIcon(shape: Shape) {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
        Box(
            modifier =
                Modifier.size(36.dp).clip(shape).alpha(0.5f).drawBehind {
                    drawRect(color = colorScheme.onSurface)
                }
        )
    }
}

@Composable
private fun Widget(
    label: String,
    icon: @Composable () -> Unit,
    preview: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        preview()
        Spacer(modifier = Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun ContactsWidget() {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Box(
        modifier =
            Modifier.size(width = 160.dp, height = 180.dp)
                .clip(RoundedCornerShape(16.dp))
                .drawBehind { drawRect(color = colorScheme.primary) }
    ) {
        Image(
            painter = painterResource(R.drawable.energy_girl),
            contentDescription = null, // decorative
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            TextPlaceholderShape(
                style = MaterialTheme.typography.titleSmall,
                widthFraction = 0.4f,
                color = colorScheme.onPrimary,
            )
            Row(modifier = Modifier.align(Alignment.BottomStart)) {
                Box(
                    modifier =
                        Modifier.size(36.dp).clip(CircleShape).drawBehind {
                            drawRect(color = colorScheme.tertiaryContainer)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            Modifier.size(20.dp)
                                .clip(MaterialShapes.Pentagon.toShape())
                                .drawBehind { drawRect(color = colorScheme.onTertiaryContainer) }
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier =
                        Modifier.size(36.dp).clip(CircleShape).drawBehind {
                            drawRect(color = colorScheme.tertiaryContainer)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            Modifier.size(20.dp)
                                .clip(MaterialShapes.Cookie4Sided.toShape())
                                .drawBehind { drawRect(color = colorScheme.onTertiaryContainer) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarWidget() {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .drawBehind { drawRect(color = colorScheme.surfaceContainer) }
                .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_timely),
                tint = colorScheme.onSurface,
                contentDescription = null, // decorative
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.skeleton_widget_picker_calendar_title),
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier =
                    Modifier.size(width = 48.dp, height = 28.dp).clip(CircleShape).drawBehind {
                        drawRect(color = colorScheme.tertiary)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add_24px),
                    tint = colorScheme.onTertiary,
                    contentDescription = null, // decorative
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        CalendarItem(emphasizedColor = true)

        Spacer(modifier = Modifier.height(4.dp))

        CalendarItem {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_task_alt),
                    tint = colorScheme.onPrimaryContainer,
                    contentDescription = null, // decorative
                )

                Spacer(modifier = Modifier.width(6.dp))

                Column {
                    Text(
                        text = stringResource(R.string.color_picker_skeleton_shade_notification),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text =
                            DateTimeUtil.getSkeletonTime(
                                context = LocalContext.current,
                                locale = LocalLocale.current.platformLocale,
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        CalendarItem()

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun DriveWidget() {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .drawBehind { drawRect(color = colorScheme.surfaceContainer) }
                .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_drive),
                tint = colorScheme.onSurface,
                contentDescription = null, // decorative
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.skeleton_widget_picker_drive),
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier =
                    Modifier.size(width = 48.dp, height = 28.dp).clip(CircleShape).drawBehind {
                        drawRect(color = colorScheme.tertiary)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    tint = colorScheme.onTertiary,
                    contentDescription = null, // decorative
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        DriveItem()

        Spacer(modifier = Modifier.height(4.dp))

        DriveItem()

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun CalendarItem(
    emphasizedColor: Boolean = false,
    content: @Composable (() -> Unit)? = null,
) {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .drawBehind {
                    drawRect(
                        color =
                            if (emphasizedColor) {
                                colorScheme.secondary
                            } else {
                                colorScheme.primaryContainer
                            }
                    )
                }
                .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (content != null) {
            content()
        } else {
            TextPlaceholderShape(
                style = MaterialTheme.typography.titleSmall,
                widthFraction = 0.3f,
                color =
                    if (emphasizedColor) {
                        colorScheme.onSecondary
                    } else {
                        colorScheme.onPrimaryContainer
                    },
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun DriveItem() {
    val colorScheme: CustomColorScheme = LocalAnimatedColorScheme.current
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .drawBehind { drawRect(color = colorScheme.primaryContainer) }
                .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(24.dp)
                    .clip(MaterialShapes.Pentagon.toShape())
                    .alpha(0.5f)
                    .drawBehind { drawRect(color = colorScheme.onPrimaryContainer) }
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            TextPlaceholderShape(
                style = MaterialTheme.typography.titleSmall,
                widthFraction = 0.7f,
                color = colorScheme.onPrimaryContainer,
            )
            TextPlaceholderShape(
                style = MaterialTheme.typography.titleSmall,
                widthFraction = 0.4f,
                color = colorScheme.onPrimaryContainer,
            )
        }
    }
}
