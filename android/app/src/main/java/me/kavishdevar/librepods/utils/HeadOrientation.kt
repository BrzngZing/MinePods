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

package me.kavishdevar.librepods.utils

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

data class Orientation(val pitch: Float = 0f, val yaw: Float = 0f)
data class Acceleration(val vertical: Float = 0f, val horizontal: Float = 0f)
data class HeadPose(
    val rx: Float,
    val ry: Float,
    val rz: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val discontinuityCounter: Int = 0
)

/**
 * Raw counters for the head tracking channel, used by the head tracking screen to tell
 * "no packets at all" apart from "packets arrive but this firmware format is unknown".
 *
 * The packet-size histogram and the first few rejected frames are what make a remote
 * protocol report actionable: they show whether the accessory only answers with short
 * ACK frames (the stream was never started) or actually streams motion frames that the
 * decoder does not understand yet.
 */
data class HeadTrackingDiagnostics(
    val rawPacketCount: Long = 0L,
    val parsedPacketCount: Long = 0L,
    val metadataPacketCount: Long = 0L,
    val ackPacketCount: Long = 0L,
    val lastDescriptor: Int = 0,
    val lastPacketSize: Int = 0,
    val packetSizes: Map<Int, Int> = emptyMap(),
    val lastRejectedPreview: String = "",
    val rejectedFrames: List<String> = emptyList(),
    /** Full hex of the first rejected frame whose size could be a motion report. */
    val motionFrameHex: String = "",
    val discoveredMotionService: Int = -1,
    val advertisedServices: List<Int> = emptyList(),
    val lastAckService: Int = -1,
)

/**
 * Decodes the motion reports the AirPods stream on AAP opcode 0x17.
 *
 * Two different formats appear on that opcode:
 *  - SensorDataWX (descriptor 0x00100000), protobuf encoded. The report is 80/81 bytes and the
 *    payload offset moves with the varint size, so it is located relative to the protobuf fields.
 *  - Apple RemoteHID (descriptor 0x00000800), used by AirPods 3 and some other models. It carries
 *    sub-packets with 32-bit headers; the fused motion device sends 58-byte HID input reports that
 *    expose the same motion block.
 *
 * Firmware is free to assign a different RTBuddy service ID to `devmotion6` (AirPods Max 2 uses 6,
 * some AirPods Pro 3 units use 16, older ones 14). The accessory advertises the real ID in its
 * metadata frames (SensorDataWX `descriptor` field 5, `service` field 1), so this object records it
 * and the service sends the start request to the advertised service instead of guessing.
 */
object HeadTracking {
    private const val TAG = "HeadTracking"

    private val _orientation = MutableStateFlow(Orientation())
    val orientation = _orientation.asStateFlow()

    private val _acceleration = MutableStateFlow(Acceleration())
    val acceleration = _acceleration.asStateFlow()

    private val _packetCount = MutableStateFlow(0L)

    /** Number of valid motion reports received since the last [reset]. */
    val packetCount = _packetCount.asStateFlow()

    private val _lastPacketAt = MutableStateFlow(0L)

    /** Wall-clock time of the last valid motion report, or 0 before the first one. */
    val lastPacketAt = _lastPacketAt.asStateFlow()

    private val _diagnostics = MutableStateFlow(HeadTrackingDiagnostics())

    /** Raw counters that survive even when no report can be decoded. */
    val diagnostics = _diagnostics.asStateFlow()

    private val poseProcessor = SpatialHeadPoseProcessor()

    /**
     * Receives the root-UHID-ready pose for every decoded motion report. Set by the
     * service while it is running so poses can be streamed to the spatial head tracker.
     */
    @Volatile
    var poseListener: ((HeadPose) -> Unit)? = null

    private val calibrationSamples = mutableListOf<Triple<Int, Int, Int>>()
    private var rejectedPacketLogs = 0
    private var isCalibrated = false
    private var o1Neutral = 19000
    private var o2Neutral = 0
    private var o3Neutral = 0

    /**
     * Device ID of the fused motion sensor on the RemoteHID channel (7 on AirPods 3). Updated
     * from the DeviceConnect announcement so the start request can target the right device.
     */
    @Volatile
    var remoteHidMotionDeviceId: Int = 7
        private set

