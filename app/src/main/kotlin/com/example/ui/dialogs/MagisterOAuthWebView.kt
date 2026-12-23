package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.desktop.DesktopPlatform
import com.example.desktop.DesktopSnackbar
import com.example.desktop.EmbeddedBrowserController
import com.example.desktop.EmbeddedBrowserToolbar
import com.example.desktop.EmbeddedBrowserView
import com.example.model.SchoolTenant
import com.example.ui.components.appButtonShape
import java.net.URLDecoder
import java.util.concurrent.atomic.AtomicBoolean
import javax.swing.SwingUtilities

private data class OAuthRedirectResult(
    val code: String? = null,
    val idToken: String? = null,
    val error: String? = null
)

private fun isOAuthRedirect(url: String): Boolean {
    val lower = url.trim().lowercase()
    return lower.startsWith("m6loapp:") || lower.startsWith("agendaplus://callback") ||
        lower.startsWith("agendaplus://oauth")
}

private fun redirectParams(url: String): Map<String, String> {
    val query = url.substringAfter('?', "").substringBefore('#')
    val fragment = url.substringAfter('#', "")
    val out = LinkedHashMap<String, String>()
    for (part in "$query&$fragment".split('&')) {
        if (part.isBlank()) continue
        val key = part.substringBefore('=').trim()
        if (key.isEmpty()) continue
        val value = part.substringAfter('=', "")
        val decoded = runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
        out[key] = decoded
    }
    return out
}

private fun parseOAuthRedirect(url: String): OAuthRedirectResult {
    val params = redirectParams(url)
    val idToken = params["id_token"]?.takeIf { it.isNotBlank() }
    val code = params["code"]?.takeIf { it.isNotBlank() }
        ?: params["access_token"]?.takeIf { it.isNotBlank() }
        ?: idToken
    val error = if (code == null) {
        params["error_description"]?.takeIf { it.isNotBlank() }
            ?: params["error"]?.takeIf { it.isNotBlank() }
            ?: "Geen autorisatiecode ontvangen."
    } else null
    return OAuthRedirectResult(code = code, idToken = idToken, error = error)
}

/**
 * Desktop Magister login with an embedded browser (Chromium via JCEF), like the old in-app
 * Android WebView. The Magister page opens inside the Agenda+ window and the
 * m6loapp://oauth2redirect/... redirect is captured automatically. A manual redirect-URL /
 * code input stays available as a fallback.
 */
