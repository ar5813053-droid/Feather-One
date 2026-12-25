package com.feathertech.featherone.troubleshoot

data class TroubleshootArticle(
    val id: String,
    val title: String,
    val relatedFinding: String,
    val steps: List<String>,
    val safety: String
)

object TroubleshootKnowledge {
    val articles: List<TroubleshootArticle> = listOf(
        TroubleshootArticle(
            "storage_low", "Low free storage",
            "Storage free below ~10% or health WARNING on storage",
            listOf(
                "Open FeatherOne Storage Management and clear safe app caches.",
                "Uninstall unused apps from system Settings.",
                "Move large media to external storage if available.",
                "Re-run Diagnostics Engine to confirm free space improved."
            ),
            "Do not delete system files or use unknown cleaner apps."
        ),
        TroubleshootArticle(
            "battery_warm", "Elevated battery temperature",
            "Battery temperature above 45 °C (WARNING) or thermal elevation",
            listOf(
                "Pause charging and intensive apps if safe to do so.",
                "Remove thick cases while charging.",
                "Move device out of direct sun.",
                "If CRITICAL heat persists, power down and seek service."
            ),
            "Never puncture the battery or apply liquids."
        ),
        TroubleshootArticle(
            "ram_pressure", "High memory pressure",
            "ActivityManager lowMemory or very high RAM used %",
            listOf(
                "Close unused background apps from Recents.",
                "Avoid launching many heavy apps at once.",
                "Reboot if the device remains sluggish."
            ),
            "FeatherOne does not kill other apps automatically."
        ),
        TroubleshootArticle(
            "bt_permission", "Bluetooth state unavailable",
            "BLUETOOTH_CONNECT not granted — not a hardware failure",
            listOf(
                "Open Android Settings → Apps → FeatherOne → Permissions.",
                "Grant Nearby devices / Bluetooth if you need BT state details.",
                "Re-run Connectivity diagnostics."
            ),
            "Permission denial only limits readings; it is not a broken radio diagnosis."
        ),
        TroubleshootArticle(
            "metric_unavailable", "Metric shows Unavailable",
            "Vendor/API does not expose the value",
            listOf(
                "Treat Unavailable as missing data, not failure.",
                "Check detail text on the metric for the API reason.",
                "Compare with another device only for curiosity — vendors differ."
            ),
            "Do not root or install privileged tools solely to force a metric."
        ),
        TroubleshootArticle(
            "diag_fail", "Diagnostic FAIL status",
            "Android reported an explicit fault (e.g. battery OVERHEAT/DEAD)",
            listOf(
                "Read the exact metric detail in Diagnostics.",
                "Stop charging if overheating is reported.",
                "Seek professional service for DEAD/OVERHEAT health values."
            ),
            "FeatherOne does not certify hardware for repair decisions alone."
        )
    )

    fun match(query: String): List<TroubleshootArticle> {
        val q = query.lowercase()
        if (q.isBlank()) return articles
        return articles.filter {
            it.title.lowercase().contains(q) ||
                it.relatedFinding.lowercase().contains(q) ||
                it.steps.any { s -> s.lowercase().contains(q) }
        }
    }
}
