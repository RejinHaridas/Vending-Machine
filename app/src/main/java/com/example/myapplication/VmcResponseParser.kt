package com.example.myapplication

sealed class VmcResponse {
    data class Ack(val equipmentNo: Byte, val ackCode: Byte) : VmcResponse()
    data class UnloadResult(val equipmentNo: Byte, val ackCode: Byte) : VmcResponse()
    data class TemperatureReading(
        val equipmentNo: Byte,
        val temperature1: Byte,
        val temperature2: Byte,
        val humidity: Byte
    ) : VmcResponse()
    data class DoorStatus(val equipmentNo: Byte, val isOpen: Boolean) : VmcResponse()
    object InvalidPacket : VmcResponse()

    companion object {
        const val ACK_RECEIVED: Byte = 0x00
        const val ACK_UNLOAD_COMPLETED: Byte = 0x02
        const val ACK_UNLOAD_FAILED: Byte = 0x03
        const val ACK_UNLOAD_MOTOR_FAILED: Byte = 0x05
        const val ACK_UNLOADING_IN_PROGRESS: Byte = 0x07
    }
}

object VmcResponseParser {
    private const val HEADER: Byte = 0xEF.toByte()
    private const val TAIL: Byte = 0xFE.toByte()
    private const val FEEDBACK_PACKAGE_ID: Byte = 0x07

    fun parse(bytes: ByteArray): VmcResponse {
        // Minimum valid packet: header + packageId + dataLength + cmdCode + checksum + tail = 6 bytes
        if (bytes.size < 6) return VmcResponse.InvalidPacket
        if (bytes[0] != HEADER || bytes.last() != TAIL) return VmcResponse.InvalidPacket
        if (bytes[1] != FEEDBACK_PACKAGE_ID) return VmcResponse.InvalidPacket

        val dataLength = bytes[2].toInt() and 0xFF
        val commandCode = bytes[3]
        val checksum = bytes[bytes.size - 2]

        // Verify checksum: sum from packageId through last param byte
        val checksumRange = bytes.sliceArray(1 until bytes.size - 2)
        if (!verifyChecksum(checksumRange, checksum)) return VmcResponse.InvalidPacket

        return when (commandCode) {
            0x02.toByte() -> { // unload response
                val equipmentNo = bytes[4]
                val ackCode = bytes[5]
                VmcResponse.UnloadResult(equipmentNo, ackCode)
            }
            0x04.toByte() -> { // temperature response
                val equipmentNo = bytes[4]
                val temp1 = bytes[5]
                val temp2 = bytes[6]
                val humidity = bytes[7]
                VmcResponse.TemperatureReading(equipmentNo, temp1, temp2, humidity)
            }
            0x06.toByte() -> { // door status
                val equipmentNo = bytes[4]
                val status = bytes[5]
                VmcResponse.DoorStatus(equipmentNo, isOpen = status == 0x01.toByte())
            }
            else -> {
                val equipmentNo = bytes[4]
                val ackCode = bytes[5]
                VmcResponse.Ack(equipmentNo, ackCode)
            }
        }
    }

    private fun verifyChecksum(bytes: ByteArray, expected: Byte): Boolean {
        var sum = 0
        for (b in bytes) sum += (b.toInt() and 0xFF)
        return (sum and 0xFF).toByte() == expected
    }
}