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

package me.kavishdevar.librepods.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.bluetooth.AACPManager
import me.kavishdevar.librepods.presentation.components.StyledList
import me.kavishdevar.librepods.presentation.components.StyledSlider
import me.kavishdevar.librepods.presentation.components.StyledToggle
import me.kavishdevar.librepods.presentation.viewmodel.AirPodsViewModel
import me.kavishdevar.librepods.presentation.viewmodel.AppSettingsViewModel

@Composable
fun ConversationAwarenessScreen(
    airPodsViewModel: AirPodsViewModel,
    viewModel: AppSettingsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val airPodsState by airPodsViewModel.uiState.collectAsState()

    val conversationAwarenessEnabled =
        airPodsState.controlStates[AACPManager.Companion.ControlCommandIdentifiers.CONVERSATION_DETECT_CONFIG]?.getOrNull(
            0
        ) == 0x01.toByte()

    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 84.dp
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(topPadding))

        StyledList {
            StyledToggle(
                label = stringResource(R.string.conversation_awareness),
                description = stringResource(R.string.conversation_awareness_description),
                checked = conversationAwarenessEnabled,
                onCheckedChange = { checked ->
                    airPodsViewModel.setControlCommandBoolean(
                        AACPManager.Companion.ControlCommandIdentifiers.CONVERSATION_DETECT_CONFIG,
                        checked
                    )
                },
            )

            StyledToggle(
                label = stringResource(R.string.conversation_awareness_pause_music),
                description = stringResource(R.string.conversation_awareness_pause_music_description),
                checked = state.conversationAwarenessPauseMusicEnabled,
                onCheckedChange = viewModel::setConversationAwarenessPauseMusicEnabled,
            )

            StyledToggle(
                label = stringResource(R.string.relative_conversation_awareness_volume),
                description = stringResource(R.string.relative_conversation_awareness_volume_description),
                checked = state.relativeConversationAwarenessVolumeEnabled,
                onCheckedChange = viewModel::setRelativeConversationAwarenessVolumeEnabled,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        StyledSlider(
            label = stringResource(R.string.conversation_awareness_volume),
            value = state.conversationAwarenessVolume,
            valueRange = 10f..85f,
            snapPoints = listOf(44f),
            startLabel = "10%",
            endLabel = "85%",
            onValueChange = { newValue ->
                viewModel.setConversationAwarenessVolume(newValue)
            },
            independent = true,
        )

        Spacer(modifier = Modifier.height(bottomPadding))
    }
}