    /**
     * RTBuddy service ID that the accessory advertises as `devmotion6`, or -1 when no metadata
     * frame has been seen yet. Read by the service before every start request.
     */
    @Volatile
    var motionServiceId: Int = -1
        private set

    /** Every RTBuddy service ID advertised through a metadata descriptor frame. */
    @Volatile
    var advertisedServices: Set<Int> = emptySet()
        private set

    @Volatile
    private var lastAckService: Int = -1

    private const val CALIBRATION_SAMPLE_COUNT = 10
    private const val ORIENTATION_OFFSET = 5500

    private const val SENSOR_PAYLOAD_MIN_SIZE = 32

    // Offsets inside the SensorDataWX motion payload:
    // [20-byte header][o1][o2][o3][2 bytes][hAccel][vAccel][tail].
    private const val ORIENTATION_1_OFFSET = 20
    private const val ORIENTATION_2_OFFSET = 22
    private const val ORIENTATION_3_OFFSET = 24
    private const val ACCEL_HORIZONTAL_OFFSET = 28
    private const val ACCEL_VERTICAL_OFFSET = 30

    // Old firmware frames exposed the same block at these absolute offsets.
    private const val LEGACY_ORIENTATION_1_OFFSET = 43
    private const val LEGACY_ORIENTATION_2_OFFSET = 45
    private const val LEGACY_ORIENTATION_3_OFFSET = 47
    private const val LEGACY_ACCEL_HORIZONTAL_OFFSET = 51
    private const val LEGACY_ACCEL_VERTICAL_OFFSET = 53
    private const val LEGACY_MIN_SIZE = 70
    private const val LEGACY_MAX_SIZE = 120

    private val SENSOR_FRAME_PREFIX = byteArrayOf(
        0x04, 0x00, 0x04, 0x00, 0x17, 0x00, 0x00, 0x00, 0x10, 0x00
    )

    // RemoteHID transport on the same opcode. Layout:
    // header (4) | opcode (2) | descriptor u32 LE | body length u16 LE | body.
    private const val REMOTE_HID_DESCRIPTOR = 0x00000800
    private const val REMOTE_HID_HEADER_SIZE = 12
    private const val REMOTE_HID_BODY_HEADER_SIZE = 4
    private const val REMOTE_HID_KIND_INPUT_REPORT = 2
    private const val REMOTE_HID_KIND_DEVICE_CONNECT = 0
    private const val REMOTE_HID_MOTION_BLOCK_SIZE = 58
    private const val REMOTE_HID_DEVICE_MASK = 0x7F
    private const val REMOTE_HID_LENGTH_MASK = 0x3FF
    private const val REMOTE_HID_TIMESTAMP_BIT = 1 shl 20

    // Offsets inside the RemoteHID 58-byte motion block. Same layout as the
    // SensorDataWX payload: attitude at 20/22/24, rotation rate at 26/28/30.
    private const val REMOTE_HID_ORIENTATION_1_OFFSET = 20
    private const val REMOTE_HID_ORIENTATION_2_OFFSET = 22
    private const val REMOTE_HID_ORIENTATION_3_OFFSET = 24
    private const val REMOTE_HID_HORIZONTAL_OFFSET = 28
    private const val REMOTE_HID_VERTICAL_OFFSET = 30

    // Protobuf field numbers on the SensorDataWX channel (rtbuddy.proto).
    private const val FIELD_SENSOR_STREAM = 3
    private const val FIELD_DESCRIPTOR = 5
    private const val FIELD_COMMAND = 7
    private const val FIELD_START_ACK = 9
    private const val FIELD_COMMAND_ACK = 12

    private data class Sample(
        val o1: Int,
        val o2: Int,
        val o3: Int,
        val horizontalAccel: Int,
        val verticalAccel: Int,
    )

    private data class SensorAdvert(
        val service: Int,
        val descriptor: ByteArray,
    )

    private data class SensorFrame(
        val advertisedServices: List<Int> = emptyList(),
        val motionDescriptors: List<SensorAdvert> = emptyList(),
        val ackServices: List<Int> = emptyList(),
        val commandService: Int = -1,
        val commandPayload: ByteArray? = null,
        val streamPayload: ByteArray? = null,
    )

    private data class Varint(val value: Long, val next: Int)

