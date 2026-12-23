package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.AppTab
import com.example.ui.theme.LocalDarkThemeActive
import com.example.ui.theme.NothingBlack
import com.example.ui.theme.NothingOutline

/**
 * Windows desktop sidebar: replaces the Android bottom navigation bar. Can be expanded
 * (204dp, default) or compact (72dp) and hosts the logo, status/weather pill, main tabs
 * and quick actions (sync, theme, settings, profile).
 */
@Composable
fun AppDesktopSidebar(
    currentTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    compact: Boolean,
    onToggleCompact: () -> Unit,
    weatherText: String?,
    syncStatusText: String?,
    isSyncing: Boolean,
    themeLabel: String,
    onSyncNow: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAgendaHaptics()
    val nothingMode = isNothingOs
    val iosMode = isIosLiquidGlass
    val isDark = LocalDarkThemeActive.current
    val sidebarColor = if (nothingMode) NothingBlack else MaterialTheme.colorScheme.surfaceContainerLow
    val dividerColor = if (nothingMode) NothingOutline else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    val navItems = listOf(
        NavItem(
            tab = AppTab.TODAY,
            selectedIcon = Icons.Filled.Today,
            unselectedIcon = Icons.Outlined.Today,
            oneUiSelectedIcon = OneUiIcons.TodayFilled,
            oneUiUnselectedIcon = OneUiIcons.TodayOutline,
            testTag = "nav_tab_today"
        ),
        NavItem(
            tab = AppTab.ROOSTER,
            selectedIcon = Icons.Filled.CalendarMonth,
            unselectedIcon = Icons.Outlined.CalendarMonth,
            oneUiSelectedIcon = OneUiIcons.RoosterFilled,
            oneUiUnselectedIcon = OneUiIcons.RoosterOutline,
            testTag = "nav_tab_rooster"
        ),
        NavItem(
            tab = AppTab.HUISWERK,
            selectedIcon = Icons.Filled.ListAlt,
            unselectedIcon = Icons.Outlined.ListAlt,
            oneUiSelectedIcon = OneUiIcons.HuiswerkFilled,
            oneUiUnselectedIcon = OneUiIcons.HuiswerkOutline,
            testTag = "nav_tab_huiswerk"
        ),
        NavItem(
            tab = AppTab.CIJFERS,
            selectedIcon = Icons.Filled.Analytics,
            unselectedIcon = Icons.Outlined.Analytics,
            oneUiSelectedIcon = OneUiIcons.CijfersFilled,
            oneUiUnselectedIcon = OneUiIcons.CijfersOutline,
            testTag = "nav_tab_cijfers"
        ),
        NavItem(
            tab = AppTab.MEER,
            selectedIcon = Icons.Filled.Apps,
            unselectedIcon = Icons.Outlined.Apps,
            oneUiSelectedIcon = OneUiIcons.MeerFilled,
            oneUiUnselectedIcon = OneUiIcons.MeerOutline,
            testTag = "nav_tab_meer"
        )
    )

    Surface(
        color = sidebarColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .width(if (compact) 72.dp else 204.dp)
            .fillMaxHeight()
            .testTag("desktop_sidebar")
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (compact) Arrangement.Center else Arrangement.Start
                ) {
                    AgendaPlusLogo(size = if (compact) 36.dp else 40.dp)
                    if (!compact) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Agenda+",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = syncStatusText ?: "Lokaal opgeslagen",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!compact) {
                    Surface(
                        shape = RoundedCornerShape(percent = 50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sidebar_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSyncing) MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.primary
                                    )
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = weatherText ?: syncStatusText ?: "Agenda+",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                navItems.forEach { item ->
                    val isSelected = currentTab == item.tab
                    val pillColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.12f)
                    } else Color.Transparent
                    val tintColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val itemShape = if (iosMode) CircleShape else RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(itemShape)
                            .background(pillColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true)
                            ) {
                                haptics.tick()
                                onTabSelected(item.tab)
                            }
                            .padding(horizontal = if (compact) 0.dp else 12.dp)
                            .testTag(item.testTag),
                        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.oneUiSelectedIcon else item.oneUiUnselectedIcon,
                            contentDescription = item.tab.title,
                            tint = tintColor,
                            modifier = Modifier.size(22.dp)
                        )
                        if (!compact) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = item.tab.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tintColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                SidebarQuickAction(
                    icon = Icons.Default.Sync,
                    label = if (isSyncing) "Synchroniseren..." else "Nu synchroniseren",
                    compact = compact,
                    testTag = "sidebar_sync",
                    showProgress = isSyncing,
                    onClick = onSyncNow
                )
                SidebarQuickAction(
                    icon = Icons.Default.Palette,
                    label = "Thema: $themeLabel",
                    compact = compact,
                    testTag = "sidebar_theme",
                    onClick = onCycleTheme
                )
                SidebarQuickAction(
                    icon = Icons.Default.Settings,
                    label = "Instellingen",
                    compact = compact,
                    testTag = "sidebar_settings",
                    onClick = onOpenSettings
                )
                SidebarQuickAction(
                    icon = Icons.Default.AccountCircle,
                    label = "Profiel",
                    compact = compact,
                    testTag = "sidebar_profile",
                    onClick = onOpenProfile
                )

                Spacer(modifier = Modifier.height(2.dp))

                IconButton(
                    onClick = {
                        haptics.tick()
                        onToggleCompact()
                    },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("sidebar_toggle")
                ) {
                    Icon(
                        imageVector = if (compact) Icons.Default.ChevronRight else Icons.Default.ChevronLeft,
                        contentDescription = if (compact) "Zijbalk uitklappen" else "Zijbalk inklappen",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(dividerColor)
            )
        }
    }
}

@Composable
private fun SidebarQuickAction(
    icon: ImageVector,
    label: String,
    compact: Boolean,
    testTag: String,
    showProgress: Boolean = false,
    onClick: () -> Unit
) {
    val haptics = rememberAgendaHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    if (compact) {
        IconButton(
            onClick = {
                haptics.tick()
                onClick()
            },
            modifier = Modifier
                .size(40.dp)
                .testTag(testTag)
        ) {
            if (showProgress) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(interactionSource = interactionSource, indication = ripple(bounded = true)) {
                    haptics.tick()
                    onClick()
                }
                .padding(horizontal = 10.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showProgress) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
