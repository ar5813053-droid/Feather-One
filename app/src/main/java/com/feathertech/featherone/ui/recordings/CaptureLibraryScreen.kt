package com.feathertech.featherone.ui.recordings

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.feathertech.featherone.data.RecordingRepository
import com.feathertech.featherone.domain.model.RecordingMeta
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun CaptureLibraryScreen(onBack: () -> Unit, onOpenDetail: (String) -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val repo = remember { RecordingRepository(context) }
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<RecordingMeta>>(emptyList()) }
    var confirmDelete by remember { mutableStateOf<RecordingMeta?>(null) }
    var renameTarget by remember { mutableStateOf<RecordingMeta?>(null) }
    var renameText by remember { mutableStateOf("") }

    fun refresh() {
        scope.launch { list = repo.list() }
    }
    LaunchedEffect(Unit) { refresh() }

    ScreenScaffold(title = "Capture Library", onBack = onBack) {
        Text(
            text = "${list.size} recording(s) · offline storage",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))

        if (list.isEmpty()) {
            FcCard {
                Text(
                    "No recordings yet.\nUse Sensor Recorder to capture data.",
                    color = c.text2,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            }
        } else {
            list.forEach { m ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .border(2.dp, c.border, RectangleShape)
                        .background(c.surface)
                        .clickable { onOpenDetail(m.id) }
                        .padding(10.dp)
                ) {
                    Text(m.name.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        "${m.sensorName} · ${repo.formatDuration(m.durationMs)} · ${m.sampleCount} samples",
                        color = c.text2,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                    Text(
                        "${repo.formatDate(m.createdAt)} · ${String.format(Locale.US, "%.1f KB", repo.fileSize(m) / 1024.0)}",
                        color = c.text2,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FcButton("Open", onClick = { onOpenDetail(m.id) })
                        FcButton("Rename", onClick = {
                            renameTarget = m
                            renameText = m.name
                        })
                        FcButton("CSV", onClick = {
                            scope.launch {
                                val content = repo.exportCsvContent(m)
                                if (content.isBlank()) return@launch
                                val cache = File(context.cacheDir, "${m.name}.csv")
                                cache.writeText(content)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    cache
                                )
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share CSV"))
                            }
                        })
                        FcButton("JSON", onClick = {
                            scope.launch {
                                val content = repo.exportJsonContent(m)
                                if (content.isBlank()) return@launch
                                val cache = File(context.cacheDir, "${m.name}.json")
                                cache.writeText(content)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    cache
                                )
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share JSON"))
                            }
                        })
                        FcButton("Delete", onClick = { confirmDelete = m })
                    }
                }
            }
        }

        confirmDelete?.let { m ->
            Spacer(Modifier.height(12.dp))
            FcCard {
                Text("Delete \"${m.name}\"?", color = c.err, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FcButton("Confirm", primary = true, onClick = {
                        scope.launch {
                            repo.delete(m.id)
                            confirmDelete = null
                            refresh()
                        }
                    })
                    FcButton("Cancel", onClick = { confirmDelete = null })
                }
            }
        }

        renameTarget?.let { m ->
            Spacer(Modifier.height(12.dp))
            FcCard {
                Text("Rename", color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                BasicTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, c.border, RectangleShape)
                        .background(c.bg)
                        .padding(8.dp),
                    textStyle = TextStyle(color = c.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    cursorBrush = SolidColor(c.primary),
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FcButton("Save", primary = true, onClick = {
                        scope.launch {
                            repo.rename(m.id, renameText)
                            renameTarget = null
                            refresh()
                        }
                    })
                    FcButton("Cancel", onClick = { renameTarget = null })
                }
            }
        }
    }
}

@Composable
fun RecordingDetailScreen(recordingId: String, onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val repo = remember { RecordingRepository(context) }
    var meta by remember { mutableStateOf<RecordingMeta?>(null) }
    var series by remember { mutableStateOf<List<List<Float>>>(emptyList()) }

    LaunchedEffect(recordingId) {
        meta = repo.get(recordingId)
        meta?.let { m ->
            val samples = repo.loadSamples(m)
            if (samples.isEmpty()) {
                series = emptyList()
            } else {
                val axes = samples.maxOf { it.values.size }
                series = (0 until axes).map { ai ->
                    samples.map { it.values.getOrElse(ai) { 0f } }
                }
            }
        }
    }

    ScreenScaffold(title = "Recording", onBack = onBack) {
        val m = meta
        if (m == null) {
            Text("Not found", color = c.err, fontFamily = FontFamily.Monospace)
            return@ScreenScaffold
        }
        FcListPanel(
            listOf(
                "Name" to m.name,
                "Sensor" to m.sensorName,
                "Created" to repo.formatDate(m.createdAt),
                "Duration" to repo.formatDuration(m.durationMs),
                "Samples" to m.sampleCount.toString(),
                "Size" to String.format(Locale.US, "%.1f KB", repo.fileSize(m) / 1024.0)
            )
        )
        Spacer(Modifier.height(8.dp))
        FcSectionTitle("Preview")
        if (series.isEmpty()) {
            Text("No sample data", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else {
            // downsample for graph if large
            val step = (series.first().size / 100).coerceAtLeast(1)
            val slim = series.map { it.filterIndexed { i, _ -> i % step == 0 } }
            LcdGraph(series = slim, heightDp = 160)
        }
    }
}
