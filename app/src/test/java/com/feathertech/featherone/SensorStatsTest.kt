package com.feathertech.featherone

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/** Lightweight stats helper tests (mirrors Sensor Lab axis stats). */
class SensorStatsTest {

    private class AxisStats {
        var min = Float.POSITIVE_INFINITY
        var max = Float.NEGATIVE_INFINITY
        var sum = 0.0
        var count = 0
        fun add(v: Float) {
            min = min(min, v)
            max = max(max, v)
            sum += v
            count++
        }
        fun avg(): Float = if (count == 0) 0f else (sum / count).toFloat()
        fun reset() {
            min = Float.POSITIVE_INFINITY
            max = Float.NEGATIVE_INFINITY
            sum = 0.0
            count = 0
        }
    }

    @Test
    fun minMaxAvg() {
        val s = AxisStats()
        listOf(1f, 3f, 5f, -1f).forEach { s.add(it) }
        assertEquals(-1f, s.min)
        assertEquals(5f, s.max)
        assertEquals(2f, s.avg(), 0.001f)
        assertEquals(4, s.count)
    }

    @Test
    fun resetClears() {
        val s = AxisStats()
        s.add(10f)
        s.reset()
        assertEquals(0, s.count)
        assertTrue(s.min.isInfinite())
    }

    @Test
    fun boundedBuffer() {
        val buf = mutableListOf<Float>()
        val maxPoints = 5
        repeat(10) { i ->
            buf.add(i.toFloat())
            while (buf.size > maxPoints) buf.removeAt(0)
        }
        assertEquals(5, buf.size)
        assertEquals(5f, buf.first())
        assertEquals(9f, buf.last())
    }

    @Test
    fun elapsedMsMonotonic() {
        val start = 1_000_000_000L
        val samples = listOf(start + 10_000_000, start + 25_000_000, start + 40_000_000)
        val elapsed = samples.map { (it - start) / 1_000_000L }
        assertTrue(elapsed.zipWithNext().all { (a, b) -> b >= a })
        assertEquals(40L, elapsed.last())
    }
}
