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

@file:OptIn(ExperimentalEncodingApi::class)

package me.kavishdevar.librepods.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import me.kavishdevar.librepods.R
import kotlin.io.encoding.ExperimentalEncodingApi

@Composable
fun AboutCard(
    modelName: String,
    actualModel: String,
    serialNumbers: List<String>,
    version: String?,
    navigateToVersion: () -> Unit,
    titleRes: Int = R.string.about,
    collapsible: Boolean = false
) {
    val displaySerials = remember(serialNumbers) {
        if (serialNumbers.size >= 3) {
            listOf(
                serialNumbers[0],
                "􀀛 ${serialNumbers[1]}",
                "􀀧 ${serialNumbers[2]}"
            )
        } else {
            serialNumbers
        }
    }

    val serialNumber = remember { mutableIntStateOf(0) }
    val serialValue = displaySerials.getOrNull(serialNumber.intValue) ?: "—"

    StyledList(
        title = stringResource(titleRes),
        collapsible = collapsible,
        initiallyExpanded = !collapsible
    ) {
        StyledListItem(
            name = stringResource(R.string.model_name),
            description = modelName.ifBlank { "—" }
        )

        StyledListItem(
            name = stringResource(R.string.model_number),
            description = actualModel.ifBlank { "—" }
        )

        if (displaySerials.isNotEmpty()) {
            StyledListItem (
                name = stringResource(R.string.serial_number),
                description = serialValue,
                onClick = {
                    serialNumber.intValue = (serialNumber.intValue + 1) % displaySerials.size
                }
            )
        }

        StyledListItem(
            name = stringResource(R.string.version),
            description = version ?: "—",
            onClick = navigateToVersion,
        )
    }
}
