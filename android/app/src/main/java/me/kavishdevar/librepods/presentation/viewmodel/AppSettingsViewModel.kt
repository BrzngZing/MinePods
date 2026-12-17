package me.kavishdevar.librepods.presentation.viewmodel

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.data.XposedRemotePrefProvider
import me.kavishdevar.librepods.utils.RootSpatialAudioController
import me.kavishdevar.librepods.utils.SpatialAudioMode
import kotlin.math.roundToInt

data class AppSettingsUiState(
    val persistentNotification: Boolean = true,
    val hideFromRecents: Boolean = false,
    val conversationAwarenessPauseMusicEnabled: Boolean = false,
    val relativeConversationAwarenessVolumeEnabled: Boolean = true,
    val disconnectWhenNotWearing: Boolean = false,
    val takeoverWhenDisconnected: Boolean = false,
    val takeoverWhenIdle: Boolean = false,
    val takeoverWhenMusic: Boolean = false,
    val takeoverWhenCall: Boolean = false,
    val takeoverWhenRingingCall: Boolean = false,
    val takeoverWhenMediaStart: Boolean = false,
    val useAlternateHeadTrackingPackets: Boolean = true,
    val spatialAudioMode: SpatialAudioMode = SpatialAudioMode.OFF,
    val spatialAudioCapabilityChecked: Boolean = false,
    val spatialAudioHelperAvailable: Boolean = false,
    val spatializerAvailable: Boolean = false,
    val spatialAudioBusy: Boolean = false,
    val spatialAudioError: String? = null,
    val conversationAwarenessVolume: Float = 43f,
    val showCameraDialog: Boolean = false,
    val cameraPackageValue: String = "",
    val cameraPackageError: String? = null,
    val vendorIdHook: Boolean = false,
    val vendorAttSocket: Boolean = false,
    val smartRoutingAutoTakeover: Boolean = false,
    val connectionSuccessful: Boolean = false
)

class AppSettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val sharedPreferences = application.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(AppSettingsUiState())
    val uiState = _uiState.asStateFlow()

    private val xposedRemotePref = XposedRemotePrefProvider.create()
    private val spatialAudioController = RootSpatialAudioController(application)

    val sharedPrefListener = SharedPreferences.OnSharedPreferenceChangeListener { sharedPref, key ->
        when (key) {
            "connection_successful" ->
                _uiState.update { it.copy(connectionSuccessful = sharedPref.getBoolean(key, false)) }
            SpatialAudioMode.PREFERENCE_KEY, "spatial_audio_enabled", null ->
                _uiState.update {
                    it.copy(spatialAudioMode = SpatialAudioMode.fromPreferences(sharedPref))
                }
            "vendor_att_socket" ->
                _uiState.update { it.copy(vendorAttSocket = sharedPref.getBoolean(key, false)) }
            "smart_routing_auto_takeover" ->
                _uiState.update {
                    it.copy(smartRoutingAutoTakeover = sharedPref.getBoolean(key, false))
                }
        }
    }


    init {
        sharedPreferences.registerOnSharedPreferenceChangeListener(sharedPrefListener)
        loadSettings()
        refreshSpatialAudioCapability()
    }

    override fun onCleared() {
        sharedPreferences.unregisterOnSharedPreferenceChangeListener(sharedPrefListener)
    }

    private fun loadSettings() {
        _uiState.update { currentState ->
            currentState.copy(
                persistentNotification = sharedPreferences.getBoolean("persistent_notification", true),
                hideFromRecents = sharedPreferences.getBoolean("hide_from_recents", false),
                conversationAwarenessPauseMusicEnabled = sharedPreferences.getBoolean("conversation_awareness_pause_music", false),
                relativeConversationAwarenessVolumeEnabled = sharedPreferences.getBoolean("relative_conversation_awareness_volume", true),
                disconnectWhenNotWearing = sharedPreferences.getBoolean("disconnect_when_not_wearing", false),
                takeoverWhenDisconnected = sharedPreferences.getBoolean("takeover_when_disconnected", false),
                takeoverWhenIdle = sharedPreferences.getBoolean("takeover_when_idle", false),
                takeoverWhenMusic = sharedPreferences.getBoolean("takeover_when_music", false),
                takeoverWhenCall = sharedPreferences.getBoolean("takeover_when_call", false),
                takeoverWhenRingingCall = sharedPreferences.getBoolean("takeover_when_ringing_call", false),
                takeoverWhenMediaStart = sharedPreferences.getBoolean("takeover_when_media_start", false),
                useAlternateHeadTrackingPackets = sharedPreferences.getBoolean("use_alternate_head_tracking_packets", true),
                spatialAudioMode = SpatialAudioMode.fromPreferences(sharedPreferences),
                conversationAwarenessVolume = sharedPreferences.getInt("conversation_awareness_volume", 43).toFloat(),
                cameraPackageValue = sharedPreferences.getString("custom_camera_package", "") ?: "",
                vendorIdHook = xposedRemotePref.getBoolean("vendor_id_hook", false),
                vendorAttSocket = sharedPreferences.getBoolean("vendor_att_socket", false),
                smartRoutingAutoTakeover = sharedPreferences.getBoolean(
                    "smart_routing_auto_takeover", false
                ),
                connectionSuccessful = sharedPreferences.getBoolean("connection_successful", false)
            )
        }
    }

    fun setPersistentNotification(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("persistent_notification", enabled) }
        _uiState.update { it.copy(persistentNotification = enabled) }
    }

    fun setHideFromRecents(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("hide_from_recents", enabled) }
        _uiState.update { it.copy(hideFromRecents = enabled) }
    }

    fun setConversationAwarenessPauseMusicEnabled(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("conversation_awareness_pause_music", enabled) }
        _uiState.update { it.copy(conversationAwarenessPauseMusicEnabled = enabled) }
    }

    fun setRelativeConversationAwarenessVolumeEnabled(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("relative_conversation_awareness_volume", enabled) }
        _uiState.update { it.copy(relativeConversationAwarenessVolumeEnabled = enabled) }
    }

    fun setDisconnectWhenNotWearing(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("disconnect_when_not_wearing", enabled) }
        _uiState.update { it.copy(disconnectWhenNotWearing = enabled) }
    }

    fun setTakeoverWhenDisconnected(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("takeover_when_disconnected", enabled) }
        _uiState.update { it.copy(takeoverWhenDisconnected = enabled) }
    }

    fun setTakeoverWhenIdle(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("takeover_when_idle", enabled) }
        _uiState.update { it.copy(takeoverWhenIdle = enabled) }
    }

    fun setTakeoverWhenMusic(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("takeover_when_music", enabled) }
        _uiState.update { it.copy(takeoverWhenMusic = enabled) }
    }

    fun setTakeoverWhenCall(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("takeover_when_call", enabled) }
        _uiState.update { it.copy(takeoverWhenCall = enabled) }
    }

    fun setTakeoverWhenRingingCall(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("takeover_when_ringing_call", enabled) }
        _uiState.update { it.copy(takeoverWhenRingingCall = enabled) }
    }

    fun setTakeoverWhenMediaStart(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("takeover_when_media_start", enabled) }
        _uiState.update { it.copy(takeoverWhenMediaStart = enabled) }
    }

    fun setUseAlternateHeadTrackingPackets(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("use_alternate_head_tracking_packets", enabled) }
        _uiState.update { it.copy(useAlternateHeadTrackingPackets = enabled) }
    }

    fun refreshSpatialAudioCapability() {
        _uiState.update {
            it.copy(spatialAudioBusy = true, spatialAudioError = null)
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = spatialAudioController.query()
            _uiState.update {
                it.copy(
                    spatialAudioCapabilityChecked = true,
                    spatialAudioHelperAvailable = result.helperAvailable,
                    spatializerAvailable = result.spatializerAvailable,
                    spatialAudioBusy = false,
                    spatialAudioError = result.error
                )
            }
        }
    }

    fun setSpatialAudioMode(mode: SpatialAudioMode) {
        if (_uiState.value.spatialAudioBusy) return
        _uiState.update { it.copy(spatialAudioBusy = true, spatialAudioError = null) }
        viewModelScope.launch(Dispatchers.IO) {
            // Until local AirPods playback and AACP are both ready, the
            // head-tracked selection behaves as fixed spatial audio. The
            // service promotes it to RELATIVE_WORLD after creating UHID.
            val platformMode = if (mode == SpatialAudioMode.HEAD_TRACKED) {
                SpatialAudioMode.FIXED
            } else {
                mode
            }
            val result = spatialAudioController.setMode(platformMode)
            val succeeded = result.supported
            if (succeeded) {
                sharedPreferences.edit {
                    putString(SpatialAudioMode.PREFERENCE_KEY, mode.preferenceValue)
                    remove("spatial_audio_enabled")
                }
            }
            _uiState.update {
                it.copy(
                    spatialAudioMode = if (succeeded) mode else it.spatialAudioMode,
                    spatialAudioCapabilityChecked = true,
                    spatialAudioHelperAvailable = result.helperAvailable,
                    spatializerAvailable = result.spatializerAvailable,
                    spatialAudioBusy = false,
                    spatialAudioError = result.error
                )
            }
        }
    }

    fun setConversationAwarenessVolume(volume: Float) {
        sharedPreferences.edit { putInt("conversation_awareness_volume", volume.roundToInt()) }
        _uiState.update { it.copy(conversationAwarenessVolume = volume) }
    }

    fun setShowCameraDialog(show: Boolean) {
        _uiState.update { it.copy(showCameraDialog = show) }
    }

    fun setCameraPackageValue(value: String) {
        _uiState.update { it.copy(cameraPackageValue = value) }
    }

    fun setCameraPackageError(error: String?) {
        _uiState.update { it.copy(cameraPackageError = error) }
    }

    fun saveCameraPackage() {
        if (_uiState.value.cameraPackageValue.isBlank()) {
            sharedPreferences.edit { remove("custom_camera_package") }
        } else {
            sharedPreferences.edit { putString("custom_camera_package", _uiState.value.cameraPackageValue) }
        }
        setShowCameraDialog(false)
    }

    fun setVendorIdHook(enabled: Boolean) {
        xposedRemotePref.putBoolean("vendor_id_hook", enabled)
        _uiState.update { it.copy(vendorIdHook = enabled) }
    }

    fun setVendorAttSocket(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("vendor_att_socket", enabled) }
        _uiState.update { it.copy(vendorAttSocket = enabled) }
    }

    fun setSmartRoutingAutoTakeover(enabled: Boolean) {
        sharedPreferences.edit { putBoolean("smart_routing_auto_takeover", enabled) }
        _uiState.update { it.copy(smartRoutingAutoTakeover = enabled) }
    }
}
