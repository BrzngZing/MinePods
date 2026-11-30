package me.kavishdevar.librepods.presentation.screens.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.kavishdevar.librepods.R

@Composable
fun PrivacyPolicyPage(
    onForward: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.privacy_policy),
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = stringResource(R.string.privacy_last_updated),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PolicySection(R.string.privacy_overview_title, R.string.privacy_overview_body)
            PolicyText(R.string.privacy_overview_body2)

            PolicySection(R.string.privacy_third_party_title, R.string.privacy_third_party_body)

            PolicySection(R.string.privacy_email_title, R.string.privacy_email_body)
            PolicyText(R.string.privacy_email_body2)

            PolicySection(R.string.privacy_github_title, R.string.privacy_github_body)
            PolicyText(R.string.privacy_github_bullet_version)
            PolicyText(R.string.privacy_github_bullet_device)
            PolicyText(R.string.privacy_github_bullet_android)
            PolicyText(R.string.privacy_github_bullet_source)
            PolicyText(R.string.privacy_github_body2)

            PolicySection(R.string.privacy_contact_title, R.string.privacy_contact_body)
        }

        Button(
            onClick = onForward,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = stringResource(R.string.i_agree),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun PolicySection(
    @StringRes title: Int,
    @StringRes body: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium
        )
        PolicyText(body)
    }
}

@Composable
private fun PolicyText(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
