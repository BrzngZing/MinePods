package me.kavishdevar.librepods.presentation.screens.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.rememberPermissionState
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.presentation.MaterialIcons
import me.kavishdevar.librepods.presentation.components.ListItemOrientation
import me.kavishdevar.librepods.presentation.components.StyledList
import me.kavishdevar.librepods.presentation.components.StyledListItem
import me.kavishdevar.librepods.presentation.components.StyledListScope

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PermissionsPage(
    onBackward: () -> Unit,
    onForward: () -> Unit
) {
    var grantingAll by remember { mutableStateOf(false) }

    val phonePermissionState = rememberMultiplePermissionsState(
        listOf(
            "android.permission.READ_PHONE_STATE",
            "android.permission.ANSWER_PHONE_CALLS"
        )
    ) { }

    val notificationPermissionState = rememberPermissionState("android.permission.POST_NOTIFICATIONS") {
        if (grantingAll && !phonePermissionState.allPermissionsGranted) {
            phonePermissionState.launchMultiplePermissionRequest()
        }
    }

    val bluetoothPermissionsState = rememberMultiplePermissionsState(
        listOf(
            "android.permission.BLUETOOTH_CONNECT",
            "android.permission.BLUETOOTH_SCAN",
            "android.permission.BLUETOOTH",
            "android.permission.BLUETOOTH_ADMIN",
            "android.permission.BLUETOOTH_ADVERTISE"
        )
    ) {
        if (grantingAll) {
            if (!notificationPermissionState.status.isGranted) {
                notificationPermissionState.launchPermissionRequest()
            } else if (!phonePermissionState.allPermissionsGranted) {
                phonePermissionState.launchMultiplePermissionRequest()
            }
        }
    }

    val bluetoothGranted = bluetoothPermissionsState.allPermissionsGranted
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.permissions),
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = stringResource(R.string.permissions_required),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PermissionGroup(title = stringResource(R.string.required_permissions)) {
                val iconColor by animateColorAsState(
                    if (bluetoothGranted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                val containerColor by animateColorAsState(
                    if (bluetoothGranted) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surfaceContainerHighest
                )

                StyledListItem(
                    name = stringResource(R.string.bluetooth),
                    onClick = if (!bluetoothGranted) {
                        {
                            grantingAll = false
                            bluetoothPermissionsState.launchMultiplePermissionRequest()
                        }
                    } else null,
                    description = stringResource(R.string.required_to_communicate_with_airpods),
                    orientation = ListItemOrientation.Vertical,
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    containerColor,
                                    MaterialShapes.SoftBurst.normalized().toShape()
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MaterialIcons.bluetooth,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = iconColor
                            )
                        }
                    },
                )
            }

            PermissionGroup(title = stringResource(R.string.optional_permissions)) {
                val notificationGranted = notificationPermissionState.status.isGranted
                val phoneGranted = phonePermissionState.allPermissionsGranted

                val notificationIconColor by animateColorAsState(
                    if (notificationGranted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                val notificationContainerColor by animateColorAsState(
                    if (notificationGranted) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surfaceContainerHighest
                )
                val phoneIconColor by animateColorAsState(
                    if (phoneGranted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                val phoneContainerColor by animateColorAsState(
                    if (phoneGranted) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surfaceContainerHighest
                )

                StyledListItem(
                    name = stringResource(R.string.notifications),
                    onClick = if (!notificationGranted) {
                        {
                            grantingAll = false
                            notificationPermissionState.launchPermissionRequest()
                        }
                    } else null,
                    description = stringResource(R.string.show_battery_status),
                    orientation = ListItemOrientation.Vertical,
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    notificationContainerColor,
                                    MaterialShapes.SoftBurst.normalized().toShape()
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MaterialIcons.notifications,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = notificationIconColor
                            )
                        }
                    },
                )
                StyledListItem(
                    name = stringResource(R.string.phone),
                    onClick = if (!phoneGranted) {
                        {
                            grantingAll = false
                            phonePermissionState.launchMultiplePermissionRequest()
                        }
                    } else null,
                    description = stringResource(R.string.respond_to_phone_calls_with_head_gestures),
                    orientation = ListItemOrientation.Vertical,
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    phoneContainerColor,
                                    MaterialShapes.SoftBurst.normalized().toShape()
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MaterialIcons.call,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = phoneIconColor
                            )
                        }
                    },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onBackward,
                modifier = Modifier.height(52.dp)
            ) {
                Text(stringResource(R.string.back))
            }
            Button(
                onClick = {
                    if (bluetoothGranted) {
                        onForward()
                    } else {
                        grantingAll = true
                        bluetoothPermissionsState.launchMultiplePermissionRequest()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(
                    text = stringResource(
                        if (bluetoothGranted) R.string.done else R.string.grant_all
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PermissionGroup(
    title: String,
    content: @Composable StyledListScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
        StyledList(content = content)
    }
}
