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

import android.content.Intent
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.presentation.components.AppInfoCard
import me.kavishdevar.librepods.presentation.components.StyledList
import me.kavishdevar.librepods.presentation.components.StyledListItem

@Composable
fun AboutAppScreen(
    navigateToReleaseNotesScreen: () -> Unit,
    navigateToSupportOriginalAuthor: () -> Unit
) {
    val context = LocalContext.current
    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 84.dp
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp
    val scrollState = rememberScrollState()
    val openUrl: (String) -> Unit = { url ->
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(topPadding))
        AppInfoCard(
            navigateToReleaseNotesScreen = navigateToReleaseNotesScreen,
            titleRes = null
        )

        Spacer(modifier = Modifier.height(16.dp))

        StyledList(title = stringResource(R.string.project_info)) {
            StyledListItem(
                name = stringResource(R.string.original_project),
                description = stringResource(R.string.original_project_value),
            )
            StyledListItem(
                name = stringResource(R.string.original_author),
                description = stringResource(R.string.original_author_value),
            )
            StyledListItem(
                name = stringResource(R.string.maintainer),
                description = stringResource(R.string.maintainer_value),
            )
            StyledListItem(
                name = stringResource(R.string.based_on_version),
                description = stringResource(R.string.based_on_version_value),
            )
            StyledListItem(
                name = stringResource(R.string.original_project_github),
                onClick = { openUrl("https://github.com/librepods-org/librepods") },
            )
            StyledListItem(
                name = stringResource(R.string.fork_github),
                onClick = { openUrl("https://github.com/BrzngZing/librepods-mine") },
            )
            StyledListItem(
                name = stringResource(R.string.support_original_author),
                onClick = navigateToSupportOriginalAuthor,
            )
        }

        Spacer(modifier = Modifier.height(bottomPadding))
    }
}
