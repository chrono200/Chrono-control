package com.chronodisrup.omniremote

enum class IrProtocol(val label: String, val carrierHz: Int) {
    NEC("NEC 32-bit", 38000), SAMSUNG("Samsung 32-bit", 38000),
    SONY_SIRC12("Sony SIRC 12-bit", 40000), SONY_SIRC15("Sony SIRC 15-bit", 40000),
    SONY_SIRC20("Sony SIRC 20-bit", 40000), RC5("Philips RC-5", 36000)
}
data class EncodedIr(val protocol: IrProtocol, val carrierHz: Int, val timingsMicros: IntArray)

object IrProtocolEngine {
    fun encode(protocol: IrProtocol, address: Long, command: Long): EncodedIr {
        val pattern = when (protocol) {
            IrProtocol.NEC -> nec(address, command, false)
            IrProtocol.SAMSUNG -> nec(address, command, true)
            IrProtocol.SONY_SIRC12 -> sony(address, command, 12)
            IrProtocol.SONY_SIRC15 -> sony(address, command, 15)
            IrProtocol.SONY_SIRC20 -> sony(address, command, 20)
            IrProtocol.RC5 -> rc5(address, command)
        }
        require(pattern.sum() < 2_000_000) { "Encoded frame exceeds Android's two-second limit." }
        return EncodedIr(protocol, protocol.carrierHz, pattern)
    }

    private fun nec(address: Long, command: Long, samsung: Boolean): IntArray {
        val maxAddress = if (samsung) 0xFFFFL else 0xFFL
        require(address in 0L..maxAddress && command in 0L..0xFFL) { "Address/command out of range for selected protocol." }
        val out = mutableListOf(if (samsung) 4500 else 9000, 4500)
        val bytes = if (samsung)
            listOf(address and 255, (address shr 8) and 255, command, command.inv() and 255)
        else listOf(address, address.inv() and 255, command, command.inv() and 255)
        bytes.forEach { byte ->
            for (i in 0 until 8) {
                out += 560
                out += if (((byte shr i) and 1L) == 1L) 1690 else 560
            }
        }
        out += 560
        return out.toIntArray()
    }

    private fun sony(address: Long, command: Long, bits: Int): IntArray {
        val addressBits = bits - 7
        require(address in 0L until (1L shl addressBits) && command in 0L..127L) {
            "SIRC$bits needs a $addressBits-bit address and 7-bit command."
        }
        val out = mutableListOf(2400, 600)
        val value = (address shl 7) or command
        for (i in 0 until bits) {
            out += if (((value shr i) and 1L) == 1L) 1200 else 600
            out += 600
        }
        return out.toIntArray()
    }

    private fun rc5(address: Long, command: Long): IntArray {
        require(address in 0L..31L && command in 0L..63L) { "RC-5 address must be 0–31 and command 0–63." }
        // Start/field bits are 1/1 (standard command range), toggle defaults to 0.
        val bits = (1 shl 13) or (1 shl 12) or (address.toInt() shl 6) or command.toInt()
        val out = mutableListOf<Int>()
        var previous = -1
        for (i in 13 downTo 0) {
            val bit = (bits shr i) and 1
            val halves = if (bit == 1) intArrayOf(0, 1) else intArrayOf(1, 0)
            for (level in halves) {
                if (level == previous) out[out.lastIndex] = out.last() + 889 else out += 889
                previous = level
            }
        }
        return out.toIntArray()
    }
}

data class DeviceFamily(val category: String, val protocol: IrProtocol, val note: String)
object DeviceCatalog {
    val families = listOf(
        DeviceFamily("Television", IrProtocol.NEC, "NEC framing; exact model address and commands vary."),
        DeviceFamily("Television", IrProtocol.SAMSUNG, "Samsung-style 32-bit framing; confirm exact model code set."),
        DeviceFamily("Television", IrProtocol.SONY_SIRC12, "Sony SIRC 12-bit legacy format."),
        DeviceFamily("Television", IrProtocol.SONY_SIRC15, "Sony SIRC 15-bit format."),
        DeviceFamily("Television", IrProtocol.SONY_SIRC20, "Sony SIRC 20-bit format."),
        DeviceFamily("Audio / receiver", IrProtocol.NEC, "Some receivers use NEC; exact commands are model-specific."),
        DeviceFamily("Projector", IrProtocol.NEC, "Protocol and commands depend on make/model."),
        DeviceFamily("Set-top box", IrProtocol.NEC, "Provider and model addresses vary."),
        DeviceFamily("Legacy media", IrProtocol.RC5, "RC-5 encoder uses toggle bit 0; some devices require alternating toggle state.")
    )
}
