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

import android.content.SharedPreferences

/**
 * A single case battery observation.
 */
data class CaseBatteryReading(
    val level: Int,
    val status: Int,
    val updatedAt: Long
)

/**
 * Keeps the last valid charging-case battery reading per device.
 *
 * The AirPods case stops reporting its battery as soon as the buds are taken out of
 * it, and the AACP packet then reports the case as disconnected. Instead of letting
 * that overwrite the UI with 0%, we remember the last real reading and replay it
 * until the case reports a new one.
 */
class CaseBatteryStore(private val prefs: SharedPreferences?) {

    private val memory = mutableMapOf<String, CaseBatteryReading>()

    fun observe(address: String?, level: Int, status: Int) {
        val key = key(address)
        val reading = CaseBatteryReading(
            level = level,
            status = status,
            updatedAt = System.currentTimeMillis()
        )
        memory[key] = reading

        val editor = prefs?.edit() ?: return
        editor.putInt(LEVEL_PREFIX + key, reading.level)
        editor.putInt(STATUS_PREFIX + key, reading.status)
        editor.putLong(TIME_PREFIX + key, reading.updatedAt)
        editor.apply()
    }

    fun last(address: String?): CaseBatteryReading? {
        val key = key(address)
        memory[key]?.let { return it }

        val p = prefs ?: return null
        val level = p.getInt(LEVEL_PREFIX + key, INVALID_LEVEL)
        if (level !in 0..100) return null

        val reading = CaseBatteryReading(
            level = level,
            status = p.getInt(STATUS_PREFIX + key, BatteryStatus.NOT_CHARGING),
            updatedAt = p.getLong(TIME_PREFIX + key, 0L)
        )
        memory[key] = reading
        return reading
    }

    private fun key(address: String?): String =
        address?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: DEFAULT_KEY

    companion object {
        private const val DEFAULT_KEY = "default"
        private const val INVALID_LEVEL = -1
        private const val LEVEL_PREFIX = "case_battery_level_"
        private const val STATUS_PREFIX = "case_battery_status_"
        private const val TIME_PREFIX = "case_battery_updated_at_"
    }
}

/**
 * A case reading is only trustworthy when the case actually reported a level and is not
 * marked as disconnected. A 0% reading is only accepted while charging, because a
 * disconnected case is also reported as 0%.
 */
fun isValidCaseBattery(level: Int?, status: Int): Boolean {
    if (level == null || level !in 0..100) return false
    if (status == BatteryStatus.DISCONNECTED) return false
    return level != 0 || status == BatteryStatus.CHARGING
}
