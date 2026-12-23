package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.model.AppThemeStyle
import com.example.model.AxolaCustomTheme
import com.example.model.DarkModePreference
import com.example.model.MetroAccent

val LocalAppThemeStyle = staticCompositionLocalOf { AppThemeStyle.STANDARD }
val LocalDarkThemeActive = staticCompositionLocalOf { false }
val LocalMetroAccent = staticCompositionLocalOf { MetroAccent.COBALT }
val LocalAxolaCustomTheme = staticCompositionLocalOf { AxolaCustomTheme() }

private val DarkColorScheme = darkColorScheme(
    primary = NavyPrimaryDark,
    onPrimary = NavyOnPrimaryDark,
    primaryContainer = NavyPrimaryContainerDark,
    onPrimaryContainer = NavyOnPrimaryContainerDark,
    secondary = NavySecondaryDark,
    onSecondary = NavyOnSecondaryDark,
    secondaryContainer = NavySecondaryContainerDark,
    onSecondaryContainer = NavyOnSecondaryContainerDark,
    tertiary = NavyTertiaryDark,
    onTertiary = NavyOnTertiaryDark,
    tertiaryContainer = NavyTertiaryContainerDark,
    onTertiaryContainer = NavyOnTertiaryContainerDark,
    surface = NavySurfaceDark,
    onSurface = NavyOnSurfaceDark,
    surfaceVariant = NavySurfaceVariantDark,
    onSurfaceVariant = NavyOnSurfaceVariantDark,
    surfaceContainerLowest = NavySurfaceContainerLowestDark,
    surfaceContainerLow = NavySurfaceContainerLowDark,
    surfaceContainer = NavySurfaceContainerDark,
    surfaceContainerHigh = NavySurfaceContainerHighDark,
    surfaceContainerHighest = NavySurfaceContainerHighestDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimaryLight,
    onPrimary = NavyOnPrimaryLight,
    primaryContainer = NavyPrimaryContainerLight,
    onPrimaryContainer = NavyOnPrimaryContainerLight,
    secondary = NavySecondaryLight,
    onSecondary = NavyOnSecondaryLight,
    secondaryContainer = NavySecondaryContainerLight,
    onSecondaryContainer = NavyOnSecondaryContainerLight,
    tertiary = NavyTertiaryLight,
    onTertiary = NavyOnTertiaryLight,
    tertiaryContainer = NavyTertiaryContainerLight,
    onTertiaryContainer = NavyOnTertiaryContainerLight,
    surface = NavySurfaceLight,
    onSurface = NavyOnSurfaceLight,
    surfaceVariant = NavySurfaceVariantLight,
    onSurfaceVariant = NavyOnSurfaceVariantLight,
    surfaceContainerLowest = NavySurfaceContainerLowestLight,
    surfaceContainerLow = NavySurfaceContainerLowLight,
    surfaceContainer = NavySurfaceContainerLight,
    surfaceContainerHigh = NavySurfaceContainerHighLight,
    surfaceContainerHighest = NavySurfaceContainerHighestLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val NothingOsColorScheme = darkColorScheme(
    primary = NothingWhite,
    onPrimary = NothingBlack,
    primaryContainer = NothingMatteElevated,
    onPrimaryContainer = NothingWhite,
    secondary = NothingAsh,
    onSecondary = NothingBlack,
    secondaryContainer = NothingMatteHighest,
    onSecondaryContainer = NothingWhite,
    tertiary = NothingRed,
    onTertiary = NothingWhite,
    tertiaryContainer = NothingRedContainer,
    onTertiaryContainer = NothingOnRedContainer,
    background = NothingBlack,
    onBackground = NothingWhite,
    surface = NothingBlack,
    onSurface = NothingWhite,
    surfaceVariant = NothingMatteElevated,
    onSurfaceVariant = NothingAsh,
    outline = NothingOutline,
    outlineVariant = NothingOutline,
    surfaceContainerLowest = NothingBlack,
    surfaceContainerLow = NothingSurfaceLow,
    surfaceContainer = NothingMatteGrey,
    surfaceContainerHigh = NothingMatteElevated,
    surfaceContainerHighest = NothingMatteHighest,
    error = NothingRed,
    onError = NothingWhite,
    errorContainer = NothingRedContainer,
    onErrorContainer = NothingOnRedContainer
)

private fun metroColorScheme(
    accent: MetroAccent,
    isDark: Boolean
): ColorScheme {
    val primaryAccent = Color(accent.colorHex)
    return if (isDark) {
        darkColorScheme(
            primary = primaryAccent,
            onPrimary = Color.White,
            primaryContainer = primaryAccent,
            onPrimaryContainer = Color.White,
            secondary = primaryAccent,
            onSecondary = Color.White,
            secondaryContainer = MetroTileElevatedDark,
            onSecondaryContainer = Color.White,
            tertiary = MetroEmerald,
            onTertiary = Color.White,
            tertiaryContainer = MetroTileElevatedDark,
            onTertiaryContainer = Color.White,
            background = MetroBlack,
            onBackground = Color.White,
            surface = MetroBlack,
            onSurface = Color.White,
            surfaceVariant = MetroTileElevatedDark,
            onSurfaceVariant = Color(0xFFB3B3B3),
            outline = Color(0xFF333333),
            outlineVariant = Color(0xFF262626),
            surfaceContainerLowest = MetroBlack,
            surfaceContainerLow = MetroTileDark,
            surfaceContainer = MetroTileDark,
            surfaceContainerHigh = MetroTileElevatedDark,
            surfaceContainerHighest = Color(0xFF333333),
            error = MetroCrimson,
            onError = Color.White,
            errorContainer = MetroCrimson,
            onErrorContainer = Color.White
        )
    } else {
        lightColorScheme(
            primary = primaryAccent,
            onPrimary = Color.White,
            primaryContainer = primaryAccent,
            onPrimaryContainer = Color.White,
            secondary = primaryAccent,
            onSecondary = Color.White,
            secondaryContainer = MetroTileElevatedLight,
            onSecondaryContainer = Color(0xFF111111),
            tertiary = MetroEmerald,
            onTertiary = Color.White,
            tertiaryContainer = MetroTileElevatedLight,
            onTertiaryContainer = Color(0xFF111111),
            background = MetroWhite,
            onBackground = Color(0xFF111111),
            surface = MetroWhite,
            onSurface = Color(0xFF111111),
            surfaceVariant = MetroTileElevatedLight,
            onSurfaceVariant = Color(0xFF555555),
            outline = Color(0xFFCCCCCC),
            outlineVariant = Color(0xFFDADADA),
            surfaceContainerLowest = MetroWhite,
            surfaceContainerLow = MetroTileLight,
            surfaceContainer = MetroTileLight,
            surfaceContainerHigh = MetroTileElevatedLight,
            surfaceContainerHighest = Color(0xFFD6D6D6),
            error = MetroCrimson,
            onError = Color.White,
            errorContainer = MetroCrimson,
            onErrorContainer = Color.White
        )
    }
}

private fun iosLiquidGlassColorScheme(isDark: Boolean): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = IosBlue,
            onPrimary = Color.White,
            primaryContainer = IosBlue.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFD8ECFF),
            secondary = IosOrange,
            onSecondary = Color.Black,
            secondaryContainer = IosOrange.copy(alpha = 0.20f),
            onSecondaryContainer = Color(0xFFFFE5BA),
            tertiary = IosGreen,
            onTertiary = Color.Black,
            tertiaryContainer = IosGreen.copy(alpha = 0.20f),
            onTertiaryContainer = Color(0xFFD2F8DC),
            background = IosDarkCanvas,
            onBackground = Color.White,
            surface = IosDarkCanvas,
            onSurface = Color.White,
            surfaceVariant = IosDarkElevated,
            onSurfaceVariant = Color(0xFFAEAEB2),
            outline = IosDarkDivider,
            outlineVariant = IosDarkDivider,
            surfaceContainerLowest = IosDarkCanvas,
            surfaceContainerLow = IosDarkCard,
            surfaceContainer = IosDarkCard,
            surfaceContainerHigh = IosDarkElevated,
            surfaceContainerHighest = IosDarkHighest,
            error = IosRed,
            onError = Color.White,
            errorContainer = IosRed.copy(alpha = 0.22f),
            onErrorContainer = Color(0xFFFFD8D4)
        )
    } else {
        lightColorScheme(
            primary = IosBlueLight,
            onPrimary = Color.White,
            primaryContainer = IosBlueLight.copy(alpha = 0.13f),
            onPrimaryContainer = Color(0xFF003B7A),
            secondary = IosOrangeLight,
            onSecondary = Color.White,
            secondaryContainer = IosOrange.copy(alpha = 0.16f),
            onSecondaryContainer = Color(0xFF5C3400),
            tertiary = IosGreenLight,
            onTertiary = Color.White,
            tertiaryContainer = IosGreen.copy(alpha = 0.16f),
            onTertiaryContainer = Color(0xFF0A471A),
            background = IosLightCanvas,
            onBackground = Color(0xFF000000),
            surface = IosLightCanvas,
            onSurface = Color(0xFF000000),
            surfaceVariant = IosLightElevated,
            onSurfaceVariant = Color(0xFF636366),
            outline = IosLightDivider,
            outlineVariant = IosLightDivider,
            surfaceContainerLowest = IosLightCard,
            surfaceContainerLow = IosLightCard,
            surfaceContainer = IosLightCard,
            surfaceContainerHigh = IosLightElevated,
            surfaceContainerHighest = IosLightHighest,
            error = IosRedLight,
            onError = Color.White,
            errorContainer = IosRed.copy(alpha = 0.14f),
            onErrorContainer = Color(0xFF6E000A)
        )
    }
}

/**
 * Desktop Material You: reads the Windows 11 system accent color from
 * HKCU\Software\Microsoft\Windows\DWM\AccentColor and falls back to Agenda+ blue.
 */
object DesktopAccent {
    private const val FALLBACK_ARGB = 0xFF3B82F6.toInt()

    val systemAccentArgb: Int by lazy {
        runCatching {
            if (!System.getProperty("os.name").lowercase().contains("win")) return@runCatching null
            val process = ProcessBuilder(
                "reg", "query", "HKCU\\Software\\Microsoft\\Windows\\DWM", "/v", "AccentColor"
            ).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor()
            val hex = Regex("AccentColor\\s+REG_DWORD\\s+0x([0-9a-fA-F]+)")
                .find(output)?.groupValues?.getOrNull(1) ?: return@runCatching null
            val abgr = hex.toLong(16).toInt()
            // DWM stores AccentColor as 0xAABBGGRR.
            val r = abgr and 0xFF
            val g = (abgr shr 8) and 0xFF
            val b = (abgr shr 16) and 0xFF
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }.getOrNull() ?: FALLBACK_ARGB
    }
}

/** Generates a full Material 3 tonal scheme from a single seed color on the JVM. */
internal fun desktopDynamicColorScheme(accentArgb: Int, isDark: Boolean): ColorScheme {
    val seed = Color(accentArgb)
    return if (isDark) {
        val primary = lerp(seed, Color.White, 0.30f)
        val secondary = lerp(seed, Color(0xFF9ECBFF), 0.35f)
        val tertiary = lerp(seed, Color(0xFF7CF0E0), 0.35f)
        val baseCard = Color(0xFF171E2E)
        darkColorScheme(
            primary = primary,
            onPrimary = contrastColorFor(primary),
            primaryContainer = lerp(baseCard, primary, 0.30f),
            onPrimaryContainer = Color(0xFFE8F0FF),
            secondary = secondary,
            onSecondary = contrastColorFor(secondary),
            secondaryContainer = lerp(baseCard, secondary, 0.24f),
            onSecondaryContainer = Color(0xFFE8F0FF),
            tertiary = tertiary,
            onTertiary = contrastColorFor(tertiary),
            tertiaryContainer = lerp(baseCard, tertiary, 0.24f),
            onTertiaryContainer = Color(0xFFE6FFFB),
            background = Color(0xFF0E1320),
            onBackground = Color(0xFFE9EDF5),
            surface = Color(0xFF0E1320),
            onSurface = Color(0xFFE9EDF5),
            surfaceVariant = lerp(baseCard, primary, 0.10f),
            onSurfaceVariant = Color(0xFFAEB7C8),
            outline = lerp(Color(0xFF2A3345), primary, 0.20f),
            outlineVariant = Color(0xFF222A3A),
            surfaceContainerLowest = Color(0xFF0A0F1A),
            surfaceContainerLow = lerp(Color(0xFF121A2A), primary, 0.07f),
            surfaceContainer = lerp(Color(0xFF151D2E), primary, 0.09f),
            surfaceContainerHigh = lerp(Color(0xFF1A2335), primary, 0.11f),
            surfaceContainerHighest = lerp(Color(0xFF202A3D), primary, 0.13f),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
        )
    } else {
        val primary = lerp(seed, Color(0xFF0B2550), 0.22f)
        val secondary = lerp(seed, Color(0xFF1E5E9C), 0.30f)
        val tertiary = lerp(seed, Color(0xFF007A70), 0.35f)
        val canvas = lerp(Color(0xFFF7F9FC), seed, 0.025f)
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = lerp(Color.White, seed, 0.20f),
            onPrimaryContainer = Color(0xFF0B1C36),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(Color.White, seed, 0.14f),
            onSecondaryContainer = Color(0xFF18202C),
            tertiary = tertiary,
            onTertiary = Color.White,
            tertiaryContainer = lerp(Color.White, seed, 0.12f),
            onTertiaryContainer = Color(0xFF092238),
            background = canvas,
            onBackground = Color(0xFF101318),
            surface = canvas,
            onSurface = Color(0xFF101318),
            surfaceVariant = lerp(Color(0xFFE9EEF7), seed, 0.08f),
            onSurfaceVariant = Color(0xFF4B5565),
            outline = Color(0xFFC3CBD8),
            outlineVariant = Color(0xFFD8DEE8),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainer = Color.White,
            surfaceContainerHigh = lerp(Color(0xFFF0F4FA), seed, 0.05f),
            surfaceContainerHighest = lerp(Color(0xFFE4EAF4), seed, 0.07f),
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )
    }
}

