package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.desktop.DesktopPlatform
import com.example.model.AppThemeStyle
import com.example.ui.components.appButtonShape
import com.example.ui.components.appCardShape
import com.example.ui.components.appSheetContainerColor
import com.example.ui.components.appSheetShape
import com.example.ui.components.nothingCardBorder
import com.example.util.GithubReleaseInfo

/**
 * Desktop update dialog: shows the GitHub release info and opens the release page in the browser.
 * Automatic APK download/install is Android-only and removed from the Windows fork.
 */
@Composable
fun UpdateDialog(
    updateInfo: GithubReleaseInfo,
    appThemeStyle: AppThemeStyle,
    onDismiss: () -> Unit
) {
    val installedVersion = BuildConfig.VERSION_NAME
    val isNothing = appThemeStyle == AppThemeStyle.NOTHING_OS
    val containerColor = if (isNothing) Color(0xFF161616) else appSheetContainerColor()
    val accentColor = if (isNothing) Color(0xFFD71921) else MaterialTheme.colorScheme.primary
    val primaryTextColor = if (isNothing) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryTextColor = if (isNothing) Color(0xFFB0B0B0) else MaterialTheme.colorScheme.onSurfaceVariant

    val releasePageUrl = rememberReleasePageUrl(updateInfo.downloadUrl)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 540.dp)
                .fillMaxWidth(),
            shape = appSheetShape(),
            color = containerColor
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
                        text = "Update beschikbaar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Sluiten", tint = primaryTextColor)
                    }
                }

                Text(
                    text = "Versie ${updateInfo.tagName} is beschikbaar. Je gebruikt nu $installedVersion.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryTextColor
                )

                if (updateInfo.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = appCardShape(standard = 14.dp, nothing = 14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = nothingCardBorder(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = primaryTextColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            DesktopPlatform.openUrl(releasePageUrl)
                            onDismiss()
                        },
                        shape = appButtonShape(),
                        colors = if (isNothing) {
                            androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White
                            )
                        } else {
                            androidx.compose.material3.ButtonDefaults.buttonColors()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text("Open releasepagina")
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = appButtonShape(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Later", color = primaryTextColor)
                    }
                }
            }
        }
    }
}

private fun rememberReleasePageUrl(downloadUrl: String): String {
    val marker = "/releases/download/"
    val index = downloadUrl.indexOf(marker)
    return if (index > 0) downloadUrl.substring(0, index) + "/releases" else downloadUrl
}
