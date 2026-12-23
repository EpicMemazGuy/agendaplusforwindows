package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.desktop.DesktopPlatform
import com.example.model.BusTrackingState
import com.example.model.CommuteModeConfig
import com.example.model.SmartBusAdvice

/**
 * Desktop version of the bus live-map card. Windows has no embedded Android WebView/location
 * services, so live data stays intact and map/navigation actions open in the default browser.
 */
@Composable
fun BusLiveMapCard(
    busTrackingState: BusTrackingState,
    savedBusLine: String,
    isOffline: Boolean,
    smartBusAdvice: SmartBusAdvice? = null,
    commuteModes: List<CommuteModeConfig> = emptyList(),
    activeCommuteModeId: String = "",
    onSelectCommuteMode: (modeId: String, userLat: Double?, userLon: Double?) -> Unit = { _, _, _ -> },
    onSaveCommuteModes: (List<CommuteModeConfig>) -> Unit = {},
    onSetBusLine: (line: String, userLat: Double?, userLon: Double?) -> Unit,
    onRefreshBus: (userLat: Double?, userLon: Double?) -> Unit,
    modifier: Modifier = Modifier
) {
    var lineInput by remember(savedBusLine) { mutableStateOf(savedBusLine) }

    Surface(
        shape = appCardShape(standard = 18.dp, nothing = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = nothingCardBorder(),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.DirectionsBus,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OV & Reisinformatie",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            isOffline -> "Offline — live bustijden niet beschikbaar"
                            busTrackingState.errorMessage != null -> busTrackingState.errorMessage
                            busTrackingState.lineNumber.isNotBlank() -> "Bus ${busTrackingState.lineNumber} • ${busTrackingState.nearestStop?.name.orEmpty()}"
                            else -> "Vul je buslijn in voor live vertrektijden"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            smartBusAdvice?.let { advice ->
                val adviceText = listOfNotNull(
                    advice.busDepartureTime.takeIf { it.isNotBlank() }?.let { "Vertrek: $it" },
                    advice.leaveHomeTime.takeIf { it.isNotBlank() }?.let { "Van huis: $it" }
                ).joinToString(" • ")
                if (adviceText.isNotBlank()) {
                    Text(
                        text = adviceText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = lineInput,
                    onValueChange = { lineInput = it.filter { ch -> ch.isDigit() || ch.isLetter() }.take(6) },
                    label = { Text("Buslijn") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSetBusLine(lineInput.trim(), null, null) }),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = { onSetBusLine(lineInput.trim(), null, null) },
                    enabled = lineInput.isNotBlank() && !isOffline,
                    shape = appButtonShape()
                ) {
                    Text("Koppel")
                }
                IconButton(
                    onClick = { onRefreshBus(null, null) },
                    enabled = !isOffline
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Ververs bustijden")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        val lines = savedBusLine.ifBlank { lineInput }.trim()
                        val url = if (lines.isBlank()) {
                            "https://www.google.com/maps/search/bus+bushalte"
                        } else {
                            "https://www.google.com/maps/search/?api=1&query=bushalte+$lines"
                        }
                        DesktopPlatform.openUrl(url)
                    }
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Kaart in browser")
                }
                if (commuteModes.isNotEmpty()) {
                    Text(
                        text = "Vervoer: ${commuteModes.firstOrNull { it.id == activeCommuteModeId }?.label ?: commuteModes.first().label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }
    }
}
