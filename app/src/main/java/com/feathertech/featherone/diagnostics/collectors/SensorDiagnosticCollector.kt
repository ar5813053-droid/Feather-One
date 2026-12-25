package com.feathertech.featherone.diagnostics.collectors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.feathertech.featherone.diagnostics.DiagnosticCategory
import com.feathertech.featherone.diagnostics.DiagnosticCollector
import com.feathertech.featherone.diagnostics.DiagnosticFinding
import com.feathertech.featherone.diagnostics.DiagnosticMetric
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.diagnostics.DiagnosticThresholds
import com.feathertech.featherone.hardware.SensorHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class SensorDiagnosticCollector : DiagnosticCollector {
    override val category = DiagnosticCategory.SENSORS
    override val label = "Sensors"

    override suspend fun collect(context: Context, scope: CoroutineScope): DiagnosticFinding {
        val start = System.currentTimeMillis()
        return try {
            if (!scope.isActive) {
                return DiagnosticFinding(category, "Sensor Diagnostics", DiagnosticStatus.WARNING,
                    emptyList(), 0, "Cancelled")
            }
            val list = SensorHelper.listSensors(context)
            val metrics = mutableListOf<DiagnosticMetric>()
            metrics += DiagnosticMetric(
                "count", "Sensor count", list.size.toString(),
                if (list.isEmpty()) DiagnosticStatus.WARNING else DiagnosticStatus.PASS,
                detail = if (list.isEmpty()) "No sensors reported by SensorManager" else null
            )
            list.take(12).forEach { s ->
                metrics += DiagnosticMetric(
                    "s_${s.type}", s.name,
                    "type=${s.type} · ${s.vendor}",
                    DiagnosticStatus.PASS,
                    detail = "unit=${s.unit.ifBlank { "—" }}"
                )
            }
            if (list.size > 12) {
                metrics += DiagnosticMetric(
                    "more", "Additional sensors", "+${list.size - 12}", DiagnosticStatus.PASS
                )
            }
            // Optional short sample on accelerometer if present
            val accel = SensorHelper.sensorByType(context, Sensor.TYPE_ACCELEROMETER)
            if (accel != null && scope.isActive) {
                val sample = withTimeoutOrNull(1500L) { sampleOnce(context, accel) }
                metrics += when {
                    sample == null -> DiagnosticMetric(
                        "accel_sample", "Accelerometer sample", "No response / timeout",
                        DiagnosticStatus.UNAVAILABLE,
                        detail = "Did not receive event within timeout; not marked FAIL"
                    )
                    else -> DiagnosticMetric(
                        "accel_sample", "Accelerometer sample",
                        sample.joinToString { String.format("%.3f", it) },
                        DiagnosticStatus.PASS,
                        detail = "Single sample only; not a calibration"
                    )
                }
            } else if (accel == null) {
                metrics += DiagnosticMetric(
                    "accel_sample", "Accelerometer sample", "Unavailable",
                    DiagnosticStatus.UNAVAILABLE, detail = "No accelerometer"
                )
            }
            DiagnosticFinding(
                category, "Sensor Diagnostics",
                DiagnosticThresholds.aggregate(metrics.map { it.status }),
                metrics, System.currentTimeMillis() - start
            )
        } catch (e: Exception) {
            DiagnosticFinding(category, "Sensor Diagnostics", DiagnosticStatus.ERROR, emptyList(),
                System.currentTimeMillis() - start, e.message)
        }
    }

    private suspend fun sampleOnce(context: Context, sensor: Sensor): FloatArray? {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        return suspendCancellableCoroutine { cont ->
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    try {
                        sm.unregisterListener(this)
                    } catch (_: Exception) {}
                    if (cont.isActive) cont.resume(event.values.clone())
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            cont.invokeOnCancellation {
                try { sm.unregisterListener(listener) } catch (_: Exception) {}
            }
            val ok = sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            if (!ok) {
                try { sm.unregisterListener(listener) } catch (_: Exception) {}
                if (cont.isActive) cont.resume(null)
            }
        }
    }
}
