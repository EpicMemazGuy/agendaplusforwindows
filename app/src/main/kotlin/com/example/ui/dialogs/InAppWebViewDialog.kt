package com.example.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.desktop.DesktopPlatform
import com.example.desktop.EmbeddedBrowserController
import com.example.desktop.EmbeddedBrowserToolbar
import com.example.desktop.EmbeddedBrowserView
import com.example.ui.components.appButtonShape

/**
 * In-app browser screen for study resources, ELO pages and other links. The page opens in an
 * embedded Chromium view inside the Agenda+ window, like the old Android in-app WebView.
 */
@Composable
fun InAppBrowserScreen(
    title: String,
    initialUrl: String,
    onDismiss: () -> Unit
) {
    val controller = remember(initialUrl) { EmbeddedBrowserController(initialUrl) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmbeddedBrowserToolbar(
                controller = controller,
                title = title,
                subtitle = controller.currentUrl.ifBlank { initialUrl },
                onClose = onDismiss,
                actions = {
                    OutlinedButton(
                        onClick = { DesktopPlatform.openUrl(controller.currentUrl.ifBlank { initialUrl }) },
                        shape = appButtonShape(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open in Windows", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
            EmbeddedBrowserView(
                controller = controller,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }
}