private fun oneUiColorScheme(
    accentArgb: Int,
    isDark: Boolean
): ColorScheme {
    val dynamicBase = desktopDynamicColorScheme(accentArgb, isDark)

    return if (isDark) {
        val primary = dynamicBase.primary
        val secondary = dynamicBase.secondary
        val tertiary = dynamicBase.tertiary
        val cardSurface = lerp(OneUiDarkCardBase, primary, 0.05f)
        val elevatedSurface = lerp(OneUiDarkElevatedBase, primary, 0.07f)
        val highestSurface = lerp(OneUiDarkHighestBase, primary, 0.09f)
        val onSurfacePrimary = Color(0xFFF5F6FA)

        darkColorScheme(
            primary = primary,
            onPrimary = Color.Black,
            primaryContainer = lerp(OneUiDarkCardBase, primary, 0.22f),
            onPrimaryContainer = Color.White,
            secondary = secondary,
            onSecondary = Color.Black,
            secondaryContainer = lerp(OneUiDarkCardBase, secondary, 0.18f),
            onSecondaryContainer = Color(0xFFF2F4F8),
            tertiary = tertiary,
            onTertiary = Color.Black,
            tertiaryContainer = lerp(OneUiDarkCardBase, tertiary, 0.20f),
            onTertiaryContainer = Color.White,
            background = Color.Black,
            onBackground = onSurfacePrimary,
            surface = Color.Black,
            onSurface = onSurfacePrimary,
            surfaceVariant = elevatedSurface,
            onSurfaceVariant = onSurfacePrimary.copy(alpha = 0.65f),
            outline = OneUiDividerDark,
            outlineVariant = OneUiDividerDark,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = cardSurface,
            surfaceContainer = cardSurface,
            surfaceContainerHigh = elevatedSurface,
            surfaceContainerHighest = highestSurface,
            error = OneUiErrorRedDark,
            onError = Color.Black,
            errorContainer = Color(0xFF3A1214),
            onErrorContainer = Color(0xFFFFD9D6)
        )
    } else {
        val primary = dynamicBase.primary
        val secondary = dynamicBase.secondary
        val tertiary = dynamicBase.tertiary
        val lightCanvas = lerp(OneUiLightCanvasBase, primary, 0.025f)
        val elevatedTint = lerp(OneUiLightElevatedTintBase, primary, 0.04f)
        val highestTint = lerp(OneUiLightHighestTintBase, primary, 0.06f)
        val onSurfacePrimary = Color(0xFF101318)

        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = lerp(Color.White, primary, 0.13f),
            onPrimaryContainer = Color(0xFF0B1C36),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(Color.White, secondary, 0.11f),
            onSecondaryContainer = Color(0xFF18202C),
            tertiary = tertiary,
            onTertiary = Color.White,
            tertiaryContainer = lerp(Color.White, tertiary, 0.13f),
            onTertiaryContainer = Color(0xFF092238),
            background = lightCanvas,
            onBackground = onSurfacePrimary,
            surface = lightCanvas,
            onSurface = onSurfacePrimary,
            surfaceVariant = elevatedTint,
            onSurfaceVariant = onSurfacePrimary.copy(alpha = 0.65f),
            outline = OneUiDividerLight,
            outlineVariant = OneUiDividerLight,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainer = Color.White,
            surfaceContainerHigh = elevatedTint,
            surfaceContainerHighest = highestTint,
            error = OneUiErrorRedLight,
            onError = Color.White,
            errorContainer = Color(0xFFFFE5E3),
            onErrorContainer = Color(0xFF690005)
        )
    }
}

