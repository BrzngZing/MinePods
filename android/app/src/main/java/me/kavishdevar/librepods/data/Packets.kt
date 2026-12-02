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

package me.kavishdevar.librepods.data

import android.os.Parcelable
import android.util.Log
import kotlinx.parcelize.Parcelize


enum class Enums(val value: ByteArray) {
    NOISE_CANCELLATION(byteArrayOf(0x0d)),
    PREFIX(byteArrayOf(0x04, 0x00, 0x04, 0x00)),
    SETTINGS(byteArrayOf(0x09, 0x00)),
    NOISE_CANCELLATION_PREFIX(PREFIX.value + SETTINGS.value + NOISE_CANCELLATION.value),
    CONVERSATION_AWARENESS_RECEIVE_PREFIX(PREFIX.value + byteArrayOf(0x4b, 0x00, 0x02, 0x00)),
}

object BatteryComponent {
    const val LEFT = 4
    const val RIGHT = 2
    const val CASE = 8
}

object BatteryStatus {
    const val CHARGING = 1
    const val NOT_CHARGING = 2
    const val DISCONNECTED = 4
    const val OPTIMIZED_CHARGING = 5
}

@Parcelize
data class Battery(
    val component: Int,
    val level: Int,
    val status: Int,
    /** True when this value is the last known reading instead of a live one. */
    val isEstimated: Boolean = false
) : Parcelable {
    fun getComponentName(): String? {
        return when (component) {
            BatteryComponent.LEFT -> "LEFT"
            BatteryComponent.RIGHT -> "RIGHT"
            BatteryComponent.CASE -> "CASE"
            else -> null
        }
    }

    fun getStatusName(): String? {
        return when (status) {
            BatteryStatus.CHARGING -> "CHARGING"
            BatteryStatus.NOT_CHARGING -> "NOT_CHARGING"
            BatteryStatus.DISCONNECTED -> "DISCONNECTED"
            BatteryStatus.OPTIMIZED_CHARGING -> "OPTIMIZED_CHARGING"
            else -> null
        }
    }
}

enum class NoiseControlMode {
    OFF,  NOISE_CANCELLATION, TRANSPARENCY, ADAPTIVE
}

class AirPodsNotifications {
    companion object {
        const val AIRPODS_CONNECTED = "me.kavishdevar.librepods.AIRPODS_CONNECTED"
        const val AIRPODS_L2CAP_CONNECTED = "me.kavishdevar.librepods.AIRPODS_CONNECTED"
        const val AIRPODS_DATA = "me.kavishdevar.librepods.AIRPODS_DATA"
        const val EAR_DETECTION_DATA = "me.kavishdevar.librepods.EAR_DETECTION_DATA"
        const val ANC_DATA = "me.kavishdevar.librepods.ANC_DATA"
        const val BATTERY_DATA = "me.kavishdevar.librepods.BATTERY_DATA"
        const val CA_DATA = "me.kavishdevar.librepods.CA_DATA"
        const val AIRPODS_DISCONNECTED = "me.kavishdevar.librepods.AIRPODS_DISCONNECTED"
        const val AIRPODS_CONNECTION_DETECTED = "me.kavishdevar.librepods.AIRPODS_CONNECTION_DETECTED"
        const val DISCONNECT_RECEIVERS = "me.kavishdevar.librepods.DISCONNECT_RECEIVERS"
        const val EQ_DATA = "me.kavishdevar.librepods.HEADPHONE_ACCOMMODATION"
        const val AIRPODS_INFORMATION_UPDATED = "me.kavishdevar.librepods.AIRPODS_INFORMATION_UPDATED"
        const val AIRPODS_NAME_CHANGED = "me.kavishdevar.librepods.AIRPODS_NAME_CHANGED"
    }

    class EarDetection {
        private val notificationBit = 6.toByte()
        private val notificationPrefix = Enums.PREFIX.value + notificationBit

        var status: List<Byte> = listOf(0x01, 0x01)

        fun setStatus(data: ByteArray) {
            status = listOf(data[6], data[7])
        }
    }

    class ANC {
        private val notificationPrefix = Enums.NOISE_CANCELLATION_PREFIX.value

        var status: Int = 1
            private set

        fun setStatus(data: ByteArray) {
            when (data.size) {
                // if the whole packet is given
                11 -> {
                    status = data[7].toInt()
                }
                // if only the data is given
                1 -> {
                    status = data[0].toInt()
                }
                // if the value of control command is given
                4 -> {
                    status = data[0].toInt()
                }
                else -> {
                    Log.d("ANC", "Invalid ANC data size: ${data.size}")
                }
            }
        }

        val name: String =
            when (status) {
                1 -> "OFF"
                2 -> "ON"
                3 -> "TRANSPARENCY"
                4 -> "ADAPTIVE"
                else -> "UNKNOWN"
            }

    }

