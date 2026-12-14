package com.chronodisrup.omniremote

import android.content.Context
import android.hardware.ConsumerIrManager

data class IrHardwareStatus(val available: Boolean, val frequencies: List<Pair<Int, Int>>)

class InfraredController(context: Context) {
    private val manager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    fun status(): IrHardwareStatus {
        if (manager == null || !manager.hasIrEmitter()) return IrHardwareStatus(false, emptyList())
        return IrHardwareStatus(true, manager.carrierFrequencies?.map { it.minFrequency to it.maxFrequency } ?: emptyList())
    }
    fun transmit(carrierHz: Int, timingsMicros: IntArray): Result<Unit> = runCatching {
        require(manager?.hasIrEmitter() == true) { "This phone does not expose a built-in IR transmitter." }
        require(carrierHz in 20_000..60_000) { "Carrier frequency must be between 20 kHz and 60 kHz." }
        require(timingsMicros.isNotEmpty() && timingsMicros.size <= 2000) { "IR timing sequence is empty or too large." }
        require(timingsMicros.all { it in 1..100_000 }) { "IR timings must be positive and within the supported limit." }
        val supported = manager.carrierFrequencies?.any { carrierHz in it.minFrequency..it.maxFrequency } ?: false
        require(supported) { "Carrier frequency is not supported by this phone." }
        manager.transmit(carrierHz, timingsMicros)
    }
}
