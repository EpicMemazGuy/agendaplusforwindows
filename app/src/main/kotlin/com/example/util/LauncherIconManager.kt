package com.example.util

import com.example.desktop.Context
import com.example.model.AppThemeStyle

/** Desktop no-op: Windows uses the packaged app icon. */
object LauncherIconManager {
    fun applyThemeIcon(context: Context, style: AppThemeStyle) = Unit
}