private fun contrastColorFor(bg: Color): Color {
    val luminance = (0.299f * bg.red) + (0.587f * bg.green) + (0.114f * bg.blue)
    return if (luminance > 0.60f) Color(0xFF101318) else Color.White
}

internal fun axolaCustomColorScheme(custom: AxolaCustomTheme): ColorScheme {
    val bgSpec = custom.backgroundStyle
    val isDark = bgSpec.isDark
    val canvas = Color(bgSpec.canvasArgb)
    val card = Color(bgSpec.cardArgb)
    val elevated = Color(bgSpec.elevatedArgb)
    val primary = Color(custom.primaryColorArgb)
    val secondary = Color(custom.secondaryColorArgb)
    val onBg = if (isDark) Color(0xFFF5F7FA) else Color(0xFF101318)
    val onBgMuted = if (isDark) Color(0xFFA7B0C0) else Color(0xFF566070)
    val primaryContainer = lerp(card, primary, if (isDark) 0.24f else 0.16f)
    val secondaryContainer = lerp(card, secondary, if (isDark) 0.24f else 0.16f)
    val outlineColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFD0D7E2)

    return if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = contrastColorFor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = Color.White,
            secondary = secondary,
            onSecondary = contrastColorFor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = Color.White,
            tertiary = secondary,
            onTertiary = contrastColorFor(secondary),
            tertiaryContainer = secondaryContainer,
            onTertiaryContainer = Color.White,
            background = canvas,
            onBackground = onBg,
            surface = canvas,
            onSurface = onBg,
            surfaceVariant = elevated,
            onSurfaceVariant = onBgMuted,
            outline = outlineColor,
            outlineVariant = outlineColor.copy(alpha = 0.7f),
            surfaceContainerLowest = canvas,
            surfaceContainerLow = card,
            surfaceContainer = card,
            surfaceContainerHigh = elevated,
            surfaceContainerHighest = lerp(elevated, primary, 0.08f),
            error = Color(0xFFFF5C5C),
            onError = Color.Black,
            errorContainer = Color(0xFF3E1216),
            onErrorContainer = Color(0xFFFFD8D6)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = contrastColorFor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = Color(0xFF101318),
            secondary = secondary,
            onSecondary = contrastColorFor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = Color(0xFF101318),
            tertiary = secondary,
            onTertiary = contrastColorFor(secondary),
            tertiaryContainer = secondaryContainer,
            onTertiaryContainer = Color(0xFF101318),
            background = canvas,
            onBackground = onBg,
            surface = canvas,
            onSurface = onBg,
            surfaceVariant = elevated,
            onSurfaceVariant = onBgMuted,
            outline = outlineColor,
            outlineVariant = outlineColor.copy(alpha = 0.8f),
            surfaceContainerLowest = card,
            surfaceContainerLow = card,
            surfaceContainer = card,
            surfaceContainerHigh = elevated,
            surfaceContainerHighest = lerp(elevated, primary, 0.08f),
            error = Color(0xFFD32F2F),
            onError = Color.White,
            errorContainer = Color(0xFFFFE4E2),
            onErrorContainer = Color(0xFF690005)
        )
    }
}

