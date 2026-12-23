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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import com.example.ui.theme.NothingBlack
import com.example.ui.theme.NothingOutline

private const val TITLE_BAR_HEIGHT_DP = 40
private const val DOUBLE_CLICK_TIMEOUT_MS = 400L
private const val DOUBLE_CLICK_MAX_DISTANCE = 24f
private const val TAP_MOVE_THRESHOLD = 12f

/**
 * In-app title bar for the undecorated desktop window.
 * It shows the Agenda+ logo, lets the user drag the window and provides the
 * minimize, maximize/restore and close controls.
 */
@Composable
fun WindowScope.AgendaWindowTitleBar(
    windowState: WindowState,
    onCloseRequest: () -> Unit
) {
    val nothingMode = isNothingOs
    val titleBarColor = if (nothingMode) NothingBlack else MaterialTheme.colorScheme.surfaceContainerLow
    val dividerColor = if (nothingMode) NothingOutline else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val isMaximized = windowState.placement == WindowPlacement.Maximized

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
                    .pointerInput(windowState) {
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
                                                windowState.placement = if (windowState.placement == WindowPlacement.Maximized) {
                                                    WindowPlacement.Floating
                                                } else {
                                                    WindowPlacement.Maximized
                                                }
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

                if (isMaximized) {
                    // A maximized window must not be moved by dragging it away.
                    Box(modifier = dragAreaModifier) {
                        WindowTitleBarBrand()
                    }
                } else {
                    WindowDraggableArea(modifier = dragAreaModifier) {
                        WindowTitleBarBrand()
                    }
                }

                WindowControlButton(
                    icon = Icons.Default.Remove,
                    contentDescription = "Minimaliseren",
                    testTag = "window_minimize",
                    onClick = { windowState.isMinimized = true }
                )
                WindowControlButton(
                    icon = if (isMaximized) Icons.Default.FilterNone else Icons.Default.CropSquare,
                    contentDescription = if (isMaximized) "Herstellen" else "Maximaliseren",
                    testTag = if (isMaximized) "window_restore" else "window_maximize",
                    onClick = {
                        windowState.placement = if (windowState.placement == WindowPlacement.Maximized) {
                            WindowPlacement.Floating
                        } else {
                            WindowPlacement.Maximized
                        }
                    }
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
