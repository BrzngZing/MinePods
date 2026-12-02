/*
    LibrePods - AirPods liberated from Apple鈥檚 ecosystem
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

@file:OptIn(ExperimentalEncodingApi::class)

package me.kavishdevar.librepods.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import me.kavishdevar.librepods.R
import kotlin.io.encoding.ExperimentalEncodingApi

@Composable
fun AudioSettings(
    conversationAwarenessCapability: Boolean,
    conversationAwarenessEnabled: Boolean,
    loudSoundReductionCapability: Boolean,
    customEqCapability: Boolean,

    navigateToConversationAwareness: () -> Unit,

    loudSoundReductionChecked: Boolean,
    onLoudSoundReductionCheckedChange: (Boolean) -> Unit,

    navigateToEqualizer: () -> Unit,

    headGesturesCapability: Boolean,
    headGesturesEnabled: Boolean,
    navigateToHeadTracking: () -> Unit,

    vendorIdHook: Boolean
) {
    StyledList(title = stringResource(R.string.features)) {
        if (conversationAwarenessCapability) {
            StyledListItem(
                name = stringResource(R.string.conversation_awareness),
                description = if (conversationAwarenessEnabled) {
                    stringResource(R.string.on)
                } else {
                    stringResource(R.string.off)
                },
                onClick = navigateToConversationAwareness,
            )
        }

        if (loudSoundReductionCapability && vendorIdHook) {
            StyledToggle(
                label = stringResource(R.string.loud_sound_reduction),
                description = stringResource(R.string.loud_sound_reduction_description),
                checked = loudSoundReductionChecked,
                onCheckedChange = onLoudSoundReductionCheckedChange,
            )
        }

        if (headGesturesCapability) {
            StyledListItem(
                name = stringResource(R.string.head_gestures),
                description = if (headGesturesEnabled) {
                    stringResource(R.string.on)
                } else {
                    stringResource(R.string.off)
                },
                onClick = navigateToHeadTracking,
            )
        }

        if (customEqCapability) {
            StyledListItem(
                name = stringResource(R.string.equalizer),
                onClick = navigateToEqualizer,
            )
        }
    }
}