@Composable
fun AgendaPlusTheme(
    appThemeStyle: AppThemeStyle = AppThemeStyle.STANDARD,
    darkModePreference: DarkModePreference = DarkModePreference.SYSTEM,
    metroAccent: MetroAccent = MetroAccent.COBALT,
    axolaCustomTheme: AxolaCustomTheme = AxolaCustomTheme(),
    systemDarkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemAccent = DesktopAccent.systemAccentArgb
    val isNothing = appThemeStyle == AppThemeStyle.NOTHING_OS
    val isOneUi = appThemeStyle == AppThemeStyle.ONE_UI
    val isMetro = appThemeStyle == AppThemeStyle.WINDOWS_PHONE
    val isIos = appThemeStyle == AppThemeStyle.IOS_LIQUID_GLASS
    val isAxola = appThemeStyle == AppThemeStyle.AXOLA_CUSTOM

    val effectiveDark = when {
        isNothing -> true
        isAxola -> axolaCustomTheme.backgroundStyle.isDark
        darkModePreference == DarkModePreference.LIGHT -> false
        darkModePreference == DarkModePreference.DARK -> true
        else -> systemDarkTheme
    }

    val colorScheme = when {
        isNothing -> NothingOsColorScheme
        isOneUi -> oneUiColorScheme(accentArgb = systemAccent, isDark = effectiveDark)
        isMetro -> metroColorScheme(accent = metroAccent, isDark = effectiveDark)
        isIos -> iosLiquidGlassColorScheme(isDark = effectiveDark)
        isAxola -> axolaCustomColorScheme(axolaCustomTheme)
        dynamicColor -> desktopDynamicColorScheme(accentArgb = systemAccent, isDark = effectiveDark)
        effectiveDark -> DarkColorScheme
        else -> LightColorScheme
    }

    val typography = when {
        isNothing -> NothingOsTypography
        isOneUi -> OneUiTypography
        isMetro -> MetroTypography
        isIos -> IosLiquidGlassTypography
        isAxola -> axolaTypography(axolaCustomTheme.typographyStyle)
        else -> Typography
    }

    CompositionLocalProvider(
        LocalAppThemeStyle provides appThemeStyle,
        LocalDarkThemeActive provides effectiveDark,
        LocalMetroAccent provides metroAccent,
        LocalAxolaCustomTheme provides axolaCustomTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