    /**
     * Feeds one AACP packet to the decoder.
     *
     * @return true when the packet was a valid motion report and updated the state.
     */
    fun processPacket(packet: ByteArray): Boolean {
        val descriptor = if (packet.size >= 10) leInt32(packet, 6) else 0
        val previousDiagnostics = _diagnostics.value
        if (previousDiagnostics.parsedPacketCount == 0L) {
            // Only keep the histogram while the stream is not decoding yet: it is diagnostic
            // data for the "no data" hint, and updating it for every sample would recompose the
            // screen at the sensor rate.
            val sizes = previousDiagnostics.packetSizes.toMutableMap()
            sizes[packet.size] = (sizes[packet.size] ?: 0) + 1
            _diagnostics.value = previousDiagnostics.copy(
                rawPacketCount = previousDiagnostics.rawPacketCount + 1,
                lastDescriptor = descriptor,
                lastPacketSize = packet.size,
                packetSizes = sizes,
            )
        }

        val sensorFrame = parseSensorDataWx(packet)

        val sample = sensorFrame?.let { extractSample(it) }
            ?: parseLegacySample(packet)
            ?: parseRemoteHidSample(packet)
        if (sample == null) {
            recordRejected(packet, descriptor, sensorFrame)
            return false
        }

        _packetCount.value = _packetCount.value + 1
        _lastPacketAt.value = System.currentTimeMillis()
        _diagnostics.value = _diagnostics.value.copy(
            parsedPacketCount = _diagnostics.value.parsedPacketCount + 1,
        )

        // Publish acceleration even while the neutral pose is still being
        // calibrated: the live graph and the gesture detector only use these
        // two values and should not stay at zero for the first ten packets.
        _acceleration.value = Acceleration(
            vertical = sample.verticalAccel.toFloat(),
            horizontal = sample.horizontalAccel.toFloat(),
        )

        // Feed the spatial head-pose filter from the same decoded quaternion raw
        // components. It keeps its own startup calibration independent of the
        // orientation calibration above so the root head tracker can start as
        // soon as the user enables spatial audio.
        poseProcessor.processRawComponents(
            sample.o1,
            sample.o2,
            sample.o3,
            System.nanoTime()
        )?.pose?.let { pose -> poseListener?.invoke(pose) }

        if (!isCalibrated) {
            calibrationSamples.add(Triple(sample.o1, sample.o2, sample.o3))
            if (calibrationSamples.size >= CALIBRATION_SAMPLE_COUNT) {
                calibrate()
            }
            return true
        }

        _orientation.value = calculateOrientation(sample.o1, sample.o2, sample.o3)
        return true
    }

    /**
     * Parses only the metadata/ACK parts of a SensorDataWX frame. Called for every 0x17 packet
     * (even while the head tracking screen is closed) so an advertised `devmotion6` service is
     * known before the user opens the screen.
     */
    fun observeMetadata(packet: ByteArray) {
        val sensorFrame = parseSensorDataWx(packet) ?: return
        applyMetadata(sensorFrame)
    }

    private fun applyMetadata(sensorFrame: SensorFrame) {
        if (sensorFrame.advertisedServices.isNotEmpty()) {
            val before = advertisedServices
            advertisedServices = before + sensorFrame.advertisedServices
            if (advertisedServices != before) {
                Log.d(TAG, "Advertised RTBuddy services: ${advertisedServices.sorted()}")
            }
        }

        for (advert in sensorFrame.motionDescriptors) {
            if (motionServiceId != advert.service) {
                motionServiceId = advert.service
                Log.d(TAG, "Accessory advertises fused motion on service ${advert.service}")
            }
        }

        if (sensorFrame.ackServices.isNotEmpty()) {
            lastAckService = sensorFrame.ackServices.last()
        }

        val hasMetadata = sensorFrame.advertisedServices.isNotEmpty() ||
            sensorFrame.ackServices.isNotEmpty()
        if (hasMetadata) {
            val diag = _diagnostics.value
            _diagnostics.value = diag.copy(
                metadataPacketCount = diag.metadataPacketCount +
                    if (sensorFrame.advertisedServices.isNotEmpty()) 1 else 0,
                ackPacketCount = diag.ackPacketCount +
                    if (sensorFrame.ackServices.isNotEmpty()) 1 else 0,
                discoveredMotionService = motionServiceId,
                advertisedServices = advertisedServices.sorted(),
                lastAckService = lastAckService,
            )
        }
    }

