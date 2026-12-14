package com.chronodisrup.omniremote

enum class IrProtocol(val label: String, val carrierHz: Int) {
    NEC("NEC / extended NEC", 38000), SAMSUNG("Samsung 32-bit", 38000),
    SONY_SIRC12("Sony SIRC 12-bit", 40000), SONY_SIRC15("Sony SIRC 15-bit", 40000),
    SONY_SIRC20("Sony SIRC 20-bit", 40000), RC5("Philips RC-5", 36000), RC6("Philips RC-6 mode 0", 36000)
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
            IrProtocol.RC5 -> biphase(address, command, 5, 6, 889, false)
            IrProtocol.RC6 -> biphase(address, command, 8, 8, 444, true)
        }
        require(pattern.sum() < 2_000_000) { "Encoded frame exceeds Android's two-second limit." }
        return EncodedIr(protocol, protocol.carrierHz, pattern)
    }
    private fun nec(address: Long, command: Long, samsung: Boolean): IntArray {
        require(address in 0..if (samsung) 0xFFFF else 0xFF && command in 0..0xFF) { "Address/command out of range." }
        val out = mutableListOf(if (samsung) 4500 else 9000, if (samsung) 4500 else 4500)
        val bytes = if (samsung) listOf(address and 255, (address shr 8) and 255, command, command.inv() and 255)
            else listOf(address, address.inv() and 255, command, command.inv() and 255)
        bytes.forEach { byte -> for (i in 0 until 8) { out += 560; out += if (((byte shr i) and 1L) == 1L) 1690 else 560 } }
        out += 560
        return out.toIntArray()
    }
    private fun sony(address: Long, command: Long, bits: Int): IntArray {
        val addrBits = bits - 7
        require(address in 0 until (1L shl addrBits) && command in 0..127) { "SIRC$bits needs a $addrBits-bit address and 7-bit command." }
        val out = mutableListOf(2400, 600)
        val value = (address shl 7) or command
        for (i in 0 until bits) { out += if (((value shr i) and 1L) == 1L) 1200 else 600; out += 600 }
        return out.toIntArray()
    }
    private fun biphase(address: Long, command: Long, addressBits: Int, commandBits: Int, half: Int, rc6: Boolean): IntArray {
        require(address in 0 until (1L shl addressBits) && command in 0 until (1L shl commandBits)) { "Address or command out of range." }
        val value = (address shl commandBits) or command
        val bits = addressBits + commandBits
        val out = mutableListOf<Int>()
        if (rc6) { out += 2666; out += 889 } else { repeat(2) { out += half; out += half } }
        var last = -1
        for (i in bits - 1 downTo 0) {
            val bit = if (((value shr i) and 1L) == 1L) 1 else 0
            val pair = if (bit == 1) intArrayOf(0, 1) else intArrayOf(1, 0)
            for (level in pair) { if (level == last) out[out.lastIndex] = out.last() + half else out += half; last = level }
        }
        return out.toIntArray()
    }
}
data class DeviceFamily(val category: String, val protocol: IrProtocol, val note: String)
object DeviceCatalog {
    val families = listOf(
        DeviceFamily("Television", IrProtocol.NEC, "Common protocol family; exact model address and commands vary."),
        DeviceFamily("Television", IrProtocol.SAMSUNG, "Samsung-style 32-bit framing; confirm the model code set."),
        DeviceFamily("Television", IrProtocol.SONY_SIRC12, "Sony SIRC 12-bit legacy format."),
        DeviceFamily("Television", IrProtocol.SONY_SIRC15, "Sony SIRC 15-bit format."),
        DeviceFamily("Television", IrProtocol.SONY_SIRC20, "Sony SIRC 20-bit format."),
        DeviceFamily("Audio / receiver", IrProtocol.NEC, "Some receivers use NEC; exact code set is model-specific."),
        DeviceFamily("Air conditioner", IrProtocol.NEC, "AC units usually need long stateful frames; this generic encoder is not an AC profile."),
        DeviceFamily("Projector", IrProtocol.NEC, "Protocol and commands depend on make/model."),
        DeviceFamily("Set-top box", IrProtocol.NEC, "Common framing; provider and model addresses vary."),
        DeviceFamily("Legacy media", IrProtocol.RC5, "Philips RC-5; toggle-bit handling is not included."),
        DeviceFamily("Legacy media", IrProtocol.RC6, "Philips RC-6 mode 0 only.")
    )
}
