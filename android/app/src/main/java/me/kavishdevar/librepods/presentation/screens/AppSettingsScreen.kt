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

package me.kavishdevar.librepods.presentation.screens

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import me.kavishdevar.librepods.BuildConfig
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.bluetooth.AACPManager
import me.kavishdevar.librepods.presentation.components.StyledBottomSheet
import me.kavishdevar.librepods.presentation.components.StyledButton
import me.kavishdevar.librepods.presentation.components.StyledIconButton
import me.kavishdevar.librepods.presentation.components.StyledInputField
import me.kavishdevar.librepods.presentation.components.StyledList
import me.kavishdevar.librepods.presentation.components.StyledListItem
import me.kavishdevar.librepods.presentation.components.StyledToggle
import me.kavishdevar.librepods.presentation.viewmodel.AppSettingsViewModel
import me.kavishdevar.librepods.presentation.viewmodel.AirPodsViewModel
import me.kavishdevar.librepods.utils.SpatialAudioMode
import me.kavishdevar.librepods.utils.XiaomiFusionSupport
import me.kavishdevar.librepods.utils.XposedState
import java.util.concurrent.TimeUnit

private enum class LsposedFeature {
    APPLE_IDENTITY,
    ATT_SOCKET,
    AUTO_TAKEOVER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsScreen(
    viewModel: AppSettingsViewModel = viewModel(),
    airPodsViewModel: AirPodsViewModel,
    navigateToAboutAirPods: () -> Unit,
    navigateToAboutApp: () -> Unit,
    navigateToDeviceInfo: () -> Unit,
    navigateToTroubleshooting: () -> Unit,
    navigateToOpenSourceLicenses: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val state by viewModel.uiState.collectAsState()
    val airPodsState by airPodsViewModel.uiState.collectAsState()

    val backdrop = rememberLayerBackdrop()

    val contactBottomSheet = remember { mutableStateOf(false) }
    val subjectState = remember { TextFieldState() }
    val descriptionState = remember { TextFieldState() }
    val subjectFocusRequester = remember { FocusRequester() }
    val descriptionFocusRequester = remember { FocusRequester() }

    val xiaomiFusionSupport = remember { XiaomiFusionSupport.detect(context) }
    var pendingLsposedFeature by remember { mutableStateOf<LsposedFeature?>(null) }
    val restartBluetoothText = stringResource(R.string.found_offset_restart_bluetooth)
    fun applyLsposedFeature(feature: LsposedFeature, enabled: Boolean) {
        when (feature) {
            LsposedFeature.APPLE_IDENTITY -> {
                Toast.makeText(context, restartBluetoothText, Toast.LENGTH_SHORT).show()
                viewModel.setVendorIdHook(enabled)
            }
            LsposedFeature.ATT_SOCKET -> viewModel.setVendorAttSocket(enabled)
            LsposedFeature.AUTO_TAKEOVER -> viewModel.setSmartRoutingAutoTakeover(enabled)
        }
    }

    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 84.dp
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .layerBackdrop(backdrop)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(modifier = Modifier.height(topPadding))

        val isDarkTheme = isSystemInDarkTheme()

        if (state.connectionSuccessful) {
            StyledToggle(
                title = stringResource(R.string.notifications),
                label = stringResource(R.string.persistent_notification),
                description = stringResource(R.string.persistent_notification_description),
                checked = state.persistentNotification,
                onCheckedChange = viewModel::setPersistentNotification,
                verticalPadding = 0.dp,
            )

            StyledToggle(
                title = stringResource(R.string.background),
                label = stringResource(R.string.hide_from_recents),
                description = stringResource(R.string.hide_from_recents_description),
                checked = state.hideFromRecents,
                onCheckedChange = viewModel::setHideFromRecents,
                verticalPadding = 0.dp,
            )

            if (context.checkSelfPermission("android.permission.BLUETOOTH_PRIVILEGED") == PackageManager.PERMISSION_GRANTED) {
                StyledToggle(
                    title = stringResource(R.string.ear_detection),
                    label = stringResource(R.string.disconnect_when_not_wearing),
                    description = stringResource(R.string.disconnect_when_not_wearing_description),
                    checked = state.disconnectWhenNotWearing,
                    onCheckedChange = viewModel::setDisconnectWhenNotWearing,
                    verticalPadding = 0.dp,
                )
            }

            StyledList(title = stringResource(R.string.takeover_airpods_state)) {
                StyledToggle(
                    label = stringResource(R.string.takeover_disconnected),
                    checked = state.takeoverWhenDisconnected,
                    onCheckedChange = viewModel::setTakeoverWhenDisconnected,
                )
                StyledToggle(
                    label = stringResource(R.string.takeover_idle),
                    description = stringResource(R.string.takeover_idle_desc),
                    checked = state.takeoverWhenIdle,
                    onCheckedChange = viewModel::setTakeoverWhenIdle,
                )
                StyledToggle(
                    label = stringResource(R.string.takeover_music),
                    checked = state.takeoverWhenMusic,
                    onCheckedChange = viewModel::setTakeoverWhenMusic,
                )

                StyledToggle(
                    label = stringResource(R.string.takeover_call),
                    checked = state.takeoverWhenCall,
                    onCheckedChange = viewModel::setTakeoverWhenCall,
                )
            }

            StyledList(title = stringResource(R.string.takeover_phone_state)) {
                StyledToggle(
                    label = stringResource(R.string.takeover_ringing_call),
                    checked = state.takeoverWhenRingingCall,
                    onCheckedChange = viewModel::setTakeoverWhenRingingCall,
                )
                StyledToggle(
                    label = stringResource(R.string.takeover_media_start),
                    checked = state.takeoverWhenMediaStart,
                    onCheckedChange = viewModel::setTakeoverWhenMediaStart,
                )
            }

            val spatialAudioControlsEnabled = state.spatialAudioCapabilityChecked &&
                state.spatializerAvailable && !state.spatialAudioBusy
            StyledList(
                title = stringResource(R.string.spatial_audio),
                description = when {
                    state.spatialAudioBusy || !state.spatialAudioCapabilityChecked ->
                        stringResource(R.string.spatial_audio_checking)
                    !state.spatializerAvailable ->
                        stringResource(R.string.spatial_audio_platform_unavailable)
                    state.spatialAudioError != null -> state.spatialAudioError
                    else -> stringResource(R.string.spatial_audio_mode_description)
                }
            ) {
                StyledListItem(
                    name = stringResource(R.string.spatial_audio_off),
                    description = stringResource(R.string.spatial_audio_off_description),
                    selected = state.spatialAudioMode == SpatialAudioMode.OFF,
                    onClick = { viewModel.setSpatialAudioMode(SpatialAudioMode.OFF) },
                    enabled = spatialAudioControlsEnabled
                )
                StyledListItem(
                    name = stringResource(R.string.spatial_audio_fixed),
                    description = stringResource(R.string.spatial_audio_fixed_description),
                    selected = state.spatialAudioMode == SpatialAudioMode.FIXED,
                    onClick = { viewModel.setSpatialAudioMode(SpatialAudioMode.FIXED) },
                    enabled = spatialAudioControlsEnabled
                )
                StyledListItem(
                    name = stringResource(R.string.spatial_audio_head_tracking),
                    description = if (state.spatialAudioHelperAvailable) {
                        stringResource(R.string.spatial_audio_description)
                    } else {
                        stringResource(R.string.spatial_audio_helper_unavailable)
                    },
                    selected = state.spatialAudioMode == SpatialAudioMode.HEAD_TRACKED,
                    onClick = {
                        viewModel.setSpatialAudioMode(SpatialAudioMode.HEAD_TRACKED)
                    },
                    enabled = spatialAudioControlsEnabled &&
                        state.spatialAudioHelperAvailable
                )
            }

            StyledToggle(
                title = stringResource(R.string.advanced_options), // shouldn't be here, but okay
                label = stringResource(R.string.use_alternate_head_tracking_packets),
                description = stringResource(R.string.use_alternate_head_tracking_packets_description),
                checked = state.useAlternateHeadTrackingPackets,
                onCheckedChange = viewModel::setUseAlternateHeadTrackingPackets,
                verticalPadding = 0.dp,
            )

            StyledToggle(
                label = stringResource(R.string.automatically_connect),
                description = stringResource(R.string.automatically_connect_description),
                checked = airPodsState.automaticConnectionEnabled,
                onCheckedChange = airPodsViewModel::setAutomaticConnectionEnabled,
                verticalPadding = 0.dp,
            )
        } else {
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = 2.dp)
            ) {
                Text(
                    text = stringResource(R.string.customizations_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                )
            }
        }