    private fun extractSample(sensorFrame: SensorFrame): Sample? {
        // Motion data lives in Command (field 7): service (field 1) + payload (field 3).
        // Some firmware puts the stream in field 3 instead, so accept that as a fallback.
        val payload = sensorFrame.commandPayload?.takeIf { it.size >= SENSOR_PAYLOAD_MIN_SIZE }
            ?: sensorFrame.streamPayload?.takeIf { it.size >= SENSOR_PAYLOAD_MIN_SIZE }
            ?: return null
        return sampleFromPayload(payload)
    }

    private fun sampleFromPayload(payload: ByteArray): Sample = Sample(
        o1 = leInt16(payload, ORIENTATION_1_OFFSET),
        o2 = leInt16(payload, ORIENTATION_2_OFFSET),
        o3 = leInt16(payload, ORIENTATION_3_OFFSET),
        horizontalAccel = leInt16(payload, ACCEL_HORIZONTAL_OFFSET),
        verticalAccel = leInt16(payload, ACCEL_VERTICAL_OFFSET),
    )

    private fun parseLegacySample(packet: ByteArray): Sample? {
        // Legacy fixed-offset frames (AirPods Pro 2 captures). Descriptor
        // frames are much larger, so the upper bound keeps them out.
        if (packet.size !in LEGACY_MIN_SIZE..LEGACY_MAX_SIZE) return null
        if (!matchesSensorPrefix(packet)) return null
        return Sample(
            o1 = leInt16(packet, LEGACY_ORIENTATION_1_OFFSET),
            o2 = leInt16(packet, LEGACY_ORIENTATION_2_OFFSET),
            o3 = leInt16(packet, LEGACY_ORIENTATION_3_OFFSET),
            horizontalAccel = leInt16(packet, LEGACY_ACCEL_HORIZONTAL_OFFSET),
            verticalAccel = leInt16(packet, LEGACY_ACCEL_VERTICAL_OFFSET),
        )
    }

    /**
     * Decodes an Apple RemoteHID input report. DeviceConnect frames (the large HID descriptor
     * announcements) are skipped; the fused motion device streams small input reports whose
     * payload is a report type byte followed by the 58-byte motion block.
     */
    private fun parseRemoteHidSample(packet: ByteArray): Sample? {
        if (packet.size < REMOTE_HID_HEADER_SIZE + REMOTE_HID_BODY_HEADER_SIZE) return null
        if (leInt32(packet, 6) != REMOTE_HID_DESCRIPTOR) return null

        val bodyLength = leInt16(packet, 10)
        if (bodyLength < REMOTE_HID_BODY_HEADER_SIZE) return null
        val bodyEnd = REMOTE_HID_HEADER_SIZE + bodyLength
        if (bodyEnd > packet.size) return null

        var index = REMOTE_HID_HEADER_SIZE + REMOTE_HID_BODY_HEADER_SIZE
        while (index + 4 <= bodyEnd) {
            val header = leInt32(packet, index)
            val length = (header ushr 7) and REMOTE_HID_LENGTH_MASK
            if (length < 4 || index + length > bodyEnd) return null
            val kind = (header ushr 17) and 0x07
            val deviceId = header and REMOTE_HID_DEVICE_MASK

            if (kind == REMOTE_HID_KIND_INPUT_REPORT && deviceId == remoteHidMotionDeviceId) {
                val payloadStart = index + 4
                val payloadEnd = index + length
                // A report with the timestamp bit set carries a u64 after the type byte.
                val motionStart =
                    payloadStart + if (header and REMOTE_HID_TIMESTAMP_BIT != 0) 9 else 1
                if (motionStart + REMOTE_HID_MOTION_BLOCK_SIZE <= payloadEnd) {
                    return Sample(
                        o1 = leInt16(packet, motionStart + REMOTE_HID_ORIENTATION_1_OFFSET),
                        o2 = leInt16(packet, motionStart + REMOTE_HID_ORIENTATION_2_OFFSET),
                        o3 = leInt16(packet, motionStart + REMOTE_HID_ORIENTATION_3_OFFSET),
                        horizontalAccel = leInt16(packet, motionStart + REMOTE_HID_HORIZONTAL_OFFSET),
                        verticalAccel = leInt16(packet, motionStart + REMOTE_HID_VERTICAL_OFFSET),
                    )
                }
            }

            // DeviceConnect announcements carry the HID descriptor for each device; record
            // which device is the fused motion sensor so start requests can target it.
            if (kind == REMOTE_HID_KIND_DEVICE_CONNECT &&
                containsAscii(packet, index + 4, index + length, "devmotion")
            ) {
                remoteHidMotionDeviceId = deviceId
            }

            index += length
        }
        return null
    }

