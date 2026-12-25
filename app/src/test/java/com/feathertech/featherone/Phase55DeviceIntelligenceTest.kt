package com.feathertech.featherone

import com.feathertech.featherone.automation.ActionType
import com.feathertech.featherone.automation.AutomationRule
import com.feathertech.featherone.automation.RuleEngine
import com.feathertech.featherone.automation.TriggerType
import com.feathertech.featherone.diagnostics.DiagnosticCategory
import com.feathertech.featherone.diagnostics.DiagnosticFinding
import com.feathertech.featherone.diagnostics.DiagnosticMetric
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.health.HealthRules
import com.feathertech.featherone.health.HealthStatus
import com.feathertech.featherone.performance.PerformanceSample
import com.feathertech.featherone.reports.SmartReportBuilder
import com.feathertech.featherone.troubleshoot.TroubleshootKnowledge
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class Phase55DeviceIntelligenceTest {

    @Before
    fun setup() {
        RuleEngine.clearState()
    }

    private fun sample(
        ram: Float = 50f,
        storage: Float = 50f,
        temp: Float? = 35f,
        thermal: Int = 0
    ) = PerformanceSample(
        timestampMs = 1L,
        ramUsedPct = ram,
        ramAvailBytes = 1,
        ramTotalBytes = 2,
        storageUsedPct = storage,
        storageFreeBytes = 1,
        storageTotalBytes = 2,
        batteryPercent = 80,
        batteryTempC = temp,
        batteryVoltageMv = 4000,
        batteryCurrentUa = null,
        thermalStatus = "None",
        thermalCode = thermal,
        cpuCores = 8,
        cpuAbis = "arm64-v8a",
        appUsedBytes = 10
    )

    @Test
    fun healthUnknownWhenNoData() {
        val a = HealthRules.assess(emptyList(), null)
        assertEquals(HealthStatus.UNKNOWN, a.overall)
        assertNull(a.score)
    }

    @Test
    fun healthWarningOnHotBattery() {
        val a = HealthRules.assess(emptyList(), sample(temp = 48f))
        assertTrue(a.overall == HealthStatus.WARNING || a.overall == HealthStatus.CRITICAL)
    }

    @Test
    fun healthDoesNotFailOnUnavailableDiag() {
        val finding = DiagnosticFinding(
            DiagnosticCategory.BATTERY, "Battery", DiagnosticStatus.UNAVAILABLE,
            listOf(DiagnosticMetric("x", "X", "Unavailable", DiagnosticStatus.UNAVAILABLE)),
            1
        )
        val a = HealthRules.assess(listOf(finding), sample())
        assertNotEquals(HealthStatus.CRITICAL, a.components.find { it.id == "BATTERY" }?.status)
        assertEquals(HealthStatus.UNKNOWN, a.components.find { it.id == "BATTERY" }?.status)
    }

    @Test
    fun storageLowTrigger() {
        val rule = AutomationRule(
            id = "s1", name = "Storage", enabled = true,
            trigger = TriggerType.STORAGE_LOW, threshold = 90f,
            action = ActionType.LOG_EVENT, cooldownSec = 0, consecutiveRequired = 1
        )
        val low = RuleEngine.evaluateNumericThreshold(rule, 95f, crossedLow = false)
        assertTrue(low.wouldExecute)
        RuleEngine.clearState()
        val ok = RuleEngine.evaluateNumericThreshold(rule, 50f, crossedLow = false)
        assertFalse(ok.wouldExecute)
    }

    @Test
    fun consecutiveReadingsRequired() {
        val rule = AutomationRule(
            id = "c1", name = "Ram", enabled = true,
            trigger = TriggerType.RAM_LOW, threshold = 20f,
            action = ActionType.LOG_EVENT, cooldownSec = 0, consecutiveRequired = 2
        )
        val first = RuleEngine.evaluateNumericThreshold(rule, 10f, crossedLow = true)
        assertFalse(first.wouldExecute)
        val second = RuleEngine.evaluateNumericThreshold(rule, 10f, crossedLow = true)
        assertTrue(second.wouldExecute)
    }

    @Test
    fun troubleshootMatchStorage() {
        val hits = TroubleshootKnowledge.match("storage")
        assertTrue(hits.any { it.id == "storage_low" })
    }

    @Test
    fun reportTxtContainsMarkers() {
        val r = com.feathertech.featherone.reports.SmartReport(
            id = "r1", timestampMs = 1, appVersion = "1.6.1",
            deviceModel = "Test", manufacturer = "M", androidRelease = "12",
            diagnosticSummary = "d", performanceSummary = "p",
            healthOverall = "GOOD", healthScore = 80,
            warnings = listOf("w1"), unavailable = listOf("u1"),
            recommendations = listOf("rec")
        )
        val txt = SmartReportBuilder.toTxt(r)
        assertTrue(txt.contains("FeatherOne Smart Diagnostic Report"))
        assertTrue(txt.contains("w1"))
        val csv = SmartReportBuilder.toCsv(r)
        assertTrue(csv.contains("warning"))
    }
}
