package com.example.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.friwi.jcefmaven.CefAppBuilder
import me.friwi.jcefmaven.EnumProgress
import org.cef.CefApp
import org.cef.CefClient
import org.cef.CefSettings
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.handler.CefDisplayHandlerAdapter
import org.cef.handler.CefLifeSpanHandlerAdapter
import org.cef.handler.CefLoadHandler
import org.cef.handler.CefLoadHandlerAdapter
import org.cef.handler.CefRequestHandlerAdapter
import org.cef.network.CefRequest
import java.awt.BorderLayout
import java.io.File
import javax.swing.JPanel
import javax.swing.SwingUtilities

/**
 * Holds the single Chromium Embedded Framework (JCEF) instance for the whole app.
 * The browser runtime is bundled in the installer and unpacked once into
 * %APPDATA%\AgendaPlus\jcef-bundle on first use.
 */
object EmbeddedBrowserEngine {
    private val lock = Any()

    @Volatile
    private var cefApp: CefApp? = null

    val installDir: File get() = File(DesktopApp.dataDir, "jcef-bundle")

    internal fun getOrInit(onStatus: (String) -> Unit): CefApp {
        cefApp?.let { return it }
        synchronized(lock) {
            cefApp?.let { return it }
            onStatus("Ingebouwde browser wordt geladen...")
            val builder = CefAppBuilder()
            builder.setInstallDir(installDir)
            builder.setProgressHandler { progress: EnumProgress, _: Float ->
                when (progress) {
                    EnumProgress.LOCATING,
                    EnumProgress.DOWNLOADING,
                    EnumProgress.EXTRACTING,
                    EnumProgress.INSTALL -> onStatus(
                        "Ingebouwde browser wordt voorbereid... Dit kan de eerste keer enkele seconden duren."
                    )
                    EnumProgress.INITIALIZING,
                    EnumProgress.INITIALIZED -> onStatus("Ingebouwde browser wordt gestart...")
                    else -> Unit
                }
            }
            val settings = builder.cefSettings
            settings.windowless_rendering_enabled = false
            settings.persist_session_cookies = false
            settings.user_agent =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/152.0.0.0 Safari/537.36"
            settings.log_severity = CefSettings.LogSeverity.LOGSEVERITY_WARNING
            val built = builder.build()
            cefApp = built
            return built
        }
    }
}

/**
 * One embedded browser session. All UI state is Compose state and is only mutated on the
 * Swing event dispatch thread.
 */