    /**
     * Parses a SensorDataWX frame (descriptor 0x00100000).
     *
     * The declared length occasionally counts two trailing bytes (firmware with log_type 5/7),
     * and reads can be truncated, so both the declared and the actually received length are
     * tried instead of requiring an exact match.
     */
    private fun parseSensorDataWx(packet: ByteArray): SensorFrame? {
        if (packet.size < 12) return null
        if (leInt32(packet, 6) != 0x00100000) return null
        if (!matchesSensorPrefix(packet)) return null

        val available = packet.size - 12
        val declared = leInt16(packet, 10)
        val declaredEnd = if (declared in 1..available) declared else available
        parseSensorBody(packet, 12 + declaredEnd)?.let { if (it.hasContent()) return it }
        // The "-2" form is what the apple-wireshark dissector strips when log_type has bit 0x4.
        if (declaredEnd > 2) {
            parseSensorBody(packet, 12 + declaredEnd - 2)?.let { if (it.hasContent()) return it }
        }
        return null
    }

    private fun SensorFrame.hasContent(): Boolean =
        advertisedServices.isNotEmpty() || motionDescriptors.isNotEmpty() ||
            ackServices.isNotEmpty() || commandPayload != null || streamPayload != null

    private fun parseSensorBody(packet: ByteArray, end: Int): SensorFrame? {
        val advertised = mutableListOf<Int>()
        val motionDescriptors = mutableListOf<SensorAdvert>()
        val ackServices = mutableListOf<Int>()
        var commandService = -1
        var commandPayload: ByteArray? = null
        var streamPayload: ByteArray? = null

        var index = 12
        while (index < end) {
            val tag = readVarint(packet, index, end) ?: break
            index = tag.next
            val fieldNumber = (tag.value ushr 3).toInt()
            when ((tag.value and 0x07).toInt()) {
                0 -> {
                    index = readVarint(packet, index, end)?.next ?: break
                }

                1 -> {
                    if (end - index < 8) break
                    index += 8
                }

                2 -> {
                    val length = readVarint(packet, index, end) ?: break
                    index = length.next
                    val size = length.value.toInt()
                    if (size < 0 || index + size > end) break
                    val bytes = packet.copyOfRange(index, index + size)
                    when (fieldNumber) {
                        FIELD_SENSOR_STREAM -> streamPayload = bytes
                        FIELD_DESCRIPTOR -> parseDescriptor(bytes)?.let {
                            advertised.add(it.service)
                            if (isMotionDescriptor(it.descriptor)) motionDescriptors.add(it)
                        }

                        FIELD_COMMAND -> parseCommand(bytes)?.let {
                            commandService = it.first
                            commandPayload = it.second
                        }

                        FIELD_START_ACK, FIELD_COMMAND_ACK -> parseAckService(bytes)?.let {
                            ackServices.add(it)
                        }
                    }
                    index += size
                }

                5 -> {
                    if (end - index < 4) break
                    index += 4
                }

                else -> break
            }
        }

        return SensorFrame(
            advertisedServices = advertised,
            motionDescriptors = motionDescriptors,
            ackServices = ackServices,
            commandService = commandService,
            commandPayload = commandPayload,
            streamPayload = streamPayload,
        )
    }

    /** Descriptor { service = 1; descriptor = 2; } */
    private fun parseDescriptor(data: ByteArray): SensorAdvert? {
        var service = -1
        var descriptor: ByteArray? = null
        var index = 0
        while (index < data.size) {
            val tag = readVarint(data, index, data.size) ?: break
            index = tag.next
            when ((tag.value and 0x07).toInt()) {
                0 -> {
                    val value = readVarint(data, index, data.size) ?: break
                    index = value.next
                    if ((tag.value ushr 3).toInt() == 1) service = value.value.toInt()
                }

                2 -> {
                    val length = readVarint(data, index, data.size) ?: break
                    index = length.next
                    val size = length.value.toInt()
                    if (size < 0 || index + size > data.size) break
                    if ((tag.value ushr 3).toInt() == 2) {
                        descriptor = data.copyOfRange(index, index + size)
                    }
                    index += size
                }

                else -> break
            }
        }
        if (service < 0 || descriptor == null) return null
        return SensorAdvert(service, descriptor)
    }

