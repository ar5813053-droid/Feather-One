package com.feathertech.featherone.performance

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.sqrt

object BenchmarkRunner {

    /**
     * Bounded offline micro-benchmarks. Not a device ranking score.
     */
    suspend fun run(
        context: Context,
        scope: CoroutineScope,
        onProgress: (String, Int) -> Unit
    ): BenchmarkResult = withContext(Dispatchers.Default) {
        val started = System.currentTimeMillis()
        var cancelled = false
        var cpuMs = 0L
        var cpuOps = 0L
        var memMs = 0L
        var memBytes = 0L
        var writeMs = 0L
        var readMs = 0L
        var storageBytes = 0L

        try {
            onProgress("CPU", 10)
            scope.ensureActive()
            val cpuStart = System.nanoTime()
            var acc = 0.0
            val ops = 250_000
            for (i in 1..ops) {
                if (!scope.isActive) { cancelled = true; break }
                acc += sqrt(i.toDouble()) * 0.000001
                if (i % 50_000 == 0) onProgress("CPU", 10 + (i * 20 / ops))
            }
            cpuOps = ops.toLong()
            cpuMs = (System.nanoTime() - cpuStart) / 1_000_000
            // prevent dead-code elimination
            if (acc < 0) cpuOps = 0

            if (!cancelled && scope.isActive) {
                onProgress("Memory", 40)
                val memStart = System.nanoTime()
                val chunks = Array(32) { ByteArray(256 * 1024) } // ~8 MB
                chunks.forEachIndexed { idx, arr ->
                    if (!scope.isActive) { cancelled = true; return@forEachIndexed }
                    arr[0] = idx.toByte()
                    arr[arr.lastIndex] = (idx + 1).toByte()
                }
                memBytes = chunks.sumOf { it.size.toLong() }
                memMs = (System.nanoTime() - memStart) / 1_000_000
                chunks.forEach { it.fill(0) }
            }

            if (!cancelled && scope.isActive) {
                onProgress("Storage", 70)
                val dir = context.cacheDir
                val file = File(dir, "feather_bench_${UUID.randomUUID()}.tmp")
                try {
                    val payload = ByteArray(512 * 1024) { (it % 251).toByte() } // 512 KB
                    storageBytes = payload.size.toLong()
                    val w0 = System.nanoTime()
                    file.writeBytes(payload)
                    writeMs = (System.nanoTime() - w0) / 1_000_000
                    scope.ensureActive()
                    val r0 = System.nanoTime()
                    val read = file.readBytes()
                    readMs = (System.nanoTime() - r0) / 1_000_000
                    if (read.size != payload.size) storageBytes = read.size.toLong()
                } finally {
                    try { file.delete() } catch (_: Exception) {}
                }
            }
            onProgress("Done", 100)
        } catch (_: kotlinx.coroutines.CancellationException) {
            cancelled = true
        }

        BenchmarkResult(
            id = UUID.randomUUID().toString().take(8),
            timestampMs = started,
            cpuOpsMs = cpuMs,
            cpuOpsCount = cpuOps,
            memAllocMs = memMs,
            memBytes = memBytes,
            storageWriteMs = writeMs,
            storageReadMs = readMs,
            storageBytes = storageBytes,
            cancelled = cancelled,
            notes = "Micro-benchmark only — not a ranking or absolute performance score"
        )
    }
}
