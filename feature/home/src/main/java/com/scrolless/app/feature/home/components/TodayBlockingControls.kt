/*
 * Copyright (C) 2026 Scrolless
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.scrolless.app.feature.home.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingSettings
import com.scrolless.app.designsystem.component.AutoResizingText
import com.scrolless.app.designsystem.theme.ScrollessTheme
import com.scrolless.app.designsystem.tooling.DevicePreviews
import com.scrolless.app.designsystem.util.rememberHapticHelper
import com.scrolless.app.designsystem.util.toCountdownLabel
import com.scrolless.app.feature.home.HomeUiState
import com.scrolless.app.feature.home.R
import kotlin.math.min
import kotlin.math.roundToInt
import timber.log.Timber

private val FEATURE_BUTTON_SELECTED_CORNER = 24.dp
private val FEATURE_BUTTON_PADDING = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
private val CONFIG_TAB_HEIGHT = 40.dp
private val CONFIG_TAB_FLARE_RADIUS = 8.dp
private val CONFIG_TAB_CORNER_RADIUS = 16.dp
private val CONFIG_TAB_OVERLAP = 5.dp
private val CONFIG_TAB_ICON_SIZE = 22.dp
private val CONFIG_TAB_MIN_WIDTH = CONFIG_TAB_ICON_SIZE + CONFIG_TAB_FLARE_RADIUS * 2

@Composable
fun TodayBlockingControls(
    uiState: HomeUiState,
    isBlockingActive: Boolean,
    isPauseActive: Boolean,
    pauseRemainingMillis: Long,
    onLimitToggled: (BlockOption, Boolean) -> Unit,
    onConfigureDailyLimit: () -> Unit,
    onIntervalTimerClick: () -> Unit,
    onIntervalTimerEdit: () -> Unit,
    onPauseToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onConfigureReelLimit: () -> Unit = {},
) {
    val hapticFeedback = rememberHapticHelper()

    // Each feature button grows while pressed, squeezing its neighbours
    val blockAllInteractionSource = remember { MutableInteractionSource() }
    val dailyLimitInteractionSource = remember { MutableInteractionSource() }
    val intervalInteractionSource = remember { MutableInteractionSource() }
    val reelLimitInteractionSource = remember { MutableInteractionSource() }

    // Where the Daily Limit and Interval buttons currently sit, so what hangs below them can follow the
    // button group's press-to-expand animation. Only read during layout, so updates don't recompose.
    var dailyLimitBounds by remember { mutableStateOf(Rect.Zero) }
    var intervalBounds by remember { mutableStateOf(Rect.Zero) }
    var reelLimitBounds by remember { mutableStateOf(Rect.Zero) }

    val motionScheme = MaterialTheme.motionScheme
    val expandIn = expandVertically(expandFrom = Alignment.Top, animationSpec = motionScheme.defaultSpatialSpec()) +
        fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
    val shrinkOut = shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = motionScheme.defaultSpatialSpec()) +
        fadeOut(animationSpec = motionScheme.defaultEffectsSpec())

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = motionScheme.defaultSpatialSpec()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        fun toggle(limit: BlockOption) {
            val turnOn = limit !in uiState.enabledLimits
            hapticFeedback.playToggle(turnOn)
            Timber.i("%s clicked -> on=%s", limit, turnOn)
            onLimitToggled(limit, turnOn)
        }

        FeatureButtonsRow(
            enabledLimits = uiState.enabledLimits,
            onBlockAllClick = { toggle(BlockOption.BlockAll) },
            onDailyLimitClick = {
                if (BlockOption.DailyLimit !in uiState.enabledLimits && uiState.settings.dailyLimitMillis == 0L) {
                    hapticFeedback.playToggle(true)
                    Timber.d("DailyLimit clicked -> open TimeLimitDialog (no limit set)")
                    onConfigureDailyLimit()
                } else {
                    toggle(BlockOption.DailyLimit)
                }
            },
            onIntervalTimerClick = {
                hapticFeedback.playToggle(BlockOption.IntervalTimer !in uiState.enabledLimits)
                Timber.i("IntervalTimer clicked from feature row")
                onIntervalTimerClick()
            },
            onReelLimitClick = {
                if (BlockOption.ReelLimit !in uiState.enabledLimits && uiState.settings.reelLimit == 0) {
                    hapticFeedback.playToggle(true)
                    Timber.d("ReelLimit clicked -> open ReelLimitDialog (no limit set)")
                    onConfigureReelLimit()
                } else {
                    toggle(BlockOption.ReelLimit)
                }
            },
            blockAllInteractionSource = blockAllInteractionSource,
            dailyLimitInteractionSource = dailyLimitInteractionSource,
            intervalInteractionSource = intervalInteractionSource,
            reelLimitInteractionSource = reelLimitInteractionSource,
            onDailyLimitPlaced = { dailyLimitBounds = it },
            onIntervalPlaced = { intervalBounds = it },
            onReelLimitPlaced = { reelLimitBounds = it },
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            HangingConfigTab(
                visible = BlockOption.DailyLimit in uiState.enabledLimits,
                buttonBounds = { dailyLimitBounds },
                contentDescription = stringResource(id = R.string.daily_limit_configure_time_content_description),
                enter = expandIn,
                onClick = {
                    Timber.d("Open DailyLimit config button clicked")
                    onConfigureDailyLimit()
                },
            )
            HangingConfigTab(
                visible = BlockOption.IntervalTimer in uiState.enabledLimits,
                buttonBounds = { intervalBounds },
                contentDescription = stringResource(id = R.string.interval_timer_card_edit),
                enter = expandIn,
                onClick = {
                    Timber.d("Open Interval config button clicked")
                    onIntervalTimerEdit()
                },
            )
            HangingConfigTab(
                visible = BlockOption.ReelLimit in uiState.enabledLimits,
                buttonBounds = { reelLimitBounds },
                contentDescription = stringResource(id = R.string.reel_limit_configure_content_description),
                enter = expandIn,
                onClick = {
                    Timber.d("Open ReelLimit config button clicked")
                    onConfigureReelLimit()
                },
            )
        }

        AnimatedVisibility(
            visible = isBlockingActive || isPauseActive,
            enter = expandIn,
            exit = shrinkOut,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(16.dp))

                PauseButton(
                    onTogglePause = onPauseToggle,
                    isPaused = isPauseActive,
                    remainingMillis = pauseRemainingMillis,
                    pauseDurationMinutes = (uiState.pauseDurationMillis / 60_000L).toInt().coerceAtLeast(1),
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun ConfigButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(id = R.string.daily_limit_configure_time_content_description),
) {
    val density = LocalDensity.current
    val shape = remember(density) {
        with(density) {
            ConfigTabShape(
                flareRadius = CONFIG_TAB_FLARE_RADIUS.toPx(),
                bottomCornerRadius = CONFIG_TAB_CORNER_RADIUS.toPx(),
                overlap = CONFIG_TAB_OVERLAP.toPx(),
            )
        }
    }

    // Same color as the selected feature button, so the tab reads as part of it
    Button(
        onClick = onClick,
        modifier = modifier.height(CONFIG_TAB_HEIGHT + CONFIG_TAB_OVERLAP),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        shape = shape,
        contentPadding = PaddingValues(top = CONFIG_TAB_OVERLAP),
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_tune),
            contentDescription = contentDescription,
            modifier = Modifier.size(CONFIG_TAB_ICON_SIZE),
        )
    }
}

/**
 * A tab hanging from the button above it: the top corners curve outwards into the button and the
 * bottom corners are rounded. The top [overlap] tucks under the button's rounded bottom edge so no
 * gap shows where that edge starts to curve.
 */
