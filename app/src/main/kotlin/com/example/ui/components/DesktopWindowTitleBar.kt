package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import com.example.ui.theme.NothingBlack
import com.example.ui.theme.NothingOutline
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.awt.Cursor
import java.awt.Dimension
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.Window
import kotlin.math.pow
import kotlin.math.roundToInt

private const val TITLE_BAR_HEIGHT_DP = 40
private const val DOUBLE_CLICK_TIMEOUT_MS = 400L
private const val DOUBLE_CLICK_MAX_DISTANCE = 24f
private const val TAP_MOVE_THRESHOLD = 12f
private const val WINDOW_ANIMATION_STEP_MS = 15L

private const val RESIZE_EDGE_DP = 6
private const val RESIZE_CORNER_DP = 14
private const val EDGE_LEFT = 0x0001
private const val EDGE_TOP = 0x0010
private const val EDGE_RIGHT = 0x0100
private const val EDGE_BOTTOM = 0x1000

enum class DesktopWindowMode {
    WINDOWED,
    MAXIMIZED,
    FULLSCREEN
}

@Stable
class DesktopWindowChromeState internal constructor(
    private val windowState: WindowState,
    private val scope: CoroutineScope
) {
    private var window: ComposeWindow? = null
    private var animationJob: Job? = null
    private var animationGeneration = 0
    private var normalBounds: Rectangle? = null
    private var modeBeforeFullscreen = DesktopWindowMode.WINDOWED

    var mode by mutableStateOf(DesktopWindowMode.WINDOWED)
        private set
    var isAnimating by mutableStateOf(false)
        private set

    val isMaximized: Boolean get() = mode == DesktopWindowMode.MAXIMIZED
    val isFullscreen: Boolean get() = mode == DesktopWindowMode.FULLSCREEN

    fun attach(comp: ComposeWindow) {
        window = comp
        if (normalBounds == null) normalBounds = comp.bounds
    }

    fun detach() {
        animationGeneration++
        animationJob?.cancel()
        animationJob = null
        isAnimating = false
        window = null
    }

    fun minimize() {
        windowState.isMinimized = true
    }

    fun toggleMaximize() {
        val w = window ?: return
        when (mode) {
            DesktopWindowMode.WINDOWED -> {
                normalBounds = w.bounds
                mode = DesktopWindowMode.MAXIMIZED
                animateTo(maximizedBounds(w), durationMillis = 260)
            }
            DesktopWindowMode.MAXIMIZED -> {
                mode = DesktopWindowMode.WINDOWED
                animateTo(normalBounds ?: w.bounds, durationMillis = 260)
            }
            DesktopWindowMode.FULLSCREEN -> {
                mode = DesktopWindowMode.WINDOWED
                animateTo(normalBounds ?: w.bounds, durationMillis = 260)
            }
        }
    }

    fun toggleFullscreen() {
        val w = window ?: return
        if (mode == DesktopWindowMode.FULLSCREEN) {
            val targetMode = if (modeBeforeFullscreen == DesktopWindowMode.MAXIMIZED) {
                DesktopWindowMode.MAXIMIZED
            } else {
                DesktopWindowMode.WINDOWED
            }
            mode = targetMode
            val target = if (targetMode == DesktopWindowMode.MAXIMIZED) {
                maximizedBounds(w)
            } else {
                normalBounds ?: w.bounds
            }
            animateTo(target, durationMillis = 280)
        } else {
            if (mode == DesktopWindowMode.WINDOWED) normalBounds = w.bounds
            modeBeforeFullscreen = mode
            mode = DesktopWindowMode.FULLSCREEN
            animateTo(fullscreenBounds(w), durationMillis = 280)
        }
    }

    fun exitFullscreen() {
        if (isFullscreen) toggleFullscreen()
    }

    private fun animateTo(target: Rectangle, durationMillis: Long) {
        val w = window ?: return
        animationJob?.cancel()
        val generation = ++animationGeneration
        val start = w.bounds
        if (start == target) {
            isAnimating = false
            return
        }
        isAnimating = true
        animationJob = scope.launch {
            val startNanos = System.nanoTime()
            val durationNanos = durationMillis * 1_000_000L
            try {
                while (isActive) {
                    val fraction = ((System.nanoTime() - startNanos).toDouble() / durationNanos).coerceIn(0.0, 1.0)
                    val eased = easeOutCubic(fraction)
                    w.bounds = Rectangle(
                        lerpInt(start.x, target.x, eased),
                        lerpInt(start.y, target.y, eased),
                        lerpInt(start.width, target.width, eased).coerceAtLeast(1),
                        lerpInt(start.height, target.height, eased).coerceAtLeast(1)
                    )
                    if (fraction >= 1.0) break
                    delay(WINDOW_ANIMATION_STEP_MS)
                }
            } finally {
                if (generation == animationGeneration) {
                    w.bounds = target
                    isAnimating = false
                }
            }
        }
    }

    private fun maximizedBounds(w: ComposeWindow): Rectangle {
        val gc = w.graphicsConfiguration ?: return w.bounds
        val screen = gc.bounds
        val insets = runCatching { Toolkit.getDefaultToolkit().getScreenInsets(gc) }.getOrNull()
        return if (insets != null) {
            Rectangle(
                screen.x + insets.left,
                screen.y + insets.top,
                (screen.width - insets.left - insets.right).coerceAtLeast(480),
                (screen.height - insets.top - insets.bottom).coerceAtLeast(320)
            )
        } else {
            screen
        }
    }

    private fun fullscreenBounds(w: ComposeWindow): Rectangle =
        w.graphicsConfiguration?.bounds ?: w.bounds

    private fun easeOutCubic(t: Double): Double = 1.0 - (1.0 - t).pow(3)

    private fun lerpInt(start: Int, end: Int, fraction: Double): Int =
        (start + (end - start) * fraction).roundToInt()
}

