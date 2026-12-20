package com.neelkanth.vfd

object ModbusRtu {
    fun crc16(data: ByteArray): Int {
        var crc = 0xFFFF
        for (b in data) {
            crc = crc xor (b.toInt() and 0xFF)
            repeat(8) {
                crc = if ((crc and 1) != 0) (crc ushr 1) xor 0xA001 else crc ushr 1
            }
        }
        return crc and 0xFFFF
    }

    fun readHoldingRegisters(slave: Int, address: Int, quantity: Int): ByteArray {
        require(slave in 1..247 && address in 0..65535 && quantity in 1..125)
        return frame(byteArrayOf(
            slave.toByte(), 0x03,
            (address ushr 8).toByte(), address.toByte(),
            (quantity ushr 8).toByte(), quantity.toByte()
        ))
    }

    fun writeSingleRegister(slave: Int, address: Int, value: Int): ByteArray {
        require(slave in 1..247 && address in 0..65535 && value in 0..65535)
        return frame(byteArrayOf(
            slave.toByte(), 0x06,
            (address ushr 8).toByte(), address.toByte(),
            (value ushr 8).toByte(), value.toByte()
        ))
    }

    private fun frame(payload: ByteArray): ByteArray {
        val crc = crc16(payload)
        return payload + byteArrayOf((crc and 0xFF).toByte(), (crc ushr 8).toByte())
    }

    fun hex(bytes: ByteArray): String = bytes.joinToString(" ") { "%02X".format(it) }
}