    /** Command { service = 1; payload = 3; } */
    private fun parseCommand(data: ByteArray): Pair<Int, ByteArray>? {
        var service = -1
        var payload: ByteArray? = null
        var index = 0
        while (index < data.size) {
            val tag = readVarint(data, index, data.size) ?: break
            index = tag.next
            when ((tag.value and 0x07).toInt()) {
                0 -> {
                    val value = readVarint(data, index, data.size) ?: break
                    index = value.next
                    if ((tag.value ushr 3).toInt() == 1) service = value.value.toInt()
                }

                2 -> {
                    val length = readVarint(data, index, data.size) ?: break
                    index = length.next
                    val size = length.value.toInt()
                    if (size < 0 || index + size > data.size) break
                    if ((tag.value ushr 3).toInt() == 3) {
                        payload = data.copyOfRange(index, index + size)
                    }
                    index += size
                }

                else -> break
            }
        }
        val body = payload ?: return null
        return service to body
    }

    /** TypeAck { service = 1; } */
    private fun parseAckService(data: ByteArray): Int? {
        var service = -1
        var index = 0
        while (index < data.size) {
            val tag = readVarint(data, index, data.size) ?: break
            index = tag.next
            when ((tag.value and 0x07).toInt()) {
                0 -> {
                    val value = readVarint(data, index, data.size) ?: break
                    index = value.next
                    if ((tag.value ushr 3).toInt() == 1) service = value.value.toInt()
                }

                else -> break
            }
        }
        return if (service >= 0) service else null
    }

    private fun isMotionDescriptor(descriptor: ByteArray): Boolean {
        if (containsAscii(descriptor, 0, descriptor.size, "devmotion") ||
            containsAscii(descriptor, 0, descriptor.size, "motion6")
        ) return true

        // Binary plists store strings as UTF-16; check both byte orders as well.
        val littleEndian = buildString(descriptor.size / 2) {
            var i = 0
            while (i + 1 < descriptor.size) {
                val code = (descriptor[i].toInt() and 0xFF) or
                    ((descriptor[i + 1].toInt() and 0xFF) shl 8)
                append(code.toChar())
                i += 2
            }
        }
        val bigEndian = buildString(descriptor.size / 2) {
            var i = 0
            while (i + 1 < descriptor.size) {
                val code = ((descriptor[i].toInt() and 0xFF) shl 8) or
                    (descriptor[i + 1].toInt() and 0xFF)
                append(code.toChar())
                i += 2
            }
        }
        return littleEndian.contains("devmotion", ignoreCase = true) ||
            bigEndian.contains("devmotion", ignoreCase = true) ||
            littleEndian.contains("motion6", ignoreCase = true) ||
            bigEndian.contains("motion6", ignoreCase = true)
    }

    private fun recordRejected(packet: ByteArray, descriptor: Int, sensorFrame: SensorFrame?) {
        val previousDiagnostics = _diagnostics.value
        val preview = if (previousDiagnostics.lastRejectedPreview.isEmpty()) {
            packet.copyOfRange(0, minOf(32, packet.size))
                .joinToString(" ") { "%02X".format(it) }
        } else {
            previousDiagnostics.lastRejectedPreview
        }

        // Keep one representative frame per size (at most four) so a bug report contains the
        // ACK, metadata and any unknown motion frame without a multi-megabyte log.
        val seenSizes = previousDiagnostics.rejectedFrames.mapNotNull {
            it.substringAfter("len=").substringBefore(":").toIntOrNull()
        }.toMutableSet()
        val rejectedFrames = previousDiagnostics.rejectedFrames.toMutableList()
        if (rejectedFrames.size < 4 && seenSizes.add(packet.size)) {
            val hex = packet.copyOfRange(0, minOf(1024, packet.size))
                .joinToString(" ") { "%02X".format(it) }
            rejectedFrames.add("len=${packet.size}: $hex")
        }

        // Keep a full dump of the first frame that could be a motion report even when the
        // four-entry budget above is already taken by ACK and metadata frames.
        val looksLikeMetadata = sensorFrame?.advertisedServices?.isNotEmpty() == true ||
            sensorFrame?.ackServices?.isNotEmpty() == true
        val motionFrameHex = if (!looksLikeMetadata &&
            previousDiagnostics.motionFrameHex.isEmpty() &&
            packet.size in 44..300
        ) {
            packet.copyOfRange(0, minOf(1024, packet.size))
                .joinToString(" ") { "%02X".format(it) }
        } else {
            previousDiagnostics.motionFrameHex
        }

        _diagnostics.value = previousDiagnostics.copy(
            lastRejectedPreview = preview,
            rejectedFrames = rejectedFrames,
            motionFrameHex = motionFrameHex,
        )

        if (rejectedPacketLogs < 5) {
            rejectedPacketLogs++
            Log.d(
                TAG,
                "Unparsed head tracking packet (${packet.size} bytes, descriptor " +
                    "0x${descriptor.toString(16)}, advertised=${sensorFrame?.advertisedServices}): $preview"
            )
        }
    }

    private fun containsAscii(data: ByteArray, start: Int, end: Int, text: String): Boolean {
        val needle = text.toByteArray(Charsets.US_ASCII)
        if (end - start < needle.size) return false
        outer@ for (i in start..end - needle.size) {
            for (j in needle.indices) {
                if (data[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }

    private fun matchesSensorPrefix(packet: ByteArray): Boolean {
        if (packet.size < SENSOR_FRAME_PREFIX.size) return false
        for (i in SENSOR_FRAME_PREFIX.indices) {
            if (packet[i] != SENSOR_FRAME_PREFIX[i]) return false
        }
        return true
    }

    private fun readVarint(data: ByteArray, start: Int, end: Int): Varint? {
        var value = 0L
        var shift = 0
        var index = start
        while (index < end && shift < 64) {
            val byte = data[index++].toInt() and 0xFF
            value = value or ((byte and 0x7F).toLong() shl shift)
            if (byte and 0x80 == 0) return Varint(value, index)
            shift += 7
        }
        return null
    }

    private fun calibrate() {
        if (calibrationSamples.size < 3) return

        // Add offset during calibration
        o1Neutral = calibrationSamples.map { it.first + ORIENTATION_OFFSET }.average().roundToInt()
        o2Neutral = calibrationSamples.map { it.second + ORIENTATION_OFFSET }.average().roundToInt()
        o3Neutral = calibrationSamples.map { it.third + ORIENTATION_OFFSET }.average().roundToInt()

        isCalibrated = true
    }

    @Suppress("UnusedVariable")
    private fun calculateOrientation(o1: Int, o2: Int, o3: Int): Orientation {
        if (!isCalibrated) return Orientation()

        val o1Norm = (o1 + ORIENTATION_OFFSET) - o1Neutral
        val o2Norm = (o2 + ORIENTATION_OFFSET) - o2Neutral
        val o3Norm = (o3 + ORIENTATION_OFFSET) - o3Neutral

        val pitch = (o2Norm + o3Norm) / 2f / 32000f * 180f
        val yaw = (o2Norm - o3Norm) / 2f / 32000f * 180f

        return Orientation(pitch, yaw)
    }

    private fun leInt16(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or (data[offset + 1].toInt() shl 8)

    private fun leInt32(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)

    fun reset() {
        poseProcessor.reset()
        calibrationSamples.clear()
        rejectedPacketLogs = 0
        isCalibrated = false
        _orientation.value = Orientation()
        _acceleration.value = Acceleration()
        _packetCount.value = 0L
        _lastPacketAt.value = 0L
        _diagnostics.value = HeadTrackingDiagnostics(
            discoveredMotionService = motionServiceId,
            advertisedServices = advertisedServices.sorted(),
        )
    }

    /** Clears the service IDs learned from one accessory connection. */
    fun resetDiscovery() {
        motionServiceId = -1
        advertisedServices = emptySet()
        lastAckService = -1
        remoteHidMotionDeviceId = 7
        val diag = _diagnostics.value
        _diagnostics.value = diag.copy(
            discoveredMotionService = -1,
            advertisedServices = emptyList(),
            lastAckService = -1,
        )
    }
}
