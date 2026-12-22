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
                IrInfo(true, readRanges(ir))
            }
        } catch (_: Exception) {
            IrInfo(false)
        }
    }

    private fun readRanges(ir: ConsumerIrManager): List<Pair<Int, Int>> {
        return try {
            // Use reflection so compile succeeds across AGP/SDK combinations
            val method = ConsumerIrManager::class.java.getMethod("getCarrierFrequencyRanges")
            val result = method.invoke(ir) ?: return emptyList()
            val arr = result as Array<*>
            arr.mapNotNull { item ->
                if (item == null) return@mapNotNull null
                val min = item.javaClass.getMethod("getMinFrequency").invoke(item) as Int
                val max = item.javaClass.getMethod("getMaxFrequency").invoke(item) as Int
                min to max
            }
        } catch (_: Exception) {
            emptyList()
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
            val ranges = readRanges(ir)
            if (ranges.isNotEmpty()) {
                val ok = ranges.any { (min, max) -> carrierHz in min..max }
                if (!ok) return "Carrier $carrierHz Hz not in supported ranges"
            }
            ir.transmit(carrierHz, patternUs)
            null
        } catch (e: SecurityException) {
            "TRANSMIT_IR permission missing or denied"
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
