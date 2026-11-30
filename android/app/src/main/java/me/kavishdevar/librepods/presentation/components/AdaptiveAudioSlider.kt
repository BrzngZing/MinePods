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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.R

/**
 * Adaptive audio strength slider, shown inline under the listening mode selector when the
 * listening mode is set to Adaptive.
 *
 * @param strength raw AUTO_ANC_STRENGTH value reported by the AirPods (0..100), or null when unknown.
 * @param onStrengthChange called with the raw AUTO_ANC_STRENGTH byte to send to the AirPods.
 */
@Composable
fun AdaptiveAudioSlider(
    strength: Int?,
    onStrengthChange: (Byte) -> Unit
) {
    val sliderValue = remember(strength) {
        mutableFloatStateOf(100f - (strength?.toFloat() ?: 50f))
    }
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    StyledSlider(
        label = stringResource(R.string.adaptive_audio),
        value = sliderValue.floatValue,
        onValueChange = {
            sliderValue.floatValue = it
            job?.cancel()
            job = scope.launch {
                delay(150)
                onStrengthChange((100 - it).toInt().toByte())
            }
        },
        valueRange = 0f..100f,
        snapPoints = listOf(0f, 50f, 100f),
        showSnapDots = false,
        independent = true,
        description = stringResource(R.string.adaptive_audio_slider_description),
    )
}
