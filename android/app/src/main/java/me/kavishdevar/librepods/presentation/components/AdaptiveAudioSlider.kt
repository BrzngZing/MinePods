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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.R
import kotlin.math.abs

private const val ADAPTIVE_STRENGTH_PREF = "adaptive_strength"
private const val ADAPTIVE_STRENGTH_USER_PREF = "adaptive_strength_user"
private const val ADAPTIVE_STRENGTH_DEFAULT = 51
private const val DEVICE_ECHO_GRACE_MS = 1_500L
private const val RECONNECT_RESTORE_WINDOW_MS = 6_000L
private const val MAX_RESTORE_ATTEMPTS = 2

/**
 * Adaptive audio strength slider, shown inline under the listening mode selector when the
 * listening mode is set to Adaptive.
 *
 * The accessory resets `AUTO_ANC_STRENGTH` when the connection is re-established, which used to
 * move the slider to an end after every disconnect. The value the user picked here is therefore
 * stored separately (`adaptive_strength_user`) and pushed back after a reconnect instead of
 * adopting the reset. Device reports are ignored for a short window so the transient reset and
 * the echo of our own command cannot fight the finger.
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
    // Only values picked by the user are written here, so a firmware reset cannot overwrite them.
    val preferredStrength = remember {
        prefs.getInt(ADAPTIVE_STRENGTH_USER_PREF, -1)
    }
    val fallbackStrength = if (preferredStrength in 0..100) preferredStrength
    else prefs.getInt(ADAPTIVE_STRENGTH_PREF, ADAPTIVE_STRENGTH_DEFAULT).coerceIn(0, 100)

    val initialStrength = (strength ?: fallbackStrength).coerceIn(0, 100)
    var sliderValue by rememberSaveable {
        mutableStateOf((100 - initialStrength).toFloat())
    }
    var lastUserChangeAt by remember { mutableLongStateOf(0L) }
    var restoreAttempted by remember { mutableStateOf(false) }
    var restoreAttempts by remember { mutableIntStateOf(0) }
    val composedAt = remember { System.currentTimeMillis() }
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    fun userPreferred(): Int? {
        return prefs.getInt(ADAPTIVE_STRENGTH_USER_PREF, -1).takeIf { it in 0..100 }
    }

    // Sync values that come from the earbuds, but never while the user is dragging and never
    // immediately after we sent a command (that update is our own echo).
    LaunchedEffect(strength) {
        val reported = strength
        val now = System.currentTimeMillis()
        if (reported == null) {
            // The earbuds returned no value (fresh pairing, firmware update or a control state
            // refresh). Push the value we saved in the app back to them, once per session, after
            // giving the control state a moment to arrive.
            if (restoreAttempted) return@LaunchedEffect
            delay(1_200)
            restoreAttempted = true
            val saved = userPreferred()
                ?: prefs.getInt(ADAPTIVE_STRENGTH_PREF, ADAPTIVE_STRENGTH_DEFAULT)
                    .coerceIn(0, 100)
            lastUserChangeAt = System.currentTimeMillis()
            onStrengthChange(saved.toByte())
            return@LaunchedEffect
        }

        restoreAttempted = false
        if (now - lastUserChangeAt < DEVICE_ECHO_GRACE_MS) {
            return@LaunchedEffect
        }

        val safeReported = reported.coerceIn(0, 100)
        val preferred = userPreferred()
        val inRestoreWindow = now - composedAt < RECONNECT_RESTORE_WINDOW_MS
        if (preferred != null && inRestoreWindow && safeReported != preferred &&
            restoreAttempts < MAX_RESTORE_ATTEMPTS
        ) {
            // The accessory just reset the strength while reconnecting. Put the value the user
            // picked back instead of moving the slider to the reset position.
            restoreAttempts++
            lastUserChangeAt = now
            onStrengthChange(preferred.toByte())
            return@LaunchedEffect
        }

        val target = (100 - safeReported).toFloat()
        if (abs(target - sliderValue) > 1f) {
            sliderValue = target
        }
        if (!inRestoreWindow) {
            // A change that arrives later is a real change (for example from another device),
            // so remember it as the new preference.
            prefs.edit().putInt(ADAPTIVE_STRENGTH_USER_PREF, safeReported).apply()
        }
    }

    StyledSlider(
        label = stringResource(R.string.adaptive_audio),
        value = sliderValue,
        onValueChange = {
            sliderValue = it
            lastUserChangeAt = System.currentTimeMillis()
            job?.cancel()
            job = scope.launch {
                delay(150)
                val raw = (100 - it).toInt().coerceIn(0, 100)
                prefs.edit()
                    .putInt(ADAPTIVE_STRENGTH_PREF, raw)
                    .putInt(ADAPTIVE_STRENGTH_USER_PREF, raw)
                    .apply()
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
