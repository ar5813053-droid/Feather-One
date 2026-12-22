package com.feathertech.featherone.hardware

import android.content.Context
import android.hardware.ConsumerIrManager

data class IrInfo(
    val available: Boolean,
    val carrierRanges: List<Pair<Int, Int>> = emptyList()
)

object IrHelper {

    fun info(context: Context): IrInfo {
        return try {
            val ir = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
            if (ir == null || !ir.hasIrEmitter()) {
                IrInfo(false)
            } else {
                val ranges = try {
                    val arr = ir.getCarrierFrequencyRanges()
                    arr?.map { r -> r.minFrequency to r.maxFrequency } ?: emptyList()
                } catch (_: Exception) {
                    emptyList()
                }
                IrInfo(true, ranges)
            }
        } catch (_: Exception) {
            IrInfo(false)
        }
    }

    /**
     * Transmit a pattern (alternating on/off durations in microseconds).
     * Returns error message or null on success.
     */
    fun transmit(context: Context, carrierHz: Int, patternUs: IntArray): String? {
        return try {
            val ir = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
                ?: return "IR service unavailable"
            if (!ir.hasIrEmitter()) return "No IR emitter"
            if (patternUs.isEmpty() || patternUs.any { it <= 0 }) return "Invalid pattern"
            val ranges = try { ir.getCarrierFrequencyRanges() } catch (_: Exception) { null }
            if (ranges != null && ranges.isNotEmpty()) {
                val ok = ranges.any { carrierHz in it.minFrequency..it.maxFrequency }
                if (!ok) return "Carrier $carrierHz Hz not in supported ranges"
            }
            ir.transmit(carrierHz, patternUs)
            null
        } catch (e: Exception) {
            e.message ?: "Transmit failed"
        }
    }

    /** Sample 38 kHz pattern to exercise the transmit path only. */
    fun sampleNecPowerPattern(): IntArray {
        return intArrayOf(
            9000, 4500,
            560, 560, 560, 560, 560, 560, 560, 560,
            560, 1690, 560, 1690, 560, 1690, 560, 1690,
            560, 560, 560, 560, 560, 560, 560, 560,
            560, 1690, 560, 1690, 560, 1690, 560, 1690,
            560
        )
    }
}
