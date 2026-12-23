package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.AppThemeStyle
import com.example.ui.theme.LocalAppThemeStyle

val LocalHapticsEnabled = staticCompositionLocalOf { true }

/**
 * Desktop replacement for Android haptics: a safe no-op so calls never throw on Windows.
 */
@Stable
class AgendaHaptics(
    private val enabled: Boolean,
    private val themeStyle: AppThemeStyle
) {
    fun tick() = Unit
    fun confirm() = Unit
    fun celebrationOrAlert() = Unit
}

@Composable
fun rememberAgendaHaptics(): AgendaHaptics {
    val enabled = LocalHapticsEnabled.current
    val themeStyle = LocalAppThemeStyle.current
    return remember(enabled, themeStyle) { AgendaHaptics(enabled = enabled, themeStyle = themeStyle) }
}