    class BatteryNotification {
        private var first: Battery = Battery(BatteryComponent.LEFT, 0, BatteryStatus.DISCONNECTED)
        private var second: Battery = Battery(BatteryComponent.RIGHT, 0, BatteryStatus.DISCONNECTED)
        private var case: Battery = Battery(BatteryComponent.CASE, 0, BatteryStatus.DISCONNECTED)

        private var activeAddress: String? = null
        private var caseStore: CaseBatteryStore? = null

        fun attachCaseStore(store: CaseBatteryStore) {
            caseStore = store
        }

        fun setActiveAddress(address: String?) {
            if (!address.isNullOrBlank()) activeAddress = address
        }

        fun setBatteryDirect(
            leftLevel: Int,
            leftCharging: Boolean,
            rightLevel: Int,
            rightCharging: Boolean,
            caseLevel: Int?,
            caseCharging: Boolean?,
            address: String? = null
        ) {
            setActiveAddress(address)
            first = Battery(BatteryComponent.LEFT, leftLevel, if (leftCharging) BatteryStatus.CHARGING else BatteryStatus.NOT_CHARGING)
            second = Battery(BatteryComponent.RIGHT, rightLevel, if (rightCharging) BatteryStatus.CHARGING else BatteryStatus.NOT_CHARGING)
            // Unknown case level is forwarded as null so it is not mistaken for a real 0%.
            val caseStatus = if (caseCharging == true) BatteryStatus.CHARGING else BatteryStatus.NOT_CHARGING
            applyCase(caseLevel, caseStatus)
        }

        fun setBattery(data: ByteArray, address: String? = null) {
            if (data.size != 22) {
                return
            }
            setActiveAddress(address)
            first = Battery(
                data[7].toInt() and 0xFF,
                data[9].toInt() and 0xFF,
                data[10].toInt() and 0xFF
            )
            second = Battery(
                data[12].toInt() and 0xFF,
                data[14].toInt() and 0xFF,
                data[15].toInt() and 0xFF
            )
            val caseComponent = data[17].toInt() and 0xFF
            val caseLevel = if (caseComponent == BatteryComponent.CASE) data[19].toInt() and 0xFF else null
            val caseStatus = data[20].toInt() and 0xFF
            applyCase(caseLevel, caseStatus)
        }

        fun getBattery(): List<Battery> {
            val left = if (first.component == BatteryComponent.LEFT) first else second
            val right = if (first.component == BatteryComponent.LEFT) second else first
            // If the case is not reporting, fall back to the last valid reading.
            val resolvedCase = if (case.status == BatteryStatus.DISCONNECTED) {
                lastKnownCase() ?: case
            } else {
                case
            }
            return listOf(left, right, resolvedCase)
        }

        private fun applyCase(level: Int?, status: Int) {
            if (isValidCaseBattery(level, status)) {
                val validLevel = level!!
                case = Battery(BatteryComponent.CASE, validLevel, status)
                caseStore?.observe(activeAddress, validLevel, status)
            } else {
                case = lastKnownCase() ?: Battery(BatteryComponent.CASE, 0, BatteryStatus.DISCONNECTED)
            }
        }

        private fun lastKnownCase(): Battery? {
            val reading = caseStore?.last(activeAddress) ?: return null
            return Battery(
                BatteryComponent.CASE,
                reading.level,
                BatteryStatus.NOT_CHARGING,
                isEstimated = true
            )
        }
    }

    class ConversationAwarenessNotification {
        @Suppress("PrivatePropertyName")
        private val NOTIFICATION_PREFIX = Enums.CONVERSATION_AWARENESS_RECEIVE_PREFIX.value

        var status: Byte = 0
            private set

        fun setData(data: ByteArray) {
            status = data[9]
        }
    }
}

fun isHeadTrackingData(data: ByteArray): Boolean {
    if (data.size < 12) return false

    // All AAP data packets start with this header and use opcode 0x17 for head tracking.
    if (data[0] != 0x04.toByte() || data[1] != 0x00.toByte() ||
        data[2] != 0x04.toByte() || data[3] != 0x00.toByte() ||
        data[4] != 0x17.toByte() || data[5] != 0x00.toByte()
    ) return false

    val descriptor =
        (data[6].toInt() and 0xFF) or
            ((data[7].toInt() and 0xFF) shl 8) or
            ((data[8].toInt() and 0xFF) shl 16) or
            ((data[9].toInt() and 0xFF) shl 24)

    // RemoteHID Sensor channel (AirPods 3 and others), including its DeviceConnect
    // announcements and the small motion input reports.
    if (descriptor == 0x00000800) return true

    // SensorDataWX channel: 80/81-byte protobuf motion reports.
    if (descriptor != 0x00100000) return false
    if (data.size <= 60) return false

    // The two bytes after the descriptor are the little-endian length of the protobuf body.
    // Checking that is more robust than matching 0x44/0x45 only, because the body length
    // changes with the varint size (80- and 81-byte forms, and future revisions).
    val declaredLength =
        (data[10].toInt() and 0xFF) or ((data[11].toInt() and 0xFF) shl 8)
    return declaredLength == data.size - 12
}