class EmbeddedBrowserController(
    val initialUrl: String,
    private val interceptUrl: (String) -> Boolean = { false }
) {
    var ready by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var currentUrl by mutableStateOf(initialUrl)
        private set
    var pageTitle by mutableStateOf("")
        private set
    var isLoading by mutableStateOf(true)
        private set
    var canGoBack by mutableStateOf(false)
        private set
    var canGoForward by mutableStateOf(false)
        private set
    var statusText by mutableStateOf("Ingebouwde browser wordt geladen...")
        private set
    var browser by mutableStateOf<CefBrowser?>(null)
        private set

    private var client: CefClient? = null

    @Volatile
    private var disposed = false

    @Volatile
    private var preparing = false

    /** Blocking initialization; call from an IO thread. */
    fun prepare() {
        if (disposed || preparing || browser != null) return
        preparing = true
        try {
            val app = EmbeddedBrowserEngine.getOrInit { status ->
                SwingUtilities.invokeLater { if (!disposed) statusText = status }
            }
            if (disposed) return
            val newClient = app.createClient()
            newClient.addDisplayHandler(object : CefDisplayHandlerAdapter() {
                override fun onAddressChange(b: CefBrowser?, frame: CefFrame?, url: String?) {
                    if (url.isNullOrBlank()) return
                    SwingUtilities.invokeLater { if (!disposed) currentUrl = url }
                }

                override fun onTitleChange(b: CefBrowser?, title: String?) {
                    SwingUtilities.invokeLater { if (!disposed) pageTitle = title.orEmpty() }
                }
            })
            newClient.addRequestHandler(object : CefRequestHandlerAdapter() {
                override fun onBeforeBrowse(
                    b: CefBrowser?,
                    frame: CefFrame?,
                    request: CefRequest?,
                    userGesture: Boolean,
                    isRedirect: Boolean
                ): Boolean {
                    val url = request?.url ?: return false
                    return runCatching { interceptUrl(url) }.getOrDefault(false)
                }

                override fun onOpenURLFromTab(
                    b: CefBrowser?,
                    frame: CefFrame?,
                    targetUrl: String?,
                    userGesture: Boolean
                ): Boolean {
                    val url = targetUrl ?: return true
                    if (runCatching { interceptUrl(url) }.getOrDefault(false)) return true
                    if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                        SwingUtilities.invokeLater { b?.loadURL(url) }
                    }
                    return true
                }
            })
            newClient.addLifeSpanHandler(object : CefLifeSpanHandlerAdapter() {
                override fun onBeforePopup(
                    b: CefBrowser?,
                    frame: CefFrame?,
                    targetUrl: String?,
                    targetFrameName: String?
                ): Boolean {
                    val url = targetUrl ?: return true
                    if (runCatching { interceptUrl(url) }.getOrDefault(false)) return true
                    if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                        SwingUtilities.invokeLater { b?.loadURL(url) }
                    }
                    return true
                }
            })
            newClient.addLoadHandler(object : CefLoadHandlerAdapter() {
                override fun onLoadingStateChange(
                    b: CefBrowser?,
                    loading: Boolean,
                    back: Boolean,
                    forward: Boolean
                ) {
                    SwingUtilities.invokeLater {
                        if (disposed) return@invokeLater
                        isLoading = loading
                        canGoBack = back
                        canGoForward = forward
                    }
                }

                override fun onLoadError(
                    b: CefBrowser?,
                    frame: CefFrame?,
                    errorCode: CefLoadHandler.ErrorCode?,
                    errorText: String?,
                    failedUrl: String?
                ) {
                    if (!failedUrl.isNullOrBlank()) {
                        com.example.util.RawConsoleLogger.info(
                            "Browser",
                            "Laadfout ${errorCode ?: ""}: ${errorText ?: ""} ($failedUrl)"
                        )
                    }
                }
            })
            client = newClient
            SwingUtilities.invokeAndWait {
                if (disposed) return@invokeAndWait
                try {
                    val newBrowser = newClient.createBrowser(initialUrl, false, false)
                    browser = newBrowser
                    currentUrl = initialUrl
                    ready = true
                    statusText = ""
                } catch (t: Throwable) {
                    errorMessage = friendlyError(t)
                }
            }
        } catch (t: Throwable) {
            val message = friendlyError(t)
            SwingUtilities.invokeLater { if (!disposed) errorMessage = message }
        } finally {
            preparing = false
        }
    }

    private fun friendlyError(t: Throwable): String =
        "De ingebouwde browser kon niet starten. ${t.message ?: t.javaClass.simpleName}"

    fun goBack() {
        browser?.goBack()
    }

    fun goForward() {
        browser?.goForward()
    }

    fun reload() {
        browser?.reload()
    }

    fun stop() {
        browser?.stopLoad()
    }

    fun loadUrl(url: String) {
        browser?.loadURL(url)
    }

    fun retry() {
        if (disposed || preparing) return
        runCatching { browser?.close(true) }
        browser = null
        client?.let { runCatching { it.dispose() } }
        client = null
        ready = false
        errorMessage = null
        isLoading = true
        statusText = "Ingebouwde browser wordt geladen..."
        Thread({ prepare() }, "agendaplus-browser-init").apply { isDaemon = true }.start()
    }

    fun dispose() {
        if (disposed) return
        disposed = true
        val b = browser
        val c = client
        browser = null
        client = null
        ready = false
        runCatching { b?.close(true) }
        runCatching { c?.dispose() }
    }
}

@Composable
fun EmbeddedBrowserView(
    controller: EmbeddedBrowserController,
    modifier: Modifier = Modifier,
    onOpenExternal: (String) -> Unit = { DesktopPlatform.openUrl(it) }
) {
    LaunchedEffect(controller) {
        withContext(Dispatchers.IO) { controller.prepare() }
    }
    DisposableEffect(controller) {
        onDispose { controller.dispose() }
    }

    Box(
        modifier = modifier.background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        val error = controller.errorMessage
        val browser = controller.browser
        when {
            error != null -> Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Ingebouwde browser niet beschikbaar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { controller.retry() }) {
                        Text("Opnieuw proberen")
                    }
                    OutlinedButton(
                        onClick = { onOpenExternal(controller.currentUrl.ifBlank { controller.initialUrl }) }
                    ) {
                        Text("Open in Windows-browser")
                    }
                }
            }

            browser == null || !controller.ready -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(32.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
                Text(
                    text = controller.statusText.ifBlank { "Ingebouwde browser wordt geladen..." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            else -> SwingPanel(
                modifier = Modifier.fillMaxSize(),
                background = Color.White,
                factory = {
                    JPanel(BorderLayout()).apply {
                        add(browser.uiComponent, BorderLayout.CENTER)
                    }
                }
            )
        }
    }
}

/** Shared browser toolbar: back, forward, reload, title, URL, custom actions and close. */
@Composable
fun EmbeddedBrowserToolbar(
    controller: EmbeddedBrowserController,
    title: String,
    subtitle: String,
    onClose: () -> Unit,
    closeContentDescription: String = "Sluiten",
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = { controller.goBack() }, enabled = controller.canGoBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Terug")
            }
            IconButton(onClick = { controller.goForward() }, enabled = controller.canGoForward) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Vooruit")
            }
            IconButton(
                onClick = { if (controller.isLoading && controller.browser != null) controller.stop() else controller.reload() },
                enabled = controller.browser != null
            ) {
                val loading = controller.isLoading && controller.browser != null
                Icon(
                    imageVector = if (loading) Icons.Default.Close else Icons.Default.Refresh,
                    contentDescription = if (loading) "Stoppen" else "Herladen"
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp, end = 6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            actions()
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = closeContentDescription)
            }
        }
    }
}
