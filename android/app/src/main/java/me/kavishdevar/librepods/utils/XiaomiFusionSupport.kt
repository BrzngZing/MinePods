/*
    LibrePods - AirPods liberated from Apple's ecosystem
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

package me.kavishdevar.librepods.utils

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import java.util.Locale

/**
 * Heuristic used to warn Xiaomi/HyperOS users about control contention (抢控) before
 * they enable experimental LSPosed features.
 *
 * Newer HyperOS builds integrate AirPods into the system Bluetooth stack and Fusion
 * Device Center (MiLink). When that integration is present it competes with MinePods
 * for AACP ownership and connection management; the XiaomiFix Xposed hooks exist to
 * suppress that behaviour, but conflicts can still surface while testing.
 */
object XiaomiFusionSupport {
    data class Detection(
        val isXiaomiDevice: Boolean,
        val isHyperOsOrMiui: Boolean,
        val hasFusionDeviceCenter: Boolean,
        val hasAirPodsAdapterEvidence: Boolean,
        val supportsAirPodsInFusion: Boolean
    )

    private const val AIRPODS_ADAPTER_SETTING = "AIRPODS_ADAPTER_JAR_ENABLE"
    private val FUSION_PACKAGES = listOf("com.milink.service", "com.xiaomi.mi_connect_service")

    fun detect(context: Context): Detection {
        val identity = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase(Locale.US)
        val isXiaomiDevice = identity.contains("xiaomi") ||
            identity.contains("redmi") ||
            identity.contains("poco") ||
            systemProperty("ro.mi.os.version.name").isNotEmpty() ||
            systemProperty("ro.miui.ui.version.name").isNotEmpty()

        val display = "${Build.DISPLAY} ${Build.ID} ${Build.VERSION.INCREMENTAL}".lowercase(Locale.US)
        val isHyperOsOrMiui = systemProperty("ro.mi.os.version.name").isNotEmpty() ||
            systemProperty("ro.mi.os.version.incremental").isNotEmpty() ||
            systemProperty("ro.miui.ui.version.name").isNotEmpty() ||
            systemProperty("ro.miui.ui.version.code").isNotEmpty() ||
            display.contains("hyperos") ||
            display.contains("miui")

        val packageManager = context.packageManager
        val hasFusionDeviceCenter = FUSION_PACKAGES.any { packageName ->
            isPackageInstalled(packageManager, packageName)
        }

        val adapterSetting = runCatching {
            Settings.Secure.getString(context.contentResolver, AIRPODS_ADAPTER_SETTING)
        }.getOrNull()
        val adapterSettingEnabled = adapterSetting?.trim()?.let {
            it == "1" || it.equals("true", ignoreCase = true)
        } == true
        val hasAirPodsAdapterEvidence = adapterSetting != null ||
            adapterSettingEnabled ||
            xiaomiBluetoothHasAirPodsFiles(packageManager)

        // HyperOS 3 (Android 16) and newer ship the system AirPods integration even
        // if the secure flag has not been written yet on a fresh install.
        val recentHyperOsBuild = Build.VERSION.SDK_INT >= 36

        val supportsAirPodsInFusion = isXiaomiDevice &&
            isHyperOsOrMiui &&
            hasFusionDeviceCenter &&
            (hasAirPodsAdapterEvidence || recentHyperOsBuild)

        return Detection(
            isXiaomiDevice = isXiaomiDevice,
            isHyperOsOrMiui = isHyperOsOrMiui,
            hasFusionDeviceCenter = hasFusionDeviceCenter,
            hasAirPodsAdapterEvidence = hasAirPodsAdapterEvidence,
            supportsAirPodsInFusion = supportsAirPodsInFusion
        )
    }

    private fun isPackageInstalled(packageManager: PackageManager, packageName: String): Boolean {
        return runCatching {
            packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }

    private fun xiaomiBluetoothHasAirPodsFiles(packageManager: PackageManager): Boolean {
        return runCatching {
            val info = packageManager.getPackageInfo("com.xiaomi.bluetooth", 0).applicationInfo
                ?: return@runCatching false
            val paths = buildList {
                info.sourceDir?.let(::add)
                info.splitSourceDirs?.let(::addAll)
                info.splitPublicSourceDirs?.let(::addAll)
            }
            paths.any { path -> path.lowercase(Locale.US).contains("airpod") }
        }.getOrDefault(false)
    }

    private fun systemProperty(name: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val getter = clazz.getMethod("get", String::class.java, String::class.java)
            (getter.invoke(null, name, "") as? String).orEmpty().trim()
        }.getOrDefault("")
    }
}
