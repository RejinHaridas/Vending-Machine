package com.example.myapplication

object VmcProtocol {
    private const val HEADER: Byte = 0xEF.toByte()
    private const val TAIL: Byte = 0xFE.toByte()
    private const val CMD_PACKAGE_ID: Byte = 0x01
    const val CMD_TRY_COMMUNICATE: Byte = 0x01
    const val CMD_UNLOAD: Byte = 0x02
    const val CMD_TEST_MOTOR: Byte = 0x03
    const val CMD_READ_TEMPERATURE: Byte = 0x04
    const val CMD_RELAY_CONTROL: Byte = 0x0D

    const val CMD_DISPENSE: Byte = 0x10
    // Builds a "try communicate" command — the simplest possible packet,
    // good for testing your builder logic first
    fun buildTryCommunicate(motorNo: Byte): ByteArray {
        val payload = byteArrayOf(CMD_TRY_COMMUNICATE, motorNo)
        return buildPacket(payload)
    }

    // Builds the full "unload" (vend) command
    fun buildUnloadCommand(
        motorNo: Byte,
        equipmentNo: Byte,
        unloadType: Byte,
        unloadTime: Byte,
        timeOut: Byte,
        pickupType: Byte,
        pickupOvertime: Byte
    ): ByteArray {
        val payload = byteArrayOf(
            CMD_UNLOAD, motorNo, equipmentNo, unloadType,
            unloadTime, timeOut, pickupType, pickupOvertime
        )
        return buildPacket(payload)
    }

    // Builds the dispense frame: motor number, slot number, quantity
    fun buildDispenseCommand(motorNo: Byte, slotNo: Byte, quantity: Byte): ByteArray {
        val payload = byteArrayOf(CMD_DISPENSE, motorNo, slotNo, quantity)
        return buildPacket(payload)
    }
    // Shared logic: wraps any command+params into a full framed packet
    private fun buildPacket(payload: ByteArray): ByteArray {
        val dataLength = payload.size.toByte()
        val checksumInput = byteArrayOf(CMD_PACKAGE_ID, dataLength) + payload
        val checksum = calculateChecksum(checksumInput)
        return byteArrayOf(HEADER, CMD_PACKAGE_ID, dataLength) + payload + byteArrayOf(checksum, TAIL)
    }

    // "Checksum is sum of bytes from package identifier to checksum, ignore carry more than 1 byte"
    private fun calculateChecksum(bytes: ByteArray): Byte {
        var sum = 0
        for (b in bytes) sum += (b.toInt() and 0xFF)
        return (sum and 0xFF).toByte()
    }

    // Handy for debugging — prints a byte array as readable hex
    fun toHexString(bytes: ByteArray): String =
        bytes.joinToString(" ") { String.format("%02X", it) }
}