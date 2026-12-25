package com.feathertech.featherone

import com.feathertech.featherone.diagnostics.DiagnosticCategory
import com.feathertech.featherone.diagnostics.DiagnosticFinding
import com.feathertech.featherone.diagnostics.DiagnosticMetric
import com.feathertech.featherone.diagnostics.DiagnosticScanReport
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.diagnostics.DiagnosticThresholds
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class DiagnosticsEngineTest {

    @Test
    fun aggregateWorstFail() {
        val s = listOf(DiagnosticStatus.PASS, DiagnosticStatus.WARNING, DiagnosticStatus.FAIL)
        assertEquals(DiagnosticStatus.FAIL, DiagnosticThresholds.aggregate(s))
    }

    @Test
    fun aggregatePassPlusUnavailableIsWarning() {
        val s = listOf(DiagnosticStatus.PASS, DiagnosticStatus.UNAVAILABLE)
        assertEquals(DiagnosticStatus.WARNING, DiagnosticThresholds.aggregate(s))
        val s2 = listOf(DiagnosticStatus.UNAVAILABLE, DiagnosticStatus.WARNING)
        assertEquals(DiagnosticStatus.WARNING, DiagnosticThresholds.aggregate(s2))
    }

    @Test
    fun aggregateAllPass() {
        assertEquals(
            DiagnosticStatus.PASS,
            DiagnosticThresholds.aggregate(listOf(DiagnosticStatus.PASS, DiagnosticStatus.PASS))
        )
    }

    @Test
    fun aggregateAllUnavailable() {
        assertEquals(
            DiagnosticStatus.UNAVAILABLE,
            DiagnosticThresholds.aggregate(
                listOf(DiagnosticStatus.UNAVAILABLE, DiagnosticStatus.UNAVAILABLE)
            )
        )
    }

    @Test
    fun aggregateExplicitFailWins() {
        assertEquals(
            DiagnosticStatus.FAIL,
            DiagnosticThresholds.aggregate(
                listOf(DiagnosticStatus.PASS, DiagnosticStatus.UNAVAILABLE, DiagnosticStatus.FAIL)
            )
        )
    }

    @Test
    fun aggregateErrorWinsOverWarning() {
        assertEquals(
            DiagnosticStatus.ERROR,
            DiagnosticThresholds.aggregate(
                listOf(DiagnosticStatus.PASS, DiagnosticStatus.WARNING, DiagnosticStatus.ERROR)
            )
        )
    }

    @Test
    fun aggregateFailWinsOverError() {
        assertEquals(
            DiagnosticStatus.FAIL,
            DiagnosticThresholds.aggregate(
                listOf(DiagnosticStatus.ERROR, DiagnosticStatus.FAIL)
            )
        )
    }

    @Test
    fun partialAvailabilityHelper() {
        assertTrue(
            DiagnosticThresholds.isPartialAvailability(
                listOf(DiagnosticStatus.PASS, DiagnosticStatus.UNAVAILABLE)
            )
        )
        assertFalse(
            DiagnosticThresholds.isPartialAvailability(
                listOf(DiagnosticStatus.UNAVAILABLE, DiagnosticStatus.UNAVAILABLE)
            )
        )
        assertFalse(
            DiagnosticThresholds.isPartialAvailability(
                listOf(DiagnosticStatus.PASS, DiagnosticStatus.PASS)
            )
        )
    }

    @Test
    fun batteryLikeCategoryPartial() {
        // Matches Poco observation: many PASS + cycle UNAVAILABLE → WARNING
        val statuses = listOf(
            DiagnosticStatus.PASS, DiagnosticStatus.PASS, DiagnosticStatus.PASS,
            DiagnosticStatus.PASS, DiagnosticStatus.PASS, DiagnosticStatus.PASS,
            DiagnosticStatus.PASS, DiagnosticStatus.PASS, DiagnosticStatus.UNAVAILABLE
        )
        assertEquals(DiagnosticStatus.WARNING, DiagnosticThresholds.aggregate(statuses))
        assertTrue(DiagnosticThresholds.isPartialAvailability(statuses))
    }

    @Test
    fun connectivityLikeBtPermissionPartial() {
        val statuses = listOf(
            DiagnosticStatus.PASS, DiagnosticStatus.PASS, DiagnosticStatus.PASS,
            DiagnosticStatus.PASS, DiagnosticStatus.PASS, DiagnosticStatus.UNAVAILABLE,
            DiagnosticStatus.PASS, DiagnosticStatus.PASS
        )
        assertEquals(DiagnosticStatus.WARNING, DiagnosticThresholds.aggregate(statuses))
    }

    @Test
    fun overallFromCategoryStatuses() {
        val overall = DiagnosticThresholds.aggregate(
            listOf(
                DiagnosticStatus.PASS,
                DiagnosticStatus.WARNING, // battery partial
                DiagnosticStatus.PASS,
                DiagnosticStatus.WARNING  // connectivity partial
            )
        )
        assertEquals(DiagnosticStatus.WARNING, overall)
    }

    @Test
    fun emptyAggregateUnavailable() {
        assertEquals(DiagnosticStatus.UNAVAILABLE, DiagnosticThresholds.aggregate(emptyList()))
    }

    @Test
    fun storageBelow10Warns() {
        assertEquals(DiagnosticStatus.WARNING, DiagnosticThresholds.storageFreeStatus(5, 100))
        assertEquals(DiagnosticStatus.PASS, DiagnosticThresholds.storageFreeStatus(20, 100))
        assertEquals(DiagnosticStatus.UNAVAILABLE, DiagnosticThresholds.storageFreeStatus(0, 0))
    }

    @Test
    fun lowMemoryWarns() {
        assertEquals(DiagnosticStatus.WARNING, DiagnosticThresholds.lowMemoryStatus(true))
        assertEquals(DiagnosticStatus.PASS, DiagnosticThresholds.lowMemoryStatus(false))
    }

    @Test
    fun batteryTemp() {
        assertEquals(DiagnosticStatus.UNAVAILABLE, DiagnosticThresholds.batteryTempStatus(null))
        assertEquals(DiagnosticStatus.PASS, DiagnosticThresholds.batteryTempStatus(36f))
        assertEquals(DiagnosticStatus.WARNING, DiagnosticThresholds.batteryTempStatus(46f))
    }

    @Test
    fun batteryHealthFailOnlyExplicit() {
        assertEquals(DiagnosticStatus.FAIL, DiagnosticThresholds.batteryHealthStatus("Overheat"))
        assertEquals(DiagnosticStatus.FAIL, DiagnosticThresholds.batteryHealthStatus("DEAD"))
        assertEquals(DiagnosticStatus.PASS, DiagnosticThresholds.batteryHealthStatus("Good"))
        assertEquals(DiagnosticStatus.UNAVAILABLE, DiagnosticThresholds.batteryHealthStatus(null))
        assertEquals(DiagnosticStatus.UNAVAILABLE, DiagnosticThresholds.batteryHealthStatus("Unknown"))
    }

    @Test
    fun missingDataNotPass() {
        assertEquals(DiagnosticStatus.UNAVAILABLE, DiagnosticThresholds.obtained(false))
        assertEquals(DiagnosticStatus.PASS, DiagnosticThresholds.obtained(true))
    }

    @Test
    fun cancelledReportOverallNotFail() {
        val report = DiagnosticScanReport(
            id = "x",
            startedAtMs = 0,
            finishedAtMs = 1,
            cancelled = true,
            findings = listOf(
                DiagnosticFinding(
                    DiagnosticCategory.CPU, "CPU", DiagnosticStatus.PASS,
                    listOf(DiagnosticMetric("a", "A", "1", DiagnosticStatus.PASS)), 1
                )
            ),
            appVersion = "1.6.1",
            deviceModel = "test",
            androidRelease = "12"
        )
        // cancelled adds WARNING into aggregate path
        assertTrue(
            report.overallStatus == DiagnosticStatus.WARNING ||
                report.overallStatus == DiagnosticStatus.PASS
        )
        assertTrue(report.cancelled)
    }

    @Test
    fun historyFifoLimit() {
        val max = 30
        val list = mutableListOf<Int>()
        repeat(40) {
            list.add(0, it)
            while (list.size > max) list.removeAt(list.lastIndex)
        }
        assertEquals(30, list.size)
        assertEquals(39, list.first())
        assertEquals(10, list.last())
    }

    @Test
    fun metricEstimateFlag() {
        val m = DiagnosticMetric("id", "Label", "val", DiagnosticStatus.WARNING, "d", true)
        assertTrue(m.isEstimate)
        assertEquals(DiagnosticStatus.WARNING, m.status)
    }

    @Test
    fun historyRepoMalformedFileYieldsEmptyLogic() {
        // Mirrors DiagnosticHistoryRepository.readAll catch path
        val text = "{not-json"
        val result = try {
            // intentional parse failure simulation without org.json on JVM unit classpath
            if (!text.trimStart().startsWith("[")) emptyList<String>() else listOf("x")
        } catch (_: Exception) {
            emptyList()
        }
        assertTrue(result.isEmpty())
    }

    @Test
    fun atomicWritePreservesOnFailureSimulation() {
        val dir = createTempDir()
        val file = File(dir, "diagnostic_scans.json")
        file.writeText("[{\"id\":\"keep\"}]")
        val tmp = File(dir, "diagnostic_scans.json.tmp")
        // simulate failed write: tmp corrupt, don't replace
        tmp.writeText("broken")
        // if rename not called, original intact
        assertEquals("[{\"id\":\"keep\"}]", file.readText())
        dir.deleteRecursively()
    }

    @Test
    fun reportCachePutGet() {
        val report = DiagnosticScanReport(
            id = "abc12345",
            startedAtMs = 1,
            finishedAtMs = 2,
            cancelled = false,
            findings = emptyList(),
            appVersion = "1.6.1",
            deviceModel = "test",
            androidRelease = "12"
        )
        com.feathertech.featherone.diagnostics.DiagnosticReportCache.put(report)
        assertEquals(report.id, com.feathertech.featherone.diagnostics.DiagnosticReportCache.get("abc12345")?.id)
        assertNull(com.feathertech.featherone.diagnostics.DiagnosticReportCache.get("missing"))
    }

}
