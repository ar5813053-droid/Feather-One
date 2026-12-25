package com.feathertech.featherone.diagnostics

import android.content.Context
import kotlinx.coroutines.CoroutineScope

interface DiagnosticCollector {
    val category: DiagnosticCategory
    val label: String

    /**
     * Collect findings. Must respect [kotlinx.coroutines.isActive] and unregister
     * any listeners in finally. Should not throw; return ERROR finding instead.
     */
    suspend fun collect(context: Context, scope: CoroutineScope): DiagnosticFinding
}