@Composable
fun rememberDesktopWindowChromeState(windowState: WindowState): DesktopWindowChromeState {
    val scope = rememberCoroutineScope()
    return remember(windowState, scope) { DesktopWindowChromeState(windowState, scope) }
}

/**
 * In-app title bar for the undecorated desktop window.
 * It shows the Agenda+ logo, lets the user drag the window and provides the
 * minimize, maximize/restore and close controls.
 */
@Composable
fun WindowScope.AgendaWindowTitleBar(
    chromeState: DesktopWindowChromeState,
    onCloseRequest: () -> Unit
) {
    val nothingMode = isNothingOs
    val titleBarColor = if (nothingMode) NothingBlack else MaterialTheme.colorScheme.surfaceContainerLow
    val dividerColor = if (nothingMode) NothingOutline else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val isMaximized = chromeState.isMaximized
    val canDrag = !isMaximized && !chromeState.isFullscreen && !chromeState.isAnimating

    Surface(
        color = titleBarColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_window_title_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TITLE_BAR_HEIGHT_DP.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dragAreaModifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(chromeState) {
                        var primaryDown = false
                        var downPosition = Offset.Zero
                        var moved = false
                        var lastTapTime = 0L
                        var lastTapPosition = Offset.Zero
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                val change = event.changes.firstOrNull() ?: continue
                                when (event.type) {
                                    PointerEventType.Press -> {
                                        primaryDown = event.buttons.isPrimaryPressed
                                        downPosition = change.position
                                        moved = false
                                    }
                                    PointerEventType.Move -> {
                                        if (primaryDown && (change.position - downPosition).getDistance() > TAP_MOVE_THRESHOLD) {
                                            moved = true
                                        }
                                    }
                                    PointerEventType.Release -> {
                                        if (primaryDown && !moved) {
                                            val now = System.currentTimeMillis()
                                            val isDoubleTap = now - lastTapTime <= DOUBLE_CLICK_TIMEOUT_MS &&
                                                (change.position - lastTapPosition).getDistance() <= DOUBLE_CLICK_MAX_DISTANCE
                                            if (isDoubleTap) {
                                                chromeState.toggleMaximize()
                                                lastTapTime = 0L
                                            } else {
                                                lastTapTime = now
                                                lastTapPosition = change.position
                                            }
                                        }
                                        primaryDown = false
                                        moved = false
                                    }
                                }
                            }
                        }
                    }
                    .testTag("window_titlebar_drag_area")

                if (canDrag) {
                    WindowDraggableArea(modifier = dragAreaModifier) {
                        WindowTitleBarBrand()
                    }
                } else {
                    Box(modifier = dragAreaModifier) {
                        WindowTitleBarBrand()
                    }
                }

                WindowControlButton(
                    icon = Icons.Default.Remove,
                    contentDescription = "Minimaliseren",
                    testTag = "window_minimize",
                    onClick = { chromeState.minimize() }
                )
                WindowControlButton(
                    icon = if (isMaximized) Icons.Default.FilterNone else Icons.Default.CropSquare,
                    contentDescription = if (isMaximized) "Herstellen" else "Maximaliseren",
                    testTag = if (isMaximized) "window_restore" else "window_maximize",
                    onClick = { chromeState.toggleMaximize() }
                )
                WindowControlButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Sluiten",
                    testTag = "window_close",
                    isClose = true,
                    onClick = onCloseRequest
                )
            }
            HorizontalDivider(color = dividerColor, thickness = 1.dp)
        }
    }
}

