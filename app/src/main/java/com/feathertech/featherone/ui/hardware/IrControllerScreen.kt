package com.feathertech.featherone.ui.hardware

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.hardware.IrHelper
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors

@Composable
fun IrControllerScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val info = remember { IrHelper.info(context) }
    var status by remember { mutableStateOf("") }

    ScreenScaffold(title = "IR Controller", onBack = onBack) {
        if (!info.available) {
            NotSupportedMessage("IR hardware")
            Text(
                "IR hardware not available on this device",
                color = c.warn,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                "This tool requires a built-in Consumer IR transmitter. Camera flash is not used.",
                color = c.text2,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
            return@ScreenScaffold
        }

        FcSectionTitle("Hardware")
        FcListPanel(
            listOf("IR emitter" to "Available") +
                info.carrierRanges.mapIndexed { i, (min, max) ->
                    "Range ${i + 1}" to "$min – $max Hz"
                }.ifEmpty { listOf("Ranges" to "Unknown") }
        )

        FcSectionTitle("Transmit")
        Text(
            "Sends a sample 38 kHz pattern to verify the transmitter. Not a universal remote database.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        FcButton("Transmit sample pattern", primary = true, onClick = {
            val err = IrHelper.transmit(context, 38000, IrHelper.sampleNecPowerPattern())
            status = if (err == null) "Transmitted OK" else "Error: $err"
        })
        if (status.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                status,
                color = if (status.startsWith("Error")) c.err else c.ok,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}