private class ConfigTabShape(private val flareRadius: Float, private val bottomCornerRadius: Float, private val overlap: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val width = size.width
        val height = size.height
        val flare = flareRadius.coerceAtMost(width / 4f)
        val corner = bottomCornerRadius.coerceAtMost(min(width / 2f - flare, height - overlap - flare))
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(width, 0f)
            lineTo(width, overlap)
            arcTo(Rect(Offset(width, overlap + flare), flare), -90f, -90f, false)
            lineTo(width - flare, height - corner)
            arcTo(Rect(Offset(width - flare - corner, height - corner), corner), 0f, 90f, false)
            lineTo(flare + corner, height)
            arcTo(Rect(Offset(flare + corner, height - corner), corner), 90f, 90f, false)
            lineTo(flare, overlap + flare)
            arcTo(Rect(Offset(0f, overlap + flare), flare), 0f, -90f, false)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun PauseButton(
    modifier: Modifier = Modifier,
    onTogglePause: (Boolean) -> Unit,
    isPaused: Boolean,
    remainingMillis: Long,
    pauseDurationMinutes: Int = 5,
) {

    val hapticHelper = rememberHapticHelper()

    val iconRes = if (isPaused) R.drawable.ic_play else R.drawable.ic_pause
    val buttonLabel = if (isPaused) {
        stringResource(id = R.string.resume)
    } else {
        stringResource(id = R.string.pause)
    }

    Column(
        modifier = modifier.wrapContentWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Touch and accessibility clicks share this, so both play the haptic
        val togglePause = {
            hapticHelper.playToggle(isPaused)
            onTogglePause(!isPaused)
        }
        // Checked means paused, which morphs the button's shape and colours
        ToggleButton(
            checked = isPaused,
            onCheckedChange = { togglePause() },
            // The label already names the action (Pause or Resume), so announce a plain button, not "Resume, on"
            modifier = Modifier.clearAndSetSemantics {
                role = Role.Button
                contentDescription = buttonLabel
                onClick(label = buttonLabel) {
                    togglePause()
                    true
                }
            },
            colors = ToggleButtonDefaults.colors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                checkedContainerColor = MaterialTheme.colorScheme.errorContainer,
                checkedContentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
            // The button's own icon slot spaces the icon from the label
            icon = {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
        ) {
            Text(text = buttonLabel)
        }

        AnimatedContent(
            targetState = isPaused,
            modifier = Modifier.padding(top = 8.dp),
            label = "pauseButtonSupportingText",
        ) { paused ->
            val text = if (paused) {
                stringResource(id = R.string.pause_resumes_in, remainingMillis.toCountdownLabel())
            } else {
                stringResource(id = R.string.pause_duration_hint, pauseDurationMinutes)
            }
            Text(
                text = text,
                color = if (paused) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)
                },
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun FeatureButtonsRow(
    enabledLimits: Set<BlockOption>,
    onBlockAllClick: () -> Unit,
    onDailyLimitClick: () -> Unit,
    onIntervalTimerClick: () -> Unit,
    blockAllInteractionSource: MutableInteractionSource,
    dailyLimitInteractionSource: MutableInteractionSource,
    intervalInteractionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    onDailyLimitPlaced: (Rect) -> Unit = {},
    onIntervalPlaced: (Rect) -> Unit = {},
    onReelLimitClick: () -> Unit = {},
    reelLimitInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onReelLimitPlaced: (Rect) -> Unit = {},
) {
    ButtonGroup(
        overflowIndicator = {},
        modifier = modifier
            .fillMaxWidth()
            .height(128.dp),
    ) {
        customItem(
            buttonGroupContent = {
                FeatureButton(
                    onClick = onBlockAllClick,
                    icon = R.drawable.icons8_block_120,
                    text = stringResource(id = R.string.block_all),
                    isSelected = BlockOption.BlockAll in enabledLimits,
                    interactionSource = blockAllInteractionSource,
                    modifier = Modifier
                        .weight(1f)
                        .animateWidth(blockAllInteractionSource),
                )
            },
            menuContent = {},
        )

        customItem(
            buttonGroupContent = {
                FeatureButton(
                    onClick = onDailyLimitClick,
                    icon = R.drawable.icons8_timer_no_shadow_64,
                    text = stringResource(id = R.string.daily_limit),
                    isSelected = BlockOption.DailyLimit in enabledLimits,
                    interactionSource = dailyLimitInteractionSource,
                    modifier = Modifier
                        .weight(1f)
                        .animateWidth(dailyLimitInteractionSource)
                        .onPlaced { onDailyLimitPlaced(it.unclippedBoundsInRoot()) },
                )
            },
            menuContent = {},
        )

        customItem(
            buttonGroupContent = {
                FeatureButton(
                    onClick = onIntervalTimerClick,
                    icon = R.drawable.icons8_stopwatch_no_shadow_64,
                    text = stringResource(id = R.string.time_interval),
                    isSelected = BlockOption.IntervalTimer in enabledLimits,
                    interactionSource = intervalInteractionSource,
                    modifier = Modifier
                        .weight(1f)
                        .animateWidth(intervalInteractionSource)
                        .onPlaced { onIntervalPlaced(it.unclippedBoundsInRoot()) },
                )
            },
            menuContent = {},
        )

        customItem(
            buttonGroupContent = {
                FeatureButton(
                    onClick = onReelLimitClick,
                    icon = R.drawable.ic_reel_limit,
                    text = stringResource(id = R.string.reel_limit),
                    isSelected = BlockOption.ReelLimit in enabledLimits,
                    interactionSource = reelLimitInteractionSource,
                    tintIcon = true,
                    modifier = Modifier
                        .weight(1f)
                        .animateWidth(reelLimitInteractionSource)
                        .onPlaced { onReelLimitPlaced(it.unclippedBoundsInRoot()) },
                )
            },
            menuContent = {},
        )
    }
}

@Composable
fun FeatureButton(
    onClick: () -> Unit,
    icon: Int,
    text: String,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isEnabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    tintIcon: Boolean = false,
) {
    val finalModifier = if (!isEnabled) modifier.alpha(0.7f) else modifier

    val iconRotation = remember { Animatable(0f) }
    val iconScale = remember { Animatable(1f) }

    LaunchedEffect(isSelected) {
        if (isSelected) {
            when (icon) {
                R.drawable.icons8_timer_no_shadow_64 -> {
                    iconRotation.snapTo(0f)
                    iconRotation.animateTo(
                        targetValue = 45f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
                    )
                }

                R.drawable.icons8_stopwatch_no_shadow_64 -> {
                    iconRotation.snapTo(0f)
                    iconRotation.animateTo(15f, spring(stiffness = Spring.StiffnessHigh))
                    iconRotation.animateTo(-15f, spring(stiffness = Spring.StiffnessHigh))
                    iconRotation.animateTo(8f, spring(stiffness = Spring.StiffnessMedium))
                    iconRotation.animateTo(-8f, spring(stiffness = Spring.StiffnessMedium))
                    iconRotation.animateTo(0f, spring(stiffness = Spring.StiffnessLow))
                }

                R.drawable.icons8_block_120 -> {
                    iconScale.snapTo(1f)
                    iconScale.animateTo(1.25f, spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy))
                    iconScale.animateTo(1.0f, spring(stiffness = Spring.StiffnessLow))
                }
            }
        } else {
            iconRotation.snapTo(0f)
            iconScale.snapTo(1f)
        }
    }

    ToggleButton(
        checked = isSelected,
        onCheckedChange = { onClick() },
        modifier = finalModifier.fillMaxSize(),
        enabled = isEnabled,
        colors = ToggleButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.38f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        shapes = ToggleButtonShapes(
            shape = MaterialTheme.shapes.large,
            // Pressing a selected button keeps its selected shape, so nothing attached to it detaches
            pressedShape = MaterialTheme.shapes.extraLarge,
            checkedShape = MaterialTheme.shapes.extraLarge,
        ),
        interactionSource = interactionSource,
        contentPadding = FEATURE_BUTTON_PADDING,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Image(
                painter = painterResource(id = icon),
                // The text below already labels the button
                contentDescription = null,
                colorFilter = if (tintIcon) ColorFilter.tint(LocalContentColor.current) else null,
                modifier = Modifier
                    .size(32.dp)
                    .graphicsLayer(
                        scaleX = iconScale.value,
                        scaleY = iconScale.value,
                        rotationZ = iconRotation.value,
                    ),
            )
            AutoResizingText(
                text = text,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun HangingConfigTab(
    visible: Boolean,
    buttonBounds: () -> Rect,
    contentDescription: String,
    enter: EnterTransition,
    onClick: () -> Unit,
) {
    AnimatedVisibility(visible = visible, enter = enter, exit = fadeOut(animationSpec = snap())) {
        HangingBelowButton(
            buttonBounds = buttonBounds,
            widthFor = { buttonWidth ->
                (buttonWidth - FEATURE_BUTTON_SELECTED_CORNER.toPx() * 2).roundToInt()
                    .coerceAtLeast(CONFIG_TAB_MIN_WIDTH.roundToPx())
            },
        ) { hangingModifier ->
            ConfigButton(onClick = onClick, contentDescription = contentDescription, modifier = hangingModifier)
        }
    }
}

/**
 * Lays out a tab hanging below a feature button, centred under [buttonBounds], so it follows the button
 * group's press-to-expand animation. The top tucks [CONFIG_TAB_OVERLAP] under the button so no gap
 * shows where the button's edge starts to curve.
 *
 * [content] gets the modifier to apply; [widthFor] sizes it from the button's width.
 */
@Composable
private fun HangingBelowButton(
    buttonBounds: () -> Rect,
    widthFor: Density.(buttonWidth: Float) -> Int,
    content: @Composable (Modifier) -> Unit,
) {
    var rowLeft by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onPlaced { rowLeft = it.positionInRoot().x },
    ) {
        content(
            Modifier.layout { measurable, constraints ->
                val bounds = buttonBounds()
                val placed = bounds.width > 0f
                // Until the button has been placed, assume a third of the row, centred
                val buttonWidth = if (placed) bounds.width else constraints.maxWidth / 3f
                val width = widthFor(buttonWidth).coerceIn(0, constraints.maxWidth)
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                val overlap = CONFIG_TAB_OVERLAP.roundToPx()
                layout(constraints.maxWidth, (placeable.height - overlap).coerceAtLeast(0)) {
                    // Read again while placing: the button row is placed first in the same pass, so this sees
                    // where the button is this frame rather than where it was last frame
                    val currentBounds = buttonBounds()
                    val currentWidth = if (currentBounds.width > 0f) currentBounds.width else buttonWidth
                    val buttonLeft = if (currentBounds.width > 0f) {
                        currentBounds.left - rowLeft
                    } else {
                        (constraints.maxWidth - currentWidth) / 2f
                    }
                    val x = buttonLeft + (currentWidth - placeable.width) / 2f
                    placeable.place(x.roundToInt(), -overlap)
                }
            },
        )
    }
}

@DevicePreviews
@Composable
fun TodayBlockingControlsPreview() {
    ScrollessTheme(darkTheme = true) {
        Surface {
            TodayBlockingControls(
                uiState = HomeUiState(
                    enabledLimits = setOf(BlockOption.DailyLimit),
                    settings = BlockingSettings(dailyLimitMillis = 60 * 60 * 1000L),
                ),
                isBlockingActive = false,
                isPauseActive = false,
                pauseRemainingMillis = 0L,
                onLimitToggled = { _, _ -> },
                onConfigureDailyLimit = {},
                onIntervalTimerClick = {},
                onIntervalTimerEdit = {},
                onPauseToggle = { _ -> },
            )
        }
    }
}

@DevicePreviews
@Composable
fun TodayBlockingIntervalTimerControlsPreview() {
    ScrollessTheme(darkTheme = true) {
        Surface {
            TodayBlockingControls(
                uiState = HomeUiState(
                    enabledLimits = setOf(BlockOption.IntervalTimer),
                    settings = BlockingSettings(
                        intervalAllowanceMillis = 5 * 60 * 1000L,
                        intervalLengthMillis = 60 * 60 * 1000L,
                    ),
                ),
                isBlockingActive = false,
                isPauseActive = true,
                pauseRemainingMillis = 0L,
                onLimitToggled = { _, _ -> },
                onConfigureDailyLimit = {},
                onIntervalTimerClick = {},
                onIntervalTimerEdit = {},
                onPauseToggle = { _ -> },
            )
        }
    }
}

/**
 * Where this sits in the root, at its full size. Unlike `boundsInRoot()`, it isn't clipped by a scrolling
 * parent, so it doesn't collapse to nothing once the button scrolls off screen.
 */
private fun LayoutCoordinates.unclippedBoundsInRoot(): Rect = Rect(positionInRoot(), size.toSize())
