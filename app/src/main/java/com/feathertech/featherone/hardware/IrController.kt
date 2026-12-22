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
                    ir.carrierFrequencyRanges?.map { it.minFrequency to it.maxFrequency } ?: emptyList()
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
     * Transmit a simple pattern. Pattern is alternating on/off durations in microseconds.
     * Returns error message or null on success.
     */
    fun transmit(context: Context, carrierHz: Int, patternUs: IntArray): String? {
        return try {
            val ir = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
                ?: return "IR service unavailable"
            if (!ir.hasIrEmitter()) return "No IR emitter"
            if (patternUs.isEmpty() || patternUs.any { it <= 0 }) return "Invalid pattern"
            val ranges = ir.carrierFrequencyRanges
            val ok = ranges?.any { carrierHz in it.minFrequency..it.maxFrequency } == true
            if (!ok && !ranges.isNullOrEmpty()) {
                return "Carrier $carrierHz Hz not in supported ranges"
            }
            ir.transmit(carrierHz, patternUs)
            null
        } catch (e: Exception) {
            e.message ?: "Transmit failed"
        }
    }

    /** Minimal NEC-like power toggle pattern at 38 kHz for demo of transmit path only. */
    fun sampleNecPowerPattern(): IntArray {
        // Lead + some bits — illustrative, not a guaranteed universal remote code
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