@Composable
fun MagisterOAuthBrowserScreen(
    authUrl: String,
    tenant: SchoolTenant?,
    onCodeReceived: (code: String, idToken: String?) -> Unit,
    onOpenRawConsole: () -> Unit,
    onDismiss: () -> Unit
) {
    var manualMode by remember { mutableStateOf(false) }

    val schoolTitle = if (tenant != null && tenant.subdomain != "accounts" && tenant.subdomain.isNotBlank()) {
        "Inloggen bij ${tenant.name}"
    } else {
        "Inloggen bij Magister"
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (manualMode || authUrl.isBlank()) {
            OAuthManualEntry(
                schoolTitle = schoolTitle,
                authUrl = authUrl,
                onCodeReceived = onCodeReceived,
                onOpenRawConsole = onOpenRawConsole,
                onBackToBrowser = if (authUrl.isNotBlank()) ({ manualMode = false }) else null,
                onDismiss = onDismiss
            )
        } else {
            OAuthBrowserPane(
                authUrl = authUrl,
                schoolTitle = schoolTitle,
                onCodeReceived = onCodeReceived,
                onShowManual = { manualMode = true },
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun OAuthBrowserPane(
    authUrl: String,
    schoolTitle: String,
    onCodeReceived: (code: String, idToken: String?) -> Unit,
    onShowManual: () -> Unit,
    onDismiss: () -> Unit
) {
    val handled = remember(authUrl) { AtomicBoolean(false) }
    var redirectError by remember(authUrl) { mutableStateOf<String?>(null) }
    val controller = remember(authUrl) {
        EmbeddedBrowserController(authUrl) { url ->
            if (!isOAuthRedirect(url)) {
                false
            } else {
                val parsed = parseOAuthRedirect(url)
                if (parsed.code != null) {
                    if (handled.compareAndSet(false, true)) {
                        onCodeReceived(parsed.code, parsed.idToken)
                    }
                } else {
                    val message = parsed.error ?: "Geen autorisatiecode ontvangen."
                    SwingUtilities.invokeLater { redirectError = message }
                }
                true
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        EmbeddedBrowserToolbar(
            controller = controller,
            title = schoolTitle,
            subtitle = controller.currentUrl.ifBlank { authUrl },
            onClose = onDismiss,
            closeContentDescription = "Annuleren",
            actions = {
                TextButton(onClick = onShowManual) {
                    Text("Handmatig")
                }
                OutlinedButton(
                    onClick = { DesktopPlatform.openUrl(authUrl) },
                    shape = appButtonShape(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Default.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Extern", style = MaterialTheme.typography.labelMedium)
                }
            }
        )

        redirectError?.let { message ->
            Surface(color = MaterialTheme.colorScheme.errorContainer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Magister-login mislukt: $message",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        redirectError = null
                        controller.loadUrl(authUrl)
                    }) {
                        Text("Opnieuw")
                    }
                }
            }
        }

        Text(
            text = "Log in met je Magister-account. De inlogpagina blijft in Agenda+ en je gaat na het inloggen automatisch verder.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        EmbeddedBrowserView(
            controller = controller,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun OAuthManualEntry(
    schoolTitle: String,
    authUrl: String,
    onCodeReceived: (code: String, idToken: String?) -> Unit,
    onOpenRawConsole: () -> Unit,
    onBackToBrowser: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    fun parseInput(): Pair<String, String?>? {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return null
        val looksLikeRedirect = trimmed.startsWith("http", true) ||
            trimmed.startsWith("m6loapp://", true) ||
            trimmed.startsWith("agendaplus://", true) ||
            trimmed.contains("code=") || trimmed.contains("token=") || trimmed.contains("id_token=")
        if (!looksLikeRedirect) return trimmed to null
        val parsed = parseOAuthRedirect(trimmed)
        return parsed.code?.let { it to parsed.idToken }
    }

    fun submit() {
        val parsed = parseInput()
        if (parsed == null) {
            error = "Plak de volledige redirect-URL of de autorisatiecode."
            return
        }
        error = null
        isSubmitting = true
        onCodeReceived(parsed.first, parsed.second)
        isSubmitting = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = schoolTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Annuleren")
                }
            }

            Text(
                text = "De inlogpagina kan ook in een andere browser worden geopend. Kopieer daarna de " +
                    "redirect-URL uit de adresbalk en plak die hieronder. Je kunt ook een autorisatiecode plakken.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = { DesktopPlatform.openUrl(authUrl) },
                enabled = authUrl.isNotBlank(),
                shape = appButtonShape(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open inlogpagina in standaardbrowser")
            }

            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    error = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 84.dp),
                label = { Text("Redirect-URL of code") },
                placeholder = { Text("m6loapp://oauth2redirect/#code=... of agendaplus://callback?code=...") },
                isError = error != null,
                supportingText = error?.let { msg -> { Text(msg) } },
                minLines = 3,
                maxLines = 5
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val pasted = DesktopPlatform.readClipboard().trim()
                        if (pasted.isNotBlank()) {
                            input = pasted
                            error = null
                        } else {
                            DesktopSnackbar.show("Klembord is leeg.")
                        }
                    },
                    shape = appButtonShape(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Plakken")
                }
                Button(
                    onClick = { submit() },
                    enabled = input.isNotBlank() && !isSubmitting,
                    shape = appButtonShape(),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Inloggen voltooien")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBackToBrowser != null) {
                    TextButton(onClick = onBackToBrowser) {
                        Text("Terug naar inlogpagina")
                    }
                } else {
                    Spacer(modifier = Modifier.height(1.dp))
                }
                Row {
                    TextButton(onClick = onOpenRawConsole) {
                        Text("Raw console")
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Annuleren")
                    }
                }
            }
        }
    }
}
