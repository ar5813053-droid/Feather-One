package com.feathertech.featherone.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.feathertech.featherone.domain.model.SensorMeta
import com.feathertech.featherone.domain.model.SensorSample
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

object SensorHelper {

    private val INTERESTING = setOf(
        Sensor.TYPE_ACCELEROMETER,
        Sensor.TYPE_GYROSCOPE,
        Sensor.TYPE_MAGNETIC_FIELD,
        Sensor.TYPE_PROXIMITY,
        Sensor.TYPE_LIGHT,
        Sensor.TYPE_PRESSURE,
        Sensor.TYPE_GRAVITY,
        Sensor.TYPE_LINEAR_ACCELERATION,
        Sensor.TYPE_ROTATION_VECTOR,
        Sensor.TYPE_STEP_COUNTER,
        Sensor.TYPE_STEP_DETECTOR,
        Sensor.TYPE_AMBIENT_TEMPERATURE,
        Sensor.TYPE_RELATIVE_HUMIDITY
    )

    fun unitFor(type: Int): String = when (type) {
        Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GRAVITY, Sensor.TYPE_LINEAR_ACCELERATION -> "m/s²"
        Sensor.TYPE_GYROSCOPE -> "rad/s"
        Sensor.TYPE_MAGNETIC_FIELD -> "µT"
        Sensor.TYPE_PROXIMITY -> "cm"
        Sensor.TYPE_LIGHT -> "lx"
        Sensor.TYPE_PRESSURE -> "hPa"
        Sensor.TYPE_AMBIENT_TEMPERATURE -> "°C"
        Sensor.TYPE_RELATIVE_HUMIDITY -> "%"
        Sensor.TYPE_STEP_COUNTER, Sensor.TYPE_STEP_DETECTOR -> "steps"
        Sensor.TYPE_ROTATION_VECTOR -> "unit"
        else -> ""
    }

    fun axesFor(type: Int): Int = when (type) {
        Sensor.TYPE_PROXIMITY, Sensor.TYPE_LIGHT, Sensor.TYPE_PRESSURE,
        Sensor.TYPE_AMBIENT_TEMPERATURE, Sensor.TYPE_RELATIVE_HUMIDITY,
        Sensor.TYPE_STEP_COUNTER, Sensor.TYPE_STEP_DETECTOR -> 1
        Sensor.TYPE_ROTATION_VECTOR -> 3
        else -> 3
    }

    fun listSensors(context: Context): List<SensorMeta> {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        return sm.getSensorList(Sensor.TYPE_ALL)
            .filter { it.type in INTERESTING }
            .map { s ->
                SensorMeta(
                    type = s.type,
                    name = s.name,
                    vendor = s.vendor,
                    version = s.version,
                    maxRange = s.maximumRange,
                    resolution = s.resolution,
                    power = s.power,
                    minDelayUs = s.minDelay,
                    unit = unitFor(s.type),
                    axes = axesFor(s.type)
                )
            }
            .sortedBy { it.name }
    }

    fun sensorByType(context: Context, type: Int): Sensor? {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        return sm.getDefaultSensor(type)
    }

    /**
     * Live sensor flow. Unregisters listener when the flow is cancelled.
     * @param samplingPeriodUs SensorManager delay constant or custom µs
     */
    fun observe(
        context: Context,
        type: Int,
        samplingPeriodUs: Int = SensorManager.SENSOR_DELAY_UI
    ): Flow<SensorSample> = callbackFlow {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(type)
        if (sensor == null) {
            close()
            return@callbackFlow
        }
        val startNs = System.nanoTime()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val elapsed = (event.timestamp - startNs) / 1_000_000L
                val vals = event.values.copyOf(axesFor(type).coerceAtMost(event.values.size))
                trySend(SensorSample(event.timestamp, elapsed.coerceAtLeast(0), vals, event.accuracy))
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, sensor, samplingPeriodUs)
        awaitClose { sm.unregisterListener(listener) }
    }

    fun accuracyLabel(accuracy: Int): String = when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "High"
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Medium"
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "Low"
        SensorManager.SENSOR_STATUS_UNRELIABLE -> "Unreliable"
        else -> "Unknown"
    }

    fun delayUsForRate(rateLabel: String): Int = when (rateLabel) {
        "Fast" -> SensorManager.SENSOR_DELAY_FASTEST
        "Game" -> SensorManager.SENSOR_DELAY_GAME
        "Normal" -> SensorManager.SENSOR_DELAY_NORMAL
        else -> SensorManager.SENSOR_DELAY_UI
    }
}
