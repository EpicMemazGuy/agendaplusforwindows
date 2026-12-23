package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.desktop.DesktopPlatform
import com.example.desktop.DesktopSnackbar
import com.example.ui.components.appButtonShape
import com.example.ui.components.appSheetContainerColor
import com.example.ui.components.appSheetShape
import com.example.ui.components.isNothingOs

/**
 * Desktop pairing: camera/QR scanning is mobile-only. Users paste the pairing URI or code instead.
 */
@Composable
fun QrPairingDialog(
    onPairUri: (String) -> Result<Unit>,
    onDismiss: () -> Unit
) {
    val nothingMode = isNothingOs
    var manualUriInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    fun submit() {
        val value = manualUriInput.trim()
        if (value.isBlank()) {
            errorMessage = "Plak eerst de koppelcode of koppel-URL."
            return
        }
        errorMessage = null
        isWorking = true
        val result = onPairUri(value)
        isWorking = false
        result.onSuccess {
            DesktopSnackbar.show("Apparaat gekoppeld!")
            onDismiss()
        }.onFailure { err ->
            errorMessage = err.message ?: "Koppelen mislukt. Controleer de code en probeer opnieuw."
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 500.dp)
                .fillMaxWidth(),
            shape = appSheetShape(),
            color = appSheetContainerColor()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Koppel met Agenda+ Web",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Sluiten")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text(
                        text = "QR scanning is mobile-only — paste code or use manual login",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Open Agenda+ Web op je telefoon of pc, ga naar Koppelen en plak de koppelcode of koppel-URL hieronder. " +
                        (if (nothingMode) "" else "Je kunt ook handmatig inloggen in het Magister-venster."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = manualUriInput,
                    onValueChange = {
                        manualUriInput = it
                        errorMessage = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp),
                    label = { Text("Koppelcode of koppel-URL") },
                    placeholder = { Text("agendaplus://pair?code=... of PAIR-XXXX") },
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } },
                    minLines = 2,
                    maxLines = 4
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val pasted = DesktopPlatform.readClipboard().trim()
                            if (pasted.isNotBlank()) {
                                manualUriInput = pasted
                                errorMessage = null
                            } else {
                                DesktopSnackbar.show("Klembord is leeg.")
                            }
                        },
                        shape = appButtonShape(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text("Plakken")
                    }
                    Button(
                        onClick = { submit() },
                        enabled = manualUriInput.isNotBlank() && !isWorking,
                        shape = appButtonShape(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isWorking) "Bezig..." else "Koppelen")
                    }
                }
            }
        }
    }
}