@Composable
private fun WindowTitleBarBrand() {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AgendaPlusLogo(size = 22.dp)
        Text(
            text = "Agenda+",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun WindowControlButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    isClose: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val background = when {
        isClose && hovered -> Color(0xFFC42B1C)
        hovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val foreground = if (isClose && hovered) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(46.dp)
            .background(background)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.width(16.dp).height(16.dp)
        )
    }
}

/** Edge and corner resize handles for the undecorated window. */
@Composable
fun WindowResizeOverlay(
    window: Window,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    Box(modifier = modifier) {
        ResizeHandle(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(RESIZE_EDGE_DP.dp)
                .padding(vertical = RESIZE_CORNER_DP.dp),
            window = window,
            sides = EDGE_LEFT,
            cursor = Cursor.W_RESIZE_CURSOR
        )
        ResizeHandle(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(RESIZE_EDGE_DP.dp)
                .padding(vertical = RESIZE_CORNER_DP.dp),
            window = window,
            sides = EDGE_RIGHT,
            cursor = Cursor.E_RESIZE_CURSOR
        )
        ResizeHandle(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(RESIZE_EDGE_DP.dp)
                .padding(horizontal = RESIZE_CORNER_DP.dp),
            window = window,
            sides = EDGE_TOP,
            cursor = Cursor.N_RESIZE_CURSOR
        )
        ResizeHandle(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(RESIZE_EDGE_DP.dp)
                .padding(horizontal = RESIZE_CORNER_DP.dp),
            window = window,
            sides = EDGE_BOTTOM,
            cursor = Cursor.S_RESIZE_CURSOR
        )
        ResizeHandle(
            modifier = Modifier.align(Alignment.TopStart).size(RESIZE_CORNER_DP.dp),
            window = window,
            sides = EDGE_LEFT or EDGE_TOP,
            cursor = Cursor.NW_RESIZE_CURSOR
        )
        ResizeHandle(
            modifier = Modifier.align(Alignment.TopEnd).size(RESIZE_CORNER_DP.dp),
            window = window,
            sides = EDGE_RIGHT or EDGE_TOP,
            cursor = Cursor.NE_RESIZE_CURSOR
        )
        ResizeHandle(
            modifier = Modifier.align(Alignment.BottomStart).size(RESIZE_CORNER_DP.dp),
            window = window,
            sides = EDGE_LEFT or EDGE_BOTTOM,
            cursor = Cursor.SW_RESIZE_CURSOR
        )
        ResizeHandle(
            modifier = Modifier.align(Alignment.BottomEnd).size(RESIZE_CORNER_DP.dp),
            window = window,
            sides = EDGE_RIGHT or EDGE_BOTTOM,
            cursor = Cursor.SE_RESIZE_CURSOR
        )
    }
}

@Composable
private fun ResizeHandle(
    modifier: Modifier,
    window: Window,
    sides: Int,
    cursor: Int
) {
    Box(
        modifier = modifier
            .pointerHoverIcon(PointerIcon(Cursor(cursor)))
            .pointerInput(window, sides) {
                var resizing = false
                var initialPointer = Point()
                var initialBounds = Rectangle()
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        val pointer = MouseInfo.getPointerInfo()?.location
                        val primaryPressed = event.buttons.isPrimaryPressed
                        if (primaryPressed && !change.previousPressed && pointer != null) {
                            initialPointer = Point(pointer)
                            initialBounds = window.bounds
                            resizing = true
                        }
                        if (!primaryPressed || pointer == null) {
                            resizing = false
                        }
                        if (resizing && event.type == PointerEventType.Move && pointer != null) {
                            window.bounds = resizedBounds(
                                initial = initialBounds,
                                start = initialPointer,
                                current = pointer,
                                sides = sides,
                                minimum = window.minimumSize
                            )
                            change.consume()
                        }
                    }
                }
            }
    )
}

private fun resizedBounds(
    initial: Rectangle,
    start: Point,
    current: Point,
    sides: Int,
    minimum: Dimension
): Rectangle {
    val minWidth = minimum.width.coerceAtLeast(320)
    val minHeight = minimum.height.coerceAtLeast(240)
    val diffX = current.x - start.x
    val diffY = current.y - start.y
    var x = initial.x
    var y = initial.y
    var width = initial.width
    var height = initial.height

    if (sides and EDGE_LEFT != 0) {
        width = (initial.width - diffX).coerceAtLeast(minWidth)
        x = initial.x + initial.width - width
    } else if (sides and EDGE_RIGHT != 0) {
        width = (initial.width + diffX).coerceAtLeast(minWidth)
    }
    if (sides and EDGE_TOP != 0) {
        height = (initial.height - diffY).coerceAtLeast(minHeight)
        y = initial.y + initial.height - height
    } else if (sides and EDGE_BOTTOM != 0) {
        height = (initial.height + diffY).coerceAtLeast(minHeight)
    }
    return Rectangle(x, y, width, height)
}
