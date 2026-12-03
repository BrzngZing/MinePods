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

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.R
import kotlin.math.abs

private const val ADAPTIVE_STRENGTH_USER_PREF = "adaptive_strength_user"
private const val ADAPTIVE_STRENGTH_LEGACY_PREF = "adaptive_strength"
private const val ADAPTIVE_STRENGTH_DEFAULT = 51

/**
 * Adaptive audio strength slider, shown inline under the listening mode selector when the
 * listening mode is set to Adaptive.
 *
 * The value picked by the user is the single source of truth. It is written as soon as the slider
 * moves and pushed back to the accessory whenever this screen is opened, so the strength the
 * accessory resets on reconnect can never move the thumb. Reports from the accessory are only
 * followed until the user has picked a value for the first time.
 *
 * @param strength raw AUTO_ANC_STRENGTH value reported by the AirPods (0..100), or null when unknown.
 * @param onStrengthChange called with the raw AUTO_ANC_STRENGTH byte to send to the AirPods.
 */
@Composable
fun AdaptiveAudioSlider(
    strength: Int?,
    onStrengthChange: (Byte) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }

    fun readSavedStrength(): Int? =
        prefs.getInt(ADAPTIVE_STRENGTH_LEGACY_PREF, -1).takeIf { it in 0..100 }
            ?: prefs.getInt(ADAPTIVE_STRENGTH_USER_PREF, -1).takeIf { it in 0..100 }

    val savedStrength = remember { readSavedStrength() }
    var hasUserValue by remember { mutableStateOf(savedStrength != null) }
    var sliderValue by remember {
        mutableStateOf(
            (100 - (savedStrength ?: strength ?: ADAPTIVE_STRENGTH_DEFAULT))
                .coerceIn(0, 100).toFloat()
        )
    }
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    // Re-apply the saved value once per entry. This is what restores the setting after a
    // reconnect; no grace window or retry bookkeeping is needed.
    LaunchedEffect(Unit) {
        savedStrength?.let { onStrengthChange(it.toByte()) }
    }

    // Follow the accessory only while the user has never picked a value. Once the slider has
    // been used, device reports (including the reset on reconnect) are ignored.
    LaunchedEffect(strength) {
        if (hasUserValue || strength == null) return@LaunchedEffect
        val target = (100 - strength.coerceIn(0, 100)).toFloat()
        if (abs(target - sliderValue) > 1f) {
            sliderValue = target
        }
    }

    StyledSlider(
        label = stringResource(R.string.adaptive_audio),
        value = sliderValue,
        onValueChange = {
            sliderValue = it
            hasUserValue = true
            val raw = (100 - it).toInt().coerceIn(0, 100)
            prefs.edit()
                .putInt(ADAPTIVE_STRENGTH_LEGACY_PREF, raw)
                .putInt(ADAPTIVE_STRENGTH_USER_PREF, raw)
                .apply()
            job?.cancel()
            job = scope.launch {
                delay(150)
                onStrengthChange(raw.toByte())
            }
        },
        valueRange = 0f..100f,
        snapPoints = listOf(0f, 50f, 100f),
        showSnapDots = false,
        independent = true,
        description = stringResource(R.string.adaptive_audio_slider_description),
    )
}
