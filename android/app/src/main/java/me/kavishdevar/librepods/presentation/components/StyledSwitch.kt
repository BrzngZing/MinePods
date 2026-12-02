/*
    LibrePods - AirPods liberated from Apple’s ecosystem
    Copyright (C) 2025 LibrePods contributors

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/

package me.kavishdevar.librepods.presentation.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import kotlinx.coroutines.launch
import kotlin.math.abs

private val SwitchSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 500f)

/**
 * Plain iOS-style switch: a coloured track and a white thumb with a small shadow.
 *
 * The thumb used to be drawn with the backdrop glass effect (lens refraction, chromatic
 * aberration and a growing glass bubble), which looked out of place next to the rest of the
 * settings list, so it is now drawn with ordinary shapes.
 */
@Composable
fun StyledSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val isDarkTheme = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val onColor =
        if (enabled) Color(0xFF34C759)
        else if (isDarkTheme) Color(0xFF5B5B5E) else Color(0xFFD1D1D6)
    val offColor =
        if (enabled) (if (isDarkTheme) Color(0xFF5B5B5E) else Color(0xFFD1D1D6))
        else if (isDarkTheme) Color(0x805B5B5E) else Color(0xFFD1D1D6)

    val trackWidth = 64.dp
    val trackHeight = 28.dp
    val thumbWidth = 39.dp
    val thumbHeight = 24.dp

    val animatedFraction = remember { Animatable(if (checked) 1f else 0f) }
    val trackWidthPx = remember { mutableFloatStateOf(0f) }
    val totalDrag = remember { mutableFloatStateOf(0f) }
    val tapThreshold = 10f
    val isFirstComposition = remember { mutableStateOf(true) }
    val animatedTrackColor by animateColorAsState(
        targetValue = if (checked) onColor else offColor,
        animationSpec = tween(150),
        label = "switchTrackColor",
    )

    LaunchedEffect(checked) {
        val target = if (checked) 1f else 0f
        if (isFirstComposition.value) {
            animatedFraction.snapTo(target)
            isFirstComposition.value = false
        } else {
            haptics.performHapticFeedback(
                if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
            )
            animatedFraction.animateTo(target, SwitchSpring)
        }
    }

    Box(
        modifier = Modifier
            .width(trackWidth)
            .height(trackHeight),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(trackHeight / 2))
                .background(animatedTrackColor)
                .width(trackWidth)
                .height(trackHeight)
                .onSizeChanged { trackWidthPx.floatValue = it.width.toFloat() }
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .graphicsLayer {
                    val travel = trackWidthPx.floatValue - with(density) {
                        (thumbWidth + 4.dp).toPx()
                    }
                    translationX = animatedFraction.value * travel.coerceAtLeast(0f)
                }
                .then(
                    if (enabled) Modifier.draggable(
                        state = rememberDraggableState { delta ->
                            val travel = trackWidthPx.floatValue - with(density) {
                                (thumbWidth + 4.dp).toPx()
                            }
                            if (travel > 0f) {
                                val oldFraction = animatedFraction.value
                                val newFraction = (oldFraction + delta / travel)
                                    .fastCoerceIn(0f, 1f)
                                scope.launch { animatedFraction.snapTo(newFraction) }
                                totalDrag.floatValue += abs(delta)
                                val newChecked = newFraction >= 0.5f
                                if (newChecked != checked) {
                                    onCheckedChange(newChecked)
                                }
                                if ((oldFraction < 0.5f) != (newFraction < 0.5f)) {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                            }
                        },
                        orientation = Orientation.Horizontal,
                        startDragImmediately = true,
                        onDragStarted = { totalDrag.floatValue = 0f },
                        onDragStopped = {
                            scope.launch {
                                val target = if (totalDrag.floatValue < tapThreshold) !checked
                                else animatedFraction.value >= 0.5f
                                if (target != checked) {
                                    onCheckedChange(target)
                                } else {
                                    animatedFraction.animateTo(
                                        if (checked) 1f else 0f,
                                        SwitchSpring
                                    )
                                }
                            }
                        }
                    ) else Modifier
                )
                .shadow(2.dp, RoundedCornerShape(thumbHeight / 2))
                .clip(RoundedCornerShape(thumbHeight / 2))
                .background(if (enabled) Color.White else Color.White.copy(alpha = 0.7f))
                .width(thumbWidth)
                .height(thumbHeight)
        )
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
fun StyledSwitchPreview() {
    val isDarkTheme = isSystemInDarkTheme()
    val backgroundColor = if (isDarkTheme) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    Box(
        modifier = Modifier
            .background(backgroundColor)
            .width(100.dp)
            .height(150.dp),
        contentAlignment = Alignment.Center
    ) {
        val checked = remember { mutableStateOf(true) }
        StyledSwitch(
            checked = checked.value,
            onCheckedChange = {
                checked.value = it
            },
            enabled = true,
        )
    }
}
