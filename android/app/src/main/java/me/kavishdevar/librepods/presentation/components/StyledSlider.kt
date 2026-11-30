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

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.Wallpapers.GREEN_DOMINATED_EXAMPLE
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.presentation.theme.LibrePodsTheme
import kotlin.math.abs

@SuppressLint("UnrememberedMutableState")
@Composable
fun StyledSlider(
    label: String? = null,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    snapPoints: List<Float> = emptyList(),
    snapThreshold: Float = 0.05f,
    showSnapDots: Boolean = true,
    startIcon: String? = null,
    endIcon: String? = null,
    startLabel: String? = null,
    endLabel: String? = null,
    independent: Boolean = false,
    description: String? = null,
    enabled: Boolean = true,
    index: Int = 0,
    count: Int = 1
) {
            val backgroundColor =
                if (isSystemInDarkTheme()) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
            val isDarkTheme = isSystemInDarkTheme()
            val trackColor =
                if (isDarkTheme) Color(0xFF787880).copy(0.36f)
                else Color(0xFF787878).copy(0.2f)
            val accentColor =
                if (enabled) {
                    if (isDarkTheme) Color(0xFF0091FF)
                    else Color(0xFF0088FF)
                } else {
                    trackColor
                }
            val labelTextColor = if (isDarkTheme) Color.White else Color.Black

            val fraction by derivedStateOf {
                ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
                    .fastCoerceIn(0f, 1f)
            }

            val trackWidthState = remember { mutableFloatStateOf(0f) }
            val trackPositionState = remember { mutableFloatStateOf(0f) }
            val startIconWidthState = remember { mutableFloatStateOf(0f) }
            val contentWidthState = remember { mutableFloatStateOf(0f) }
            val bubbleWidthState = remember { mutableFloatStateOf(0f) }
            val bubbleHeightState = remember { mutableFloatStateOf(0f) }
            val density = LocalDensity.current
            val haptics = LocalHapticFeedback.current
            var lastDragValue by remember { mutableFloatStateOf(value) }

            var isPressed by remember { mutableStateOf(false) }
            val thumbScale by animateFloatAsState(
                targetValue = if (isPressed && enabled) 1.25f else 1f,
                animationSpec = tween(durationMillis = 90),
                label = "thumbScale"
            )

            val content = @Composable {
                Box(
                    Modifier
                        .fillMaxWidth(if (startIcon == null && endIcon == null) 0.95f else 1f)
                        .onSizeChanged { contentWidthState.floatValue = it.width.toFloat() }
                ) {
                    Box(
                        Modifier
                            .padding(vertical = 4.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(1f)
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (startLabel != null || endLabel != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = startLabel ?: "",
                                        style = TextStyle(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = labelTextColor,
                                            fontFamily = FontFamily(Font(R.font.sf_pro))
                                        )
                                    )
                                    Text(
                                        text = endLabel ?: "",
                                        style = TextStyle(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = labelTextColor,
                                            fontFamily = FontFamily(Font(R.font.sf_pro))
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .then(
                                        if (startIcon == null && endIcon == null) Modifier.padding(
                                            horizontal = 8.dp
                                        ) else Modifier
                                    ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    if (startIcon != null) {
                                        Text(
                                            text = startIcon,
                                            style = TextStyle(
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = accentColor,
                                                fontFamily = FontFamily(Font(R.font.sf_pro))
                                            ),
                                            modifier = Modifier
                                                .padding(horizontal = 12.dp)
                                                .onGloballyPositioned {
                                                    startIconWidthState.floatValue =
                                                        it.size.width.toFloat()
                                                }
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .onSizeChanged {
                                                trackWidthState.floatValue = it.width.toFloat()
                                            }
                                            .onGloballyPositioned {
                                                trackPositionState.floatValue =
                                                    it.positionInParent().y + it.size.height / 2f
                                            }
                                    ) {
                                        Box(
                                            Modifier
                                                .clip(RoundedCornerShape(28.dp))
                                                .background(trackColor)
                                                .height(6f.dp)
                                                .fillMaxWidth()
                                        )

                                        Box(
                                            Modifier
                                                .clip(RoundedCornerShape(28.dp))
                                                .background(accentColor)
                                                .height(6f.dp)
                                                .layout { measurable, constraints ->
                                                    val placeable = measurable.measure(constraints)
                                                    val fraction = fraction
                                                    val width =
                                                        (fraction * constraints.maxWidth).fastRoundToInt()
                                                    layout(width, placeable.height) {
                                                        placeable.place(0, 0)
                                                    }
                                                }
                                        )
                                    }
                                    if (endIcon != null) {
                                        Text(
                                            text = endIcon,
                                            style = TextStyle(
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = accentColor,
                                                fontFamily = FontFamily(Font(R.font.sf_pro))
                                            ),
                                            modifier = Modifier
                                                .padding(horizontal = 12.dp)
                                        )
                                    }
                                }
                                if (showSnapDots && snapPoints.isNotEmpty() && startLabel != null && endLabel != null) Spacer(
                                    modifier = Modifier.height(4.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (showSnapDots && snapPoints.isNotEmpty()) {
                                        val trackWidth = trackWidthState.floatValue
                                        val startOffset =
                                            if (startIcon != null) startIconWidthState.floatValue else with(
                                                density
                                            ) { 8.dp.toPx() }
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                        ) {
                                            snapPoints.forEach { point ->
                                                val pointFraction =
                                                    ((point - valueRange.start) / (valueRange.endInclusive - valueRange.start))
                                                        .fastCoerceIn(0f, 1f)
                                                Box(
                                                    Modifier
                                                        .graphicsLayer {
                                                            translationX =
                                                                startOffset + pointFraction * trackWidth - 4.dp.toPx()
                                                        }
                                                        .size(2.dp)
                                                        .background(
                                                            trackColor,
                                                            CircleShape
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        Modifier
                            .graphicsLayer {
                                val startOffset =
                                    if (startIcon != null)
                                        startIconWidthState.floatValue + with(density) { 24.dp.toPx() }
                                    else
                                        with(density) { 8.dp.toPx() }

                                scaleX = thumbScale
                                scaleY = thumbScale
                                translationX =
                                    (startOffset + fraction * trackWidthState.floatValue - size.width / 2f)
                                        .fastCoerceIn(
                                            startOffset - size.width / 4f,
                                            startOffset + trackWidthState.floatValue - size.width * 3f / 4f
                                        )
                                translationY =
                                    if (startLabel != null || endLabel != null) trackPositionState.floatValue + with(
                                        density
                                    ) { 26.dp.toPx() } + size.height / 2f else trackPositionState.floatValue + with(
                                        density
                                    ) { 8.dp.toPx() }
                            }
                            .then(
                                if (enabled) {
                                    Modifier
                                        .draggable(
                                            rememberDraggableState { delta ->
                                                val trackWidth = trackWidthState.floatValue
                                                if (trackWidth > 0f) {
                                                    val targetValue =
                                                        (lastDragValue + delta / trackWidth * (valueRange.endInclusive - valueRange.start))
                                                            .fastCoerceIn(
                                                                valueRange.start,
                                                                valueRange.endInclusive
                                                            )
                                                    snapPoints.forEach { snap ->
                                                        if ((lastDragValue < snap && targetValue >= snap) ||
                                                            (snap in targetValue..<lastDragValue)
                                                        ) {
                                                            haptics.performHapticFeedback(
                                                                HapticFeedbackType.SegmentTick
                                                            )
                                                        }
                                                    }
                                                    lastDragValue = targetValue
                                                    val snappedValue =
                                                        if (snapPoints.isNotEmpty()) snapIfClose(
                                                            targetValue,
                                                            snapPoints,
                                                            snapThreshold * (valueRange.endInclusive - valueRange.start),
                                                        ) else targetValue
                                                    onValueChange(snappedValue)
                                                }
                                            },
                                            Orientation.Horizontal,
                                            startDragImmediately = true,
                                            onDragStarted = {
                                                isPressed = true
                                                lastDragValue = value
                                            },
                                            onDragStopped = {
                                                isPressed = false
                                            }
                                        )
                                } else {
                                    Modifier
                                }
                            )
                            .size(40f.dp, 24f.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(28.dp),
                                ambientColor = Color.Black.copy(0.15f),
                                spotColor = Color.Black.copy(0.15f)
                            )
                            .clip(RoundedCornerShape(28.dp))
                            .background(if (enabled) Color.White else trackColor)
                    )

                    if (isPressed && enabled) {
                        val thumbWidth = with(density) { 40.dp.toPx() }
                        val sliderStart =
                            if (startIcon != null)
                                startIconWidthState.floatValue + with(density) { 24.dp.toPx() }
                            else with(density) { 8.dp.toPx() }
                        val thumbCenter =
                            (sliderStart + fraction * trackWidthState.floatValue).fastCoerceIn(
                                sliderStart + thumbWidth / 4f,
                                sliderStart + trackWidthState.floatValue - thumbWidth / 4f
                            )
                        val thumbTop =
                            if (startLabel != null || endLabel != null)
                                trackPositionState.floatValue + with(density) { 26.dp.toPx() } +
                                    with(density) { 12.dp.toPx() }
                            else
                                trackPositionState.floatValue + with(density) { 8.dp.toPx() }

                        Box(
                            modifier = Modifier
                                .onSizeChanged {
                                    bubbleWidthState.floatValue = it.width.toFloat()
                                    bubbleHeightState.floatValue = it.height.toFloat()
                                }
                                .graphicsLayer {
                                    val edge = with(density) { 4.dp.toPx() }
                                    translationX =
                                        (thumbCenter - bubbleWidthState.floatValue / 2f)
                                            .coerceIn(
                                                edge,
                                                (contentWidthState.floatValue
                                                    - bubbleWidthState.floatValue - edge)
                                                    .coerceAtLeast(edge)
                                            )
                                    translationY =
                                        thumbTop - bubbleHeightState.floatValue - with(density) { 10.dp.toPx() }
                                }
                                .shadow(
                                    elevation = 3.dp,
                                    shape = RoundedCornerShape(12.dp),
                                    ambientColor = Color.Black.copy(0.2f),
                                    spotColor = Color.Black.copy(0.2f)
                                )
                                .background(
                                    if (isDarkTheme) Color(0xFF1C1C1E) else Color(0xFFE3E3E8),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${(fraction * 100).fastRoundToInt()}%",
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White else Color.Black,
                                    fontFamily = FontFamily(Font(R.font.sf_pro))
                                )
                            )
                        }
                    }
                }
            }

            if (independent) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (label != null) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = labelTextColor.copy(alpha = 0.6f),
                                    fontFamily = FontFamily(Font(R.font.sf_pro))
                                ),
                            )
                            if (description != null) {
                                Spacer(modifier = Modifier.width(4.dp))
                                InfoDot(description = description)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(backgroundColor, RoundedCornerShape(28.dp))
                            .padding(horizontal = 8.dp, vertical = 0.dp)
                            .heightIn(min = 58.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        content()
                    }
                }
            } else {
                if (label != null) Log.w(
                    "StyledSlider",
                    "Label is ignored when independent is false"
                )
                if (description != null) Log.w(
                    "StyledSlider",
                    "Description is ignored when independent is false"
                )
                content()
            }
}

private fun snapIfClose(value: Float, points: List<Float>, threshold: Float = 0.05f): Float {
    val nearest = points.minByOrNull { abs(it - value) } ?: value
    return if (abs(nearest - value) <= threshold) nearest else value
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES, wallpaper = GREEN_DOMINATED_EXAMPLE)
@Composable
fun StyledSliderPreview() {
    val a = remember { mutableFloatStateOf(0.5f) }
    LibrePodsTheme() {
        StyledScaffold(
            title = "test",
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(72.dp))
                StyledSlider(
                    value = a.floatValue,
                    onValueChange = {
                        a.floatValue = it
                    },
                    valueRange = 0f..2f,
                    snapPoints = listOf(1f),
                    snapThreshold = 0.1f,
                    independent = true,
                    startIcon = "A",
                    endIcon = "B",
                )
                StyledSlider(
                    label = "Small label",
                    description = "This is a somewhat long descriptionRes",
                    value = a.floatValue,
                    onValueChange = {
                        a.floatValue = it
                    },
                    valueRange = 0f..2f,
                    snapPoints = listOf(1f),
                    snapThreshold = 0.1f,
                    independent = true,
                    startIcon = "A",
                    endIcon = "B",
                )
            }
        }
    }
}
