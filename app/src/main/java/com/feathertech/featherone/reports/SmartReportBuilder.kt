package com.feathertech.featherone.reports

import android.content.Context
import android.os.Build
import com.feathertech.featherone.diagnostics.DiagnosticScanReport
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.health.HealthAssessment
import com.feathertech.featherone.performance.PerformanceSample
import com.feathertech.featherone.utils.DeviceInfoHelper
import java.util.UUID

object SmartReportBuilder {

    fun build(
        context: Context,
        scan: DiagnosticScanReport?,
        sample: PerformanceSample?,
        health: HealthAssessment?,
        appVersion: String = "1.6.1"
    ): SmartReport {
        val warnings = mutableListOf<String>()
        val unavailable = mutableListOf<String>()
        val recs = mutableListOf<String>()

        scan?.findings?.forEach { f ->
            when (f.status) {
                DiagnosticStatus.WARNING -> warnings += "${f.category.label}: WARNING"
                DiagnosticStatus.FAIL -> warnings += "${f.category.label}: FAIL"
                DiagnosticStatus.ERROR -> warnings += "${f.category.label}: ERROR"
                else -> {}
            }
            f.metrics.filter { it.status == DiagnosticStatus.UNAVAILABLE }.forEach {
                unavailable += "${f.category.label}/${it.label}: ${it.detail ?: "Unavailable"}"
            }
        }
        health?.components?.forEach { c ->
            recs += c.recommendations
        }
        health?.notes?.let { recs += it }

        val diagSummary = scan?.let {
            "Scan ${it.id} · overall ${it.overallStatus.name} · findings ${it.findings.size}" +
                if (it.cancelled) " · cancelled" else ""
        } ?: "No diagnostic scan attached"

        val perfSummary = sample?.let {
            "RAM ${"%.0f".format(it.ramUsedPct)}% · storage ${"%.0f".format(it.storageUsedPct)}% · " +
                "bat ${it.batteryPercent}% · thermal ${it.thermalStatus}"
        } ?: "No performance sample"

        return SmartReport(
            id = UUID.randomUUID().toString().take(8),
            timestampMs = System.currentTimeMillis(),
            appVersion = appVersion,
            deviceModel = Build.MODEL,
            manufacturer = Build.MANUFACTURER,
            androidRelease = Build.VERSION.RELEASE,
            diagnosticSummary = diagSummary,
            performanceSummary = perfSummary,
            healthOverall = health?.overall?.name ?: "UNKNOWN",
            healthScore = health?.score,
            warnings = warnings.distinct(),
            unavailable = unavailable.distinct().take(40),
            recommendations = recs.distinct().take(30)
        )
    }

    fun toTxt(r: SmartReport): String = buildString {
        appendLine("FeatherOne Smart Diagnostic Report")
        appendLine("id=${r.id} time=${r.timestampMs}")
        appendLine("Device: ${r.manufacturer} ${r.deviceModel} · Android ${r.androidRelease}")
        appendLine("App: ${r.appVersion}")
        appendLine("Health: ${r.healthOverall} score=${r.healthScore ?: "n/a"}")
        appendLine("Diagnostics: ${r.diagnosticSummary}")
        appendLine("Performance: ${r.performanceSummary}")
        appendLine("--- Warnings ---")
        r.warnings.forEach { appendLine("- $it") }
        appendLine("--- Unavailable ---")
        r.unavailable.forEach { appendLine("- $it") }
        appendLine("--- Recommendations ---")
        r.recommendations.forEach { appendLine("- $it") }
        appendLine("Values may be measured, estimated, derived, or unavailable.")
    }

    fun toCsv(r: SmartReport): String = buildString {
        appendLine("section,item,value")
        appendLine("meta,id,${r.id}")
        appendLine("meta,device,${r.manufacturer} ${r.deviceModel}")
        appendLine("meta,android,${r.androidRelease}")
        appendLine("health,overall,${r.healthOverall}")
        appendLine("health,score,${r.healthScore ?: ""}")
        r.warnings.forEach { appendLine("warning,item,\"${it.replace("\"", "'")}\"") }
        r.unavailable.forEach { appendLine("unavailable,item,\"${it.replace("\"", "'")}\"") }
        r.recommendations.forEach { appendLine("recommendation,item,\"${it.replace("\"", "'")}\"") }
    }

    fun toJson(r: SmartReport): String {
        val o = org.json.JSONObject()
        o.put("id", r.id)
        o.put("timestampMs", r.timestampMs)
        o.put("appVersion", r.appVersion)
        o.put("deviceModel", r.deviceModel)
        o.put("manufacturer", r.manufacturer)
        o.put("androidRelease", r.androidRelease)
        o.put("diagnosticSummary", r.diagnosticSummary)
        o.put("performanceSummary", r.performanceSummary)
        o.put("healthOverall", r.healthOverall)
        o.put("healthScore", r.healthScore)
        o.put("warnings", org.json.JSONArray(r.warnings))
        o.put("unavailable", org.json.JSONArray(r.unavailable))
        o.put("recommendations", org.json.JSONArray(r.recommendations))
        return o.toString(2)
    }
}