        if (XposedState.isAvailable && XposedState.bluetoothScopeEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surface,
                        RoundedCornerShape(28.dp)
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.lsposed_experimental_warning_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.lsposed_experimental_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (xiaomiFusionSupport.supportsAirPodsInFusion) {
                        Text(
                            text = stringResource(R.string.xiaomi_fusion_contention_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (xiaomiFusionSupport.isXiaomiDevice) {
                        Text(
                            text = stringResource(R.string.lsposed_xiaomi_fix_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            }
            StyledToggle(
                label = stringResource(R.string.act_as_an_apple_device) + " (${
                    stringResource(
                        R.string.requires_xposed
                    )
                })",
                description = stringResource(R.string.act_as_an_apple_device_description),
                checked = state.vendorIdHook,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        pendingLsposedFeature = LsposedFeature.APPLE_IDENTITY
                    } else {
                        applyLsposedFeature(LsposedFeature.APPLE_IDENTITY, false)
                    }
                },
                verticalPadding = 0.dp
            )
            if (state.vendorIdHook) {
                StyledToggle(
                    label = stringResource(R.string.vendor_att_socket),
                    description = stringResource(R.string.vendor_att_socket_description),
                    checked = state.vendorAttSocket,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            pendingLsposedFeature = LsposedFeature.ATT_SOCKET
                        } else {
                            applyLsposedFeature(LsposedFeature.ATT_SOCKET, false)
                        }
                    },
                    verticalPadding = 0.dp
                )
                StyledToggle(
                    label = stringResource(R.string.smart_routing_auto_takeover),
                    description = stringResource(R.string.smart_routing_auto_takeover_description),
                    checked = state.smartRoutingAutoTakeover,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            pendingLsposedFeature = LsposedFeature.AUTO_TAKEOVER
                        } else {
                            applyLsposedFeature(LsposedFeature.AUTO_TAKEOVER, false)
                        }
                    },
                    verticalPadding = 0.dp
                )
            }
        }

        if (!BuildConfig.PLAY_BUILD) {
            StyledList {
                StyledListItem(
                    name = stringResource(R.string.troubleshooting),
                    onClick = navigateToTroubleshooting,
                )
            }
        }

        StyledList(title = stringResource(R.string.contact)) {
            StyledListItem(
                name = stringResource(R.string.email),
                onClick = { contactBottomSheet.value = true },
            )

            StyledListItem(
                name = stringResource(R.string.github_issues),
                onClick = {
                    val appVersion =
                        Uri.encode("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    val device = Uri.encode("${Build.MANUFACTURER} ${Build.MODEL}")
                    val androidVersion = Uri.encode("${Build.ID} (${Build.DISPLAY})")
                    val appSource = Uri.encode(
                        when {
                            BuildConfig.PLAY_BUILD -> "Play"
                            else -> "GitHub"
                        }
                    )
                    val url = "https://github.com/BrzngZing/MinePods/issues/new" +
                        "?template=01-bug-report-android.yml" +
                        "&app-source=$appSource" +
                        "&app-version=$appVersion" +
                        "&device=$device" +
                        "&android-version=$androidVersion"

                    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                    context.startActivity(intent)
                },
            )
        }

        StyledList {
            StyledListItem(
                name = stringResource(R.string.about_airpods),
                onClick = navigateToAboutAirPods,
            )

            StyledListItem(
                name = stringResource(R.string.about_app),
                onClick = navigateToAboutApp,
            )

            StyledListItem(
                name = stringResource(R.string.device_info),
                onClick = navigateToDeviceInfo,
            )
        }

        StyledListItem(
            name = stringResource(R.string.open_source_licenses),
            onClick = navigateToOpenSourceLicenses,
        )

        Spacer(modifier = Modifier.height(bottomPadding))

        if (state.showCameraDialog) {
            AlertDialog(onDismissRequest = { viewModel.setShowCameraDialog(false) }, title = {
                Text(
                    stringResource(R.string.set_custom_camera_package),
                    fontFamily = FontFamily(Font(R.font.sf_pro)),
                    fontWeight = FontWeight.Medium
                )
            }, text = {
                Column {
                    Text(
                        stringResource(R.string.enter_custom_camera_package),
                        fontFamily = FontFamily(Font(R.font.sf_pro)),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    OutlinedTextField(
                        value = state.cameraPackageValue,
                        onValueChange = {
                            viewModel.setCameraPackageValue(it)
                            viewModel.setCameraPackageError(null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        isError = state.cameraPackageError != null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            capitalization = KeyboardCapitalization.None
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (isDarkTheme) Color(0xFF007AFF) else Color(
                                0xFF3C6DF5
                            ),
                            unfocusedBorderColor = if (isDarkTheme) Color.Gray else Color.LightGray
                        ),
                        supportingText = {
                            if (state.cameraPackageError != null) {
                                Text(
                                    state.cameraPackageError ?: "",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        label = { Text(stringResource(R.string.custom_camera_package)) })
                }
            }, confirmButton = {
                val successText = stringResource(R.string.custom_camera_package_set_success)
                TextButton(
                    onClick = {
                        viewModel.saveCameraPackage()
                        Toast.makeText(context, successText, Toast.LENGTH_SHORT).show()
                    }) {
                    Text(
                        stringResource(R.string.save),
                        fontFamily = FontFamily(Font(R.font.sf_pro)),
                        fontWeight = FontWeight.Medium
                    )
                }
            }, dismissButton = {
                TextButton(
                    onClick = { viewModel.setShowCameraDialog(false) }) {
                    Text(
                        stringResource(R.string.cancel),
                        fontFamily = FontFamily(Font(R.font.sf_pro)),
                        fontWeight = FontWeight.Medium
                    )
                }
            })
        }

        pendingLsposedFeature?.let { feature ->
            val baseDialogMessage = stringResource(R.string.lsposed_experimental_dialog_message)
            val appleIdentityWarning = stringResource(R.string.act_as_an_apple_device_warning)
            val contentionWarning = stringResource(R.string.xiaomi_fusion_contention_warning)
            val message = baseDialogMessage +
                (if (feature == LsposedFeature.APPLE_IDENTITY) "\n\n$appleIdentityWarning" else "") +
                (if (xiaomiFusionSupport.supportsAirPodsInFusion) "\n\n$contentionWarning" else "")
            AlertDialog(
                onDismissRequest = { pendingLsposedFeature = null },
                title = {
                    Text(
                        stringResource(R.string.lsposed_experimental_warning_title),
                        fontFamily = FontFamily(Font(R.font.sf_pro)),
                        fontWeight = FontWeight.Medium
                    )
                },
                text = {
                    Text(
                        message,
                        fontFamily = FontFamily(Font(R.font.sf_pro))
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val pending = pendingLsposedFeature
                            pendingLsposedFeature = null
                            if (pending != null) applyLsposedFeature(pending, true)
                        }
                    ) {
                        Text(
                            stringResource(R.string.proceed),
                            fontFamily = FontFamily(Font(R.font.sf_pro)),
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingLsposedFeature = null }) {
                        Text(
                            stringResource(R.string.cancel),
                            fontFamily = FontFamily(Font(R.font.sf_pro)),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            )
        }
    }

    StyledBottomSheet(
        visible = contactBottomSheet.value,
        onDismiss = { contactBottomSheet.value = false },
        backdrop = backdrop
    ) { _, progress ->
        val animatedPadding = lerp(16.dp, 2.dp, progress)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = animatedPadding)
                .padding(bottom = 16.dp),
        ) {
           Row(
               modifier = Modifier
                   .fillMaxWidth()
                   .padding(bottom = 16.dp),
               horizontalArrangement = Arrangement.SpaceBetween,
               verticalAlignment = Alignment.CenterVertically
           ) {
               StyledIconButton(
                   icon = "\uDBC0\uDD84",
                   onClick = { contactBottomSheet.value = false }
               )
               Text (
                   text = stringResource(R.string.describe_your_issue),
                   style = TextStyle(
                       fontSize = 18.sp,
                       fontFamily = FontFamily(Font(R.font.sf_pro)),
                       fontWeight = FontWeight.Bold,
                       textAlign = TextAlign.Center,
                       color = if (isSystemInDarkTheme()) Color.White else Color.Black
                   )
               )
               StyledIconButton(
                   icon = "\uDBC0\uDE1F",
                   surfaceColor = if (isSystemInDarkTheme()) Color(0xFF0091FF) else Color(0xFF0088FF),
                   iconTint = if (subjectState.text.isNotEmpty() && descriptionState.text.isNotEmpty()) Color.White else Color.Gray,
                   enabled = subjectState.text.isNotEmpty() && descriptionState.text.isNotEmpty(),
                   onClick = {
                       contactBottomSheet.value = false
                       val intent = Intent(Intent.ACTION_SENDTO).apply {
                           data = "mailto:".toUri()
                           putExtra(Intent.EXTRA_EMAIL, arrayOf("brzngzing@outlook.com"))
                           putExtra(Intent.EXTRA_SUBJECT, "LibrePods: ${subjectState.text}")
                           putExtra(
                               Intent.EXTRA_TEXT,
                               "${descriptionState.text}" +
                                   "\n\n----------" +
                                   "\nPhone details:" +
                                   "\nMANUFACTURER: ${Build.MANUFACTURER}" +
                                   "\nMODEL: ${Build.MODEL} (${Build.PRODUCT})" +
                                   "\nDISPLAY_VERSION: ${Build.DISPLAY}" +
                                   "\nID: ${Build.ID} (SDK ${Build.VERSION.SDK_INT_FULL})" +
                                   "\nXposed enabled/active: ${XposedState.isAvailable}/${XposedState.bluetoothScopeEnabled}" +
                                   "\n\nApp details:" +
                                   "\nVERSION: ${BuildConfig.VERSION_NAME}" +
                                   "\nVERSION_CODE: ${BuildConfig.VERSION_CODE}" +
                                   "\nFLAVOR: ${BuildConfig.FLAVOR}" +
                                   "\nBUILD_TYPE: ${BuildConfig.BUILD_TYPE}"
                           )
                       }
                       context.startActivity(intent)
                       subjectState.clearText()
                       descriptionState.clearText()
                   }
               )
           }

           Spacer(modifier = Modifier.height(8.dp))

           StyledInputField(
               inputState = subjectState,
               focusRequester = subjectFocusRequester,
               placeholder = stringResource(R.string.subject),
           )

           Spacer(modifier = Modifier.height(12.dp))

           StyledInputField(
               inputState = descriptionState,
               focusRequester = descriptionFocusRequester,
               placeholder = stringResource(R.string.describe_your_issue),
               singleLine = false,
           )
        }
    }
}
