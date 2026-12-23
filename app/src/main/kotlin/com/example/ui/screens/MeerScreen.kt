package com.example.ui.screens

import com.example.desktop.DesktopApp
import com.example.desktop.DesktopPlatform
import com.example.desktop.DesktopSnackbar
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.desktop.Uri
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.unit.sp
import com.example.model.*
import java.util.Locale
import kotlin.math.roundToInt
import com.example.ui.MeerSection
import com.example.ui.components.AppThemedHeader
import com.example.ui.components.LocalOneUiScreenInsets
import com.example.ui.components.NothingAwareDivider
import com.example.ui.components.OneUiExpandingHeader
import com.example.ui.components.OneUiPillBadge
import com.example.ui.components.agendaPressable
import com.example.ui.components.appButtonShape
import com.example.ui.components.appCardShape
import com.example.ui.components.appInnerCardShape
import com.example.ui.components.appLiquidGlassContainerColor
import com.example.ui.components.appScreenHorizontalPadding
import com.example.ui.components.appThumbnailShape
import com.example.ui.components.isIosLiquidGlass
import com.example.ui.components.isNothingOs
import com.example.ui.components.isOneUi85
import com.example.ui.components.isWindowsPhone
import com.example.ui.components.nothingCardBorder
import com.example.ui.components.rememberAgendaHaptics
import com.example.ui.components.rememberAnimatedIntCount
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosDarkCard
import com.example.ui.theme.IosLightCard
import com.example.ui.theme.MetroBlack
import com.example.ui.theme.MetroTileDark
import com.example.ui.theme.NothingBlack
import com.example.ui.theme.NothingRed
import com.example.ui.theme.OneUiBlueDark
import com.example.ui.theme.OneUiBlueLight

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MeerScreen(
    currentSection: MeerSection,
    session: AuthSession,
    offlineModeEnabled: Boolean,
    isEffectivelyOffline: Boolean,
    appointmentsCount: Int,
    gradesCount: Int,
    messages: List<MagisterMessage>,
    messageFolders: List<MessageFolderInfo>,
    studyGuides: List<StudyGuide>,
    kwtSlots: List<KwtSlot>,
    absences: List<AbsenceRecord> = emptyList(),
    eloUrl: String,
    studySites: List<StudySite>,
    agendaStyle: AgendaStyle,
    uiScale: Float,
    appThemeStyle: AppThemeStyle,
    darkModePreference: DarkModePreference = DarkModePreference.SYSTEM,
    metroAccent: MetroAccent = MetroAccent.COBALT,
    subjectCustomizations: Map<String, SubjectCustomization> = emptyMap(),
    detectedSubjects: List<DetectedSubject> = emptyList(),
    smartDefaultNamesEnabled: Boolean = true,
    useSubjectColorsForMetroTiles: Boolean = false,
    uitvalNotificationsEnabled: Boolean,
    gradeNotificationsEnabled: Boolean = true,
    testNotificationsEnabled: Boolean = true,
    quietHoursConfig: QuietHoursConfig = QuietHoursConfig(),
    mutedSubjects: Set<String> = emptySet(),
    availableSubjects: List<String> = emptyList(),
    smartBusAlertsEnabled: Boolean = true,
    busWalkMinutes: Int = 5,
    busArrivalBufferMinutes: Int = 10,
    morningLockNotificationEnabled: Boolean = true,
    morningNotificationLeadMinutes: Int = 60,
    gradeUnboxingEnabled: Boolean = true,
    gradeUnboxingMode: GradeUnboxingMode = GradeUnboxingMode.CASE_OPENING,
    onSelectSection: (MeerSection) -> Unit,
    onSetOfflineMode: (Boolean) -> Unit,
    onOpenTodayModifySheet: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenRawConsole: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    onSetAgendaStyle: (AgendaStyle) -> Unit,
    onSetUiScale: (Float) -> Unit,
    onSetAppThemeStyle: (AppThemeStyle) -> Unit,
    onSetDarkModePreference: (DarkModePreference) -> Unit = {},
    onSetMetroAccent: (MetroAccent) -> Unit = {},
    onSetSmartDefaultNamesEnabled: (Boolean) -> Unit = {},
    onSetUseSubjectColorsForMetroTiles: (Boolean) -> Unit = {},
    onOpenSubjectEditor: (String, String) -> Unit = { _, _ -> },
    onResetAllSubjectCustomizations: () -> Unit = {},
    onSetUitvalNotifications: (Boolean) -> Unit,
    onSetGradeNotifications: (Boolean) -> Unit = {},
    onSetTestNotifications: (Boolean) -> Unit = {},
    onSetQuietHoursEnabled: (Boolean) -> Unit = {},
    onSetQuietHoursStartMinutes: (Int) -> Unit = {},
    onSetQuietHoursEndMinutes: (Int) -> Unit = {},
    onToggleMutedSubject: (String) -> Unit = {},
    onSetSmartBusAlertsEnabled: (Boolean) -> Unit = {},
    onSetBusWalkMinutes: (Int) -> Unit = {},
    onSetBusArrivalBufferMinutes: (Int) -> Unit = {},
    onSetMorningLockNotificationEnabled: (Boolean) -> Unit = {},
    onSetMorningNotificationLeadMinutes: (Int) -> Unit = {},
    onPreviewMorningNotification: () -> Boolean = { false },
    onSetGradeUnboxingEnabled: (Boolean) -> Unit = {},
    onSetGradeUnboxingMode: (GradeUnboxingMode) -> Unit = {},
    onTestUitvalNotification: () -> Boolean,
    onResetAndLogout: () -> Unit,
    onLoadMessageDetail: suspend (String) -> String?,
    onMarkMessageRead: (String) -> Unit,
    onOpenInAppBrowser: (String, String) -> Unit,
    onUpdateEloUrl: (String) -> Unit,
    onAddStudySite: (String, String, String) -> Unit,
    onRemoveStudySite: (String) -> Unit,
    onEnrollKwtOption: suspend (Long, Long) -> Result<Unit>,
    isCheckingUpdate: Boolean = false,
    manualUpdateMessage: String? = null,
    onCheckForUpdate: () -> Unit = {},
    onExportBackupJson: () -> String = { "{}" },
    onImportBackupJson: (String) -> Result<Int> = { Result.failure(UnsupportedOperationException()) },
    weeklyFocusMinutes: Int = 0,
    onOpenClassmateGapFinder: () -> Unit = {},
    axolaCustomTheme: AxolaCustomTheme = AxolaCustomTheme(),
    onApplyAxolaCustomTheme: (AxolaCustomTheme) -> Unit = {},
    onImportAxolaThemeCode: (String) -> Result<AxolaCustomTheme> = { Result.failure(UnsupportedOperationException()) },
    onLoginRequested: () -> Unit = {},
    onHeaderCollapsedChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = rememberAgendaHaptics()
    val context = DesktopApp.context
    val nothingMode = isNothingOs
    val oneUiMode = isOneUi85
    val windowsPhoneMode = isWindowsPhone
    val iosMode = isIosLiquidGlass
    val usesFrostedInset = oneUiMode || iosMode
    val homeListState = rememberLazyStaggeredGridState()
    val isHomeScrolled by remember {
        derivedStateOf { homeListState.firstVisibleItemIndex > 0 || homeListState.firstVisibleItemScrollOffset > 70 }
    }
    LaunchedEffect(currentSection, isHomeScrolled, usesFrostedInset) {
        if (currentSection == MeerSection.HOME) {
            onHeaderCollapsedChange(usesFrostedInset && isHomeScrolled)
        } else if (currentSection != MeerSection.INSTELLINGEN) {
            onHeaderCollapsedChange(false)
        }
    }
    val unreadMessagesCount = messages.count { !it.isRead }
    val oneUiInsets = LocalOneUiScreenInsets.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (currentSection != MeerSection.HOME && usesFrostedInset) {
                    Modifier.padding(top = oneUiInsets.calculateTopPadding())
                } else Modifier
            )
            .testTag("meer_screen")
    ) {
        if (currentSection != MeerSection.HOME) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (oneUiMode) 12.dp else 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onSelectSection(MeerSection.HOME)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("meer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Terug naar Meer"
                        )
                    }
                    Text(
                        text = currentSection.titleDutch,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (oneUiMode) FontWeight.Medium else FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            NothingAwareDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        }

        when (currentSection) {
            MeerSection.HOME -> {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Adaptive(minSize = 340.dp),
                    state = homeListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = appScreenHorizontalPadding()),
                    verticalItemSpacing = 12.dp,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(
                        top = oneUiInsets.calculateTopPadding() + 12.dp,
                        bottom = oneUiInsets.calculateBottomPadding() + 28.dp
                    )
                ) {
                    item(key = "meer_header", span = StaggeredGridItemSpan.FullLine) {
                        AppThemedHeader(
                            title = if (oneUiMode || windowsPhoneMode || iosMode) "Meer" else "Meer & Instellingen",
                            subtitle = "Berichten, bronnen & instellingen",
                            isScrolled = isHomeScrolled
                        )
                    }

                    // Offline-modus toggle card
                    item(key = "meer_offline_card", span = StaggeredGridItemSpan.FullLine) {
                        Surface(
                            shape = appCardShape(standard = 20.dp, nothing = 24.dp),
                            color = if (isEffectivelyOffline) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = nothingCardBorder(isAlert = isEffectivelyOffline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("meer_offline_mode_card")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = appThumbnailShape(standard = 12.dp, nothing = 12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isEffectivelyOffline) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                                    contentDescription = "Offline-modus",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Offline-modus (Cache)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (offlineModeEnabled) "Ingeschakeld • Alleen lokaal opgeslagen gegevens" else "Gebruik opgeslagen cache zonder netwerkverbruik",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = offlineModeEnabled,
                                        onCheckedChange = {
                                            haptics.confirm()
                                            onSetOfflineMode(it)
                                        },
                                        modifier = Modifier.testTag("offline_mode_switch")
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Opgeslagen: $appointmentsCount lessen • $gradesCount vakken • ${messages.size} berichten • ${studyGuides.size} studiewijzers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Weekly Focus Stats card
                    item(key = "meer_weekly_focus", span = StaggeredGridItemSpan.FullLine) {
                        val animatedFocusMinutes = rememberAnimatedIntCount(weeklyFocusMinutes)
                        Surface(
                            shape = appCardShape(standard = 20.dp, nothing = 24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = nothingCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("meer_weekly_focus_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = appThumbnailShape(standard = 12.dp, nothing = 12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Timer,
                                            contentDescription = "Studiefocus",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Focus deze week: $animatedFocusMinutes min",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Start een Pomodoro-sessie via het tabblad Huiswerk",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Feature hubs
                    item(key = "meer_berichten") {
                        MeerMenuTile(
                            title = "Magister Berichten",
                            subtitle = if (unreadMessagesCount > 0) "$unreadMessagesCount ongelezen bericht(en) • Alleen-lezen" else "Inbox en mappen bekijken (alleen-lezen)",
                            icon = Icons.Default.Mail,
                            badgeText = if (unreadMessagesCount > 0) unreadMessagesCount.toString() else null,
                            onClick = { onSelectSection(MeerSection.BERICHTEN) },
                            tag = "meer_tile_berichten"
                        )
                    }

                    item(key = "meer_studiewijzers") {
                        MeerMenuTile(
                            title = "Studiewijzers & Bronnen",
                            subtitle = "${studyGuides.size} studiewijzers • ELO (itslearning) • ${studySites.size} bronnen",
                            icon = Icons.Default.AutoStories,
                            badgeText = null,
                            onClick = { onSelectSection(MeerSection.STUDIEWIJZERS) },
                            tag = "meer_tile_studiewijzers"
                        )
                    }

                    item(key = "meer_kwt") {
                        MeerMenuTile(
                            title = "Keuzelessen (KWT)",
                            subtitle = if (kwtSlots.isEmpty()) "Bekijk en kies beschikbare keuzelessen" else "${kwtSlots.size} KWT-blok(ken) beschikbaar",
                            icon = Icons.Default.FactCheck,
                            badgeText = if (kwtSlots.isNotEmpty()) kwtSlots.size.toString() else null,
                            onClick = { onSelectSection(MeerSection.KWT) },
                            tag = "meer_tile_kwt"
                        )
                    }

                    item(key = "meer_afwezigheid") {
                        MeerMenuTile(
                            title = "Afwezigheid",
                            subtitle = if (absences.isEmpty()) "Bekijk verzuim, ziekmeldingen en te laat" else "${absences.size} registratie(s) gevonden",
                            icon = Icons.Default.EventBusy,
                            badgeText = if (absences.isNotEmpty()) absences.size.toString() else null,
                            onClick = { onSelectSection(MeerSection.AFWEZIGHEID) },
                            tag = "meer_tile_afwezigheid"
                        )
                    }

                    item(key = "meer_gap_finder") {
                        MeerMenuTile(
                            title = "Zelfde Tussenuur / Uitval",
                            subtitle = "Vergelijk vrije uren met een klasgenoot (zero-PII versleuteld)",
                            icon = Icons.Default.Group,
                            badgeText = null,
                            onClick = onOpenClassmateGapFinder,
                            tag = "meer_tile_gap_finder"
                        )
                    }

                    item(key = "meer_vakken") {
                        MeerMenuTile(
                            title = "Vakken aanpassen",
                            subtitle = "${subjectCustomizations.size} aangepast • Kleuren, bijnamen & symbolen",
                            icon = Icons.Default.Palette,
                            badgeText = if (subjectCustomizations.isNotEmpty()) subjectCustomizations.size.toString() else null,
                            onClick = { onSelectSection(MeerSection.VAKKEN) },
                            tag = "meer_tile_vakken"
                        )
                    }

                    item(key = "meer_axola_studio") {
                        MeerMenuTile(
                            title = "AXOLA Studio",
                            subtitle = "Eigen thema bouwen: kleuren, hoeken, randen & lettertype",
                            icon = Icons.Default.AutoAwesome,
                            badgeText = if (appThemeStyle == AppThemeStyle.AXOLA_CUSTOM) "ACTIEF" else null,
                            onClick = { onSelectSection(MeerSection.AXOLA_STUDIO) },
                            tag = "meer_tile_axola_studio"
                        )
                    }

                    item(key = "meer_vandaag_customize") {
                        MeerMenuTile(
                            title = "Vandaag, Bustijd & Schoolnavigatie",
                            subtitle = "Blokken ordenen, buslijn volgen en schooladres kiezen",
                            icon = Icons.Default.DirectionsBus,
                            badgeText = null,
                            onClick = onOpenTodayModifySheet,
                            tag = "meer_tile_vandaag_nav"
                        )
                    }

                    item(key = "meer_tutorial") {
                        MeerMenuTile(
                            title = "App-uitleg (Tutorial)",
                            subtitle = "Bekijk stap-voor-stap hoe Agenda+ werkt",
                            icon = Icons.Default.HelpOutline,
                            badgeText = null,
                            onClick = onOpenTutorial,
                            tag = "meer_tile_tutorial"
                        )
                    }

                    item(key = "meer_support") {
                        MeerMenuTile(
                            title = "Contact & Support",
                            subtitle = "Vragen, feedback of hulp nodig? Mail support@agendaplus.nl",
                            icon = Icons.Default.SupportAgent,
                            badgeText = null,
                            onClick = {
                                val versionName = com.example.BuildConfig.VERSION_NAME
                                val mailOpened = DesktopPlatform.openUrl(
                                    "mailto:support@agendaplus.nl?subject=${Uri.encode("Agenda+ Support (v$versionName)")}"
                                )
                                if (!mailOpened) {
                                    DesktopSnackbar.show("Geen e-mailapp gevonden")
                                }
                            },
                            tag = "meer_tile_support"
                        )
                    }

                    item(key = "meer_settings") {
                        MeerMenuTile(
                            title = "App-instellingen & Thema",
                            subtitle = "${appThemeStyle.labelDutch} • ${agendaStyle.labelDutch} • Meldingen",
                            icon = Icons.Default.Settings,
                            badgeText = null,
                            onClick = { onSelectSection(MeerSection.INSTELLINGEN) },
                            tag = "meer_tile_instellingen"
                        )
                    }

                    item(key = "meer_version_footer", span = StaggeredGridItemSpan.FullLine) {
                        val installedVersion = com.example.BuildConfig.VERSION_NAME
                        val installedCode = com.example.BuildConfig.VERSION_CODE.toLong()
                        val appLabel = "Agenda+"
                        Text(
                            text = "$appLabel • v$installedVersion (build $installedCode) • ${context.packageName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 8.dp)
                                .testTag("meer_version_info")
                        )
                    }
                }
            }

            MeerSection.BERICHTEN -> {
                BerichtenView(
                    messages = messages,
                    folders = messageFolders,
                    isOffline = isEffectivelyOffline,
                    onLoadMessageDetail = onLoadMessageDetail,
                    onMarkMessageRead = onMarkMessageRead
                )
            }

            MeerSection.STUDIEWIJZERS -> {
                StudiewijzersView(
                    studyGuides = studyGuides,
                    eloUrl = eloUrl,
                    studySites = studySites,
                    onOpenInApp = onOpenInAppBrowser,
                    onUpdateEloUrl = onUpdateEloUrl,
                    onAddStudySite = onAddStudySite,
                    onRemoveStudySite = onRemoveStudySite
                )
            }

            MeerSection.KWT -> {
                KwtView(
                    kwtSlots = kwtSlots,
                    isOffline = isEffectivelyOffline,
                    onEnrollOption = onEnrollKwtOption
                )
            }

            MeerSection.AFWEZIGHEID -> {
                AfwezigheidView(absences = absences)
            }

            MeerSection.VAKKEN -> {
                VakkenAanpassenScreen(
                    detectedSubjects = detectedSubjects,
                    customizations = subjectCustomizations,
                    smartDefaultsEnabled = smartDefaultNamesEnabled,
                    useSubjectColorsForMetroTiles = useSubjectColorsForMetroTiles,
                    onToggleSmartDefaults = onSetSmartDefaultNamesEnabled,
                    onToggleMetroSubjectColors = onSetUseSubjectColorsForMetroTiles,
                    onOpenSubjectEditor = onOpenSubjectEditor,
                    onResetAllCustomizations = onResetAllSubjectCustomizations,
                    onBack = { onSelectSection(MeerSection.HOME) }
                )
            }

            MeerSection.AXOLA_STUDIO -> {
                AxolaStudioScreen(
                    currentTheme = axolaCustomTheme,
                    isActiveTheme = appThemeStyle == AppThemeStyle.AXOLA_CUSTOM,
                    onApplyTheme = { custom ->
                        onApplyAxolaCustomTheme(custom)
                        onSetAppThemeStyle(AppThemeStyle.AXOLA_CUSTOM)
                    },
                    onImportThemeCode = onImportAxolaThemeCode,
                    onBack = { onSelectSection(MeerSection.HOME) }
                )
            }

            MeerSection.INSTELLINGEN -> {
                MeerSettingsView(
                    session = session,
                    agendaStyle = agendaStyle,
                    uiScale = uiScale,
                    appThemeStyle = appThemeStyle,
                    darkModePreference = darkModePreference,
                    metroAccent = metroAccent,
                    axolaCustomTheme = axolaCustomTheme,
                    smartDefaultNamesEnabled = smartDefaultNamesEnabled,
                    useSubjectColorsForMetroTiles = useSubjectColorsForMetroTiles,
                    subjectCustomizationsCount = subjectCustomizations.size,
                    uitvalNotificationsEnabled = uitvalNotificationsEnabled,
                    gradeNotificationsEnabled = gradeNotificationsEnabled,
                    testNotificationsEnabled = testNotificationsEnabled,
                    quietHoursConfig = quietHoursConfig,
                    mutedSubjects = mutedSubjects,
                    availableSubjects = availableSubjects,
                    smartBusAlertsEnabled = smartBusAlertsEnabled,
                    busWalkMinutes = busWalkMinutes,
                    busArrivalBufferMinutes = busArrivalBufferMinutes,
                    morningLockNotificationEnabled = morningLockNotificationEnabled,
                    morningNotificationLeadMinutes = morningNotificationLeadMinutes,
                    gradeUnboxingEnabled = gradeUnboxingEnabled,
                    gradeUnboxingMode = gradeUnboxingMode,
                    onSetAgendaStyle = onSetAgendaStyle,
                    onSetUiScale = onSetUiScale,
                    onSetAppThemeStyle = onSetAppThemeStyle,
                    onSetDarkModePreference = onSetDarkModePreference,
                    onSetMetroAccent = onSetMetroAccent,
                    onOpenAxolaStudio = { onSelectSection(MeerSection.AXOLA_STUDIO) },
                    onSetSmartDefaultNamesEnabled = onSetSmartDefaultNamesEnabled,
                    onSetUseSubjectColorsForMetroTiles = onSetUseSubjectColorsForMetroTiles,
                    onOpenVakkenAanpassen = { onSelectSection(MeerSection.VAKKEN) },
                    onSetUitvalNotifications = onSetUitvalNotifications,
                    onSetGradeNotifications = onSetGradeNotifications,
                    onSetTestNotifications = onSetTestNotifications,
                    onSetQuietHoursEnabled = onSetQuietHoursEnabled,
                    onSetQuietHoursStartMinutes = onSetQuietHoursStartMinutes,
                    onSetQuietHoursEndMinutes = onSetQuietHoursEndMinutes,
                    onToggleMutedSubject = onToggleMutedSubject,
                    onSetSmartBusAlertsEnabled = onSetSmartBusAlertsEnabled,
                    onSetBusWalkMinutes = onSetBusWalkMinutes,
                    onSetBusArrivalBufferMinutes = onSetBusArrivalBufferMinutes,
                    onSetMorningLockNotificationEnabled = onSetMorningLockNotificationEnabled,
                    onSetMorningNotificationLeadMinutes = onSetMorningNotificationLeadMinutes,
                    onPreviewMorningNotification = onPreviewMorningNotification,
                    onSetGradeUnboxingEnabled = onSetGradeUnboxingEnabled,
                    onSetGradeUnboxingMode = onSetGradeUnboxingMode,
                    onTestUitvalNotification = onTestUitvalNotification,
                    onOpenRawConsole = onOpenRawConsole,
                    onOpenSetupWizard = onOpenSetupWizard,
                    onResetAndLogout = onResetAndLogout,
                    isCheckingUpdate = isCheckingUpdate,
                    manualUpdateMessage = manualUpdateMessage,
                    onCheckForUpdate = onCheckForUpdate,
                    onExportBackupJson = onExportBackupJson,
                    onImportBackupJson = onImportBackupJson,
                    onLoginRequested = onLoginRequested,
                    onHeaderCollapsedChange = { collapsed ->
                        onHeaderCollapsedChange(usesFrostedInset && collapsed)
                    }
                )
            }
        }
    }
}

@Composable
private fun MeerMenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeText: String?,
    onClick: () -> Unit,
    tag: String
) {
    val haptics = rememberAgendaHaptics()
    val tileShape = appCardShape(standard = 18.dp, nothing = 22.dp)
    Card(
        shape = tileShape,
        border = nothingCardBorder(),
        colors = CardDefaults.cardColors(
            containerColor = appLiquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(tileShape)
            .agendaPressable {
                haptics.tick()
                onClick()
            }
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = appThumbnailShape(standard = 12.dp, nothing = 12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isOneUi85) FontWeight.Medium else FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (badgeText != null) {
                if (isOneUi85) {
                    OneUiPillBadge(text = badgeText)
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun MeerSettingsView(
    session: AuthSession,
    agendaStyle: AgendaStyle,
    uiScale: Float,
    appThemeStyle: AppThemeStyle,
    darkModePreference: DarkModePreference,
    metroAccent: MetroAccent = MetroAccent.COBALT,
    axolaCustomTheme: AxolaCustomTheme = AxolaCustomTheme(),
    smartDefaultNamesEnabled: Boolean = true,
    useSubjectColorsForMetroTiles: Boolean = false,
    subjectCustomizationsCount: Int = 0,
    uitvalNotificationsEnabled: Boolean,
    gradeNotificationsEnabled: Boolean,
    testNotificationsEnabled: Boolean,
    quietHoursConfig: QuietHoursConfig,
    mutedSubjects: Set<String>,
    availableSubjects: List<String>,
    smartBusAlertsEnabled: Boolean,
    busWalkMinutes: Int,
    busArrivalBufferMinutes: Int,
    morningLockNotificationEnabled: Boolean = true,
    morningNotificationLeadMinutes: Int = 60,
    gradeUnboxingEnabled: Boolean,
    gradeUnboxingMode: GradeUnboxingMode,
    onSetAgendaStyle: (AgendaStyle) -> Unit,
    onSetUiScale: (Float) -> Unit,
    onSetAppThemeStyle: (AppThemeStyle) -> Unit,
    onSetDarkModePreference: (DarkModePreference) -> Unit,
    onSetMetroAccent: (MetroAccent) -> Unit = {},
    onOpenAxolaStudio: () -> Unit = {},
    onSetSmartDefaultNamesEnabled: (Boolean) -> Unit = {},
    onSetUseSubjectColorsForMetroTiles: (Boolean) -> Unit = {},
    onOpenVakkenAanpassen: () -> Unit = {},
    onSetUitvalNotifications: (Boolean) -> Unit,
    onSetGradeNotifications: (Boolean) -> Unit,
    onSetTestNotifications: (Boolean) -> Unit,
    onSetQuietHoursEnabled: (Boolean) -> Unit,
    onSetQuietHoursStartMinutes: (Int) -> Unit,
    onSetQuietHoursEndMinutes: (Int) -> Unit,
    onToggleMutedSubject: (String) -> Unit,
    onSetSmartBusAlertsEnabled: (Boolean) -> Unit,
    onSetBusWalkMinutes: (Int) -> Unit,
    onSetBusArrivalBufferMinutes: (Int) -> Unit,
    onSetMorningLockNotificationEnabled: (Boolean) -> Unit = {},
    onSetMorningNotificationLeadMinutes: (Int) -> Unit = {},
    onPreviewMorningNotification: () -> Boolean = { false },
    onSetGradeUnboxingEnabled: (Boolean) -> Unit,
    onSetGradeUnboxingMode: (GradeUnboxingMode) -> Unit,
    onTestUitvalNotification: () -> Boolean,
    onOpenRawConsole: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    onResetAndLogout: () -> Unit,
    isCheckingUpdate: Boolean = false,
    manualUpdateMessage: String? = null,
    onCheckForUpdate: () -> Unit = {},
    onExportBackupJson: () -> String = { "{}" },
    onImportBackupJson: (String) -> Result<Int> = { Result.failure(UnsupportedOperationException()) },
    onLoginRequested: () -> Unit = {},
    onHeaderCollapsedChange: (Boolean) -> Unit = {}
) {
    val haptics = rememberAgendaHaptics()
    val oneUiMode = isOneUi85
    val windowsPhoneMode = isWindowsPhone
    val iosMode = isIosLiquidGlass
    val usesFrostedInset = oneUiMode || iosMode
    val settingsListState = rememberLazyStaggeredGridState()
    val isScrolled by remember {
        derivedStateOf { settingsListState.firstVisibleItemIndex > 0 || settingsListState.firstVisibleItemScrollOffset > 70 }
    }
    LaunchedEffect(isScrolled, usesFrostedInset) {
        onHeaderCollapsedChange(usesFrostedInset && isScrolled)
    }
    val settingsCtx = DesktopApp.context
    val currentPreset = UiScalePreset.entries.minByOrNull { kotlin.math.abs(it.scaleFactor - uiScale) }
        ?: UiScalePreset.NORMAL
    var testMsg by remember { mutableStateOf<String?>(null) }
    var backupMsg by remember { mutableStateOf<String?>(null) }

    fun exportBackup() {
        val target = DesktopPlatform.pickSaveFile("Backup opslaan", "agendaplus_keuzes_backup.json", "json") ?: return
        runCatching {
            target.writeText(onExportBackupJson(), Charsets.UTF_8)
        }.onSuccess {
            backupMsg = "Keuzes-backup succesvol opgeslagen."
        }.onFailure { err ->
            backupMsg = err.localizedMessage ?: "Opslaan van backup mislukt."
        }
    }

    fun importBackup() {
        val source = DesktopPlatform.pickOpenFile("Backup kiezen", listOf("json")) ?: return
        runCatching {
            val raw = source.readText(Charsets.UTF_8)
            onImportBackupJson(raw).getOrThrow()
        }.onSuccess { count ->
            backupMsg = "$count instellingen & keuzes hersteld."
        }.onFailure { err ->
            backupMsg = err.localizedMessage ?: "Herstellen van backup mislukt."
        }
    }

    val oneUiInsets = LocalOneUiScreenInsets.current
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 480.dp),
        state = settingsListState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = appScreenHorizontalPadding())
            .testTag("meer_settings_view"),
        verticalItemSpacing = 14.dp,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = oneUiInsets.calculateBottomPadding() + 28.dp
        )
    ) {
        if (oneUiMode || iosMode || windowsPhoneMode) {
            item(key = "themed_settings_header", span = StaggeredGridItemSpan.FullLine) {
                AppThemedHeader(
                    title = "Instellingen",
                    subtitle = "${appThemeStyle.labelDutch} • ${darkModePreference.labelDutch}",
                    isScrolled = isScrolled
                )
            }
        }

        // 1. Thema & Weergave (Interactive Live Theme Picker for all 5 themes)
        item(key = "settings_theme_and_display") {
            Surface(
                shape = appCardShape(standard = 18.dp, nothing = 22.dp),
                color = appLiquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                border = nothingCardBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Thema & Weergave",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Kies App, Widget & Icoon Thema",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_theme_picker_row")
                    ) {
                        items(AppThemeStyle.entries, key = { it.name }) { style ->
                            ThemeLivePreviewCard(
                                style = style,
                                selected = appThemeStyle == style,
                                currentMetroAccent = metroAccent,
                                axolaCustomTheme = axolaCustomTheme,
                                onClick = {
                                    haptics.tick()
                                    onSetAppThemeStyle(style)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            onOpenAxolaStudio()
                        },
                        shape = appButtonShape(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_axola_studio")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AXOLA Studio (Eigen Thema Bouwen)",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (appThemeStyle == AppThemeStyle.WINDOWS_PHONE) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Windows Phone Accentkleur",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetroAccent.entries.forEach { accent ->
                                val isChosen = metroAccent == accent
                                Surface(
                                    shape = androidx.compose.ui.graphics.RectangleShape,
                                    color = Color(accent.argb),
                                    border = if (isChosen) BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clickable {
                                            haptics.tick()
                                            onSetMetroAccent(accent)
                                        }
                                        .testTag("settings_metro_accent_${accent.name}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = accent.labelDutch.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsSwitchRow(
                            title = "Gebruik vakkleuren voor Metro-tegels",
                            subtitle = "Kleur standaard lestegels met hun eigen vakkleur",
                            checked = useSubjectColorsForMetroTiles,
                            onCheckedChange = onSetUseSubjectColorsForMetroTiles,
                            tag = "settings_metro_subject_colors_switch"
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Donkere modus",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        DarkModePreference.entries.forEachIndexed { idx, pref ->
                            SegmentedButton(
                                selected = darkModePreference == pref,
                                onClick = {
                                    haptics.tick()
                                    onSetDarkModePreference(pref)
                                },
                                enabled = appThemeStyle != AppThemeStyle.NOTHING_OS,
                                shape = SegmentedButtonDefaults.itemShape(idx, DarkModePreference.entries.size),
                                modifier = Modifier.testTag("settings_dark_mode_${pref.name}")
                            ) {
                                Text(
                                    text = pref.labelDutch,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (appThemeStyle == AppThemeStyle.NOTHING_OS) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Nothing OS gebruikt altijd OLED zwart.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    NothingAwareDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsSwitchRow(
                        title = "Slimme Standaardnamen",
                        subtitle = "Herken Magister-codes automatisch (bijv. wi -> Wiskunde)",
                        checked = smartDefaultNamesEnabled,
                        onCheckedChange = onSetSmartDefaultNamesEnabled,
                        tag = "settings_smart_subject_names_switch"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            onOpenVakkenAanpassen()
                        },
                        shape = appButtonShape(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_open_vakken_aanpassen")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Vakken aanpassen ($subjectCustomizationsCount)",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Roosterstijl",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AgendaStyle.entries.forEachIndexed { idx, style ->
                            SegmentedButton(
                                selected = agendaStyle == style,
                                onClick = {
                                    haptics.tick()
                                    onSetAgendaStyle(style)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, AgendaStyle.entries.size)
                            ) {
                                Text(style.labelDutch)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Tekstgrootte",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        UiScalePreset.entries.forEachIndexed { idx, preset ->
                            SegmentedButton(
                                selected = currentPreset == preset,
                                onClick = {
                                    haptics.tick()
                                    onSetUiScale(preset.scaleFactor)
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, UiScalePreset.entries.size)
                            ) {
                                Text(preset.labelDutch)
                            }
                        }
                    }
                }
            }
        }

        // 2. Meldingen (Uitval/Wijzigingen, Cijfers, Toetsen)
        item(key = "settings_notifications_sync") {
            Surface(
                shape = appCardShape(standard = 18.dp, nothing = 22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = nothingCardBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Meldingen & Auto-Sync",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    SettingsSwitchRow(
                        title = "Uitval & roosterwijzigingen",
                        subtitle = "Directe melding bij lesuitval, lokaal- of tijdwijziging",
                        checked = uitvalNotificationsEnabled,
                        onCheckedChange = onSetUitvalNotifications,
                        tag = "settings_uitval_switch"
                    )

                    NothingAwareDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    SettingsSwitchRow(
                        title = "Nieuwe cijfers",
                        subtitle = "Melding zodra er een nieuw cijfer in Magister verschijnt",
                        checked = gradeNotificationsEnabled,
                        onCheckedChange = onSetGradeNotifications,
                        tag = "settings_grade_notifs_switch"
                    )

                    NothingAwareDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    SettingsSwitchRow(
                        title = "Nieuwe toetsen",
                        subtitle = "Melding bij een nieuw proefwerk, SO, MO of toets",
                        checked = testNotificationsEnabled,
                        onCheckedChange = onSetTestNotifications,
                        tag = "settings_test_notifs_switch"
                    )

                    NothingAwareDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    SettingsSwitchRow(
                        title = "Stille uren",
                        subtitle = "Onderdruk meldingen tussen ${com.example.notifications.SmartBusPlanner.formatMinutes(quietHoursConfig.startMinutes)} en ${com.example.notifications.SmartBusPlanner.formatMinutes(quietHoursConfig.endMinutes)}",
                        checked = quietHoursConfig.enabled,
                        onCheckedChange = onSetQuietHoursEnabled,
                        tag = "settings_quiet_hours_switch"
                    )

                    if (quietHoursConfig.enabled) {
                        Text(
                            text = "Start stille uren",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(21 * 60 to "21:00", 22 * 60 to "22:00", 23 * 60 to "23:00").forEach { (mins, lbl) ->
                                FilterChip(
                                    selected = quietHoursConfig.startMinutes == mins,
                                    onClick = { onSetQuietHoursStartMinutes(mins) },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                        Text(
                            text = "Einde stille uren",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(6 * 60 + 30 to "06:30", 7 * 60 to "07:00", 8 * 60 to "08:00").forEach { (mins, lbl) ->
                                FilterChip(
                                    selected = quietHoursConfig.endMinutes == mins,
                                    onClick = { onSetQuietHoursEndMinutes(mins) },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }

                    if (availableSubjects.isNotEmpty()) {
                        NothingAwareDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        Text(
                            text = "Vakken dempen",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Kies vakken waarvoor je geen meldingen wilt ontvangen",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            availableSubjects.forEach { subj ->
                                val isMuted = mutedSubjects.any { it.equals(subj, ignoreCase = true) }
                                FilterChip(
                                    selected = isMuted,
                                    onClick = { onToggleMutedSubject(subj) },
                                    label = { Text(subj) },
                                    modifier = Modifier.testTag("mute_subject_chip_$subj")
                                )
                            }
                        }
                    }

                    NothingAwareDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    SettingsSwitchRow(
                        title = "Slimme Busmelding",
                        subtitle = "Waarschuwing wanneer 1e uur uitvalt en je later kunt vertrekken",
                        checked = smartBusAlertsEnabled,
                        onCheckedChange = onSetSmartBusAlertsEnabled,
                        tag = "settings_smart_bus_switch"
                    )

                    if (smartBusAlertsEnabled) {
                        Text(
                            text = "Looptijd naar bushalte",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 5, 8, 10).forEach { mins ->
                                FilterChip(
                                    selected = busWalkMinutes == mins,
                                    onClick = { onSetBusWalkMinutes(mins) },
                                    label = { Text("$mins min") }
                                )
                            }
                        }
                        Text(
                            text = "Marge voor eerste les",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15).forEach { mins ->
                                FilterChip(
                                    selected = busArrivalBufferMinutes == mins,
                                    onClick = { onSetBusArrivalBufferMinutes(mins) },
                                    label = { Text("$mins min") }
                                )
                            }
                        }
                    }

                    NothingAwareDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    SettingsSwitchRow(
                        title = "Live Ochtend- & Reistijdmelding",
                        subtitle = "Toont lokaal, Uitval-updates, weer & busafteller vóór je 1e les",
                        checked = morningLockNotificationEnabled,
                        onCheckedChange = onSetMorningLockNotificationEnabled,
                        tag = "settings_morning_notif_switch"
                    )

                    if (morningLockNotificationEnabled) {
                        Text(
                            text = "Start voor 1e les (${morningNotificationLeadMinutes} min — standaard 1 uur)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                30 to "30 min",
                                45 to "45 min",
                                60 to "1 uur",
                                90 to "90 min",
                                120 to "2 uur"
                            ).forEach { (mins, lbl) ->
                                FilterChip(
                                    selected = morningNotificationLeadMinutes == mins,
                                    onClick = { onSetMorningNotificationLeadMinutes(mins) },
                                    label = { Text(lbl) },
                                    modifier = Modifier.testTag("settings_morning_lead_chip_$mins")
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val ok = onPreviewMorningNotification()
                                testMsg = if (ok) {
                                    "Live ochtendmelding voorbeeld verzonden."
                                } else {
                                    "Geen schooldag gevonden of meldingsrechten ontbreken."
                                }
                            },
                            shape = RoundedCornerShape(percent = 50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_preview_morning_notif_button")
                        ) {
                            Icon(Icons.Default.WbTwilight, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Voorbeeld ochtendmelding")
                        }
                    }

                    NothingAwareDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    OutlinedButton(
                        onClick = {
                            val ok = onTestUitvalNotification()
                            testMsg = if (ok) "Testmelding verzonden." else "Sta meldingen toe in Windows."
                        },
                        shape = RoundedCornerShape(percent = 50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test uitvalmelding")
                    }
                    testMsg?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // 3. Cijfer Unboxing Minigames
        item(key = "settings_grade_unboxing") {
            Surface(
                shape = appCardShape(standard = 18.dp, nothing = 22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = nothingCardBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsSwitchRow(
                        title = "Cijfer Unboxing inschakelen",
                        subtitle = "Onthul nieuwe cijfers via interactieve minigames",
                        checked = gradeUnboxingEnabled,
                        onCheckedChange = onSetGradeUnboxingEnabled,
                        tag = "settings_unboxing_switch"
                    )

                    if (gradeUnboxingEnabled) {
                        NothingAwareDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        Text(
                            text = "Kies Unboxing Minigame",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        GradeUnboxingMode.entries.forEach { mode ->
                            val selected = gradeUnboxingMode == mode
                            val optionShape = appInnerCardShape(standard = 14.dp, nothing = 14.dp)
                            Surface(
                                shape = optionShape,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                border = nothingCardBorder(isAlert = selected),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(optionShape)
                                    .clickable {
                                        haptics.tick()
                                        onSetGradeUnboxingMode(mode)
                                    }
                                    .testTag("settings_unboxing_mode_${mode.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.labelDutch,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = mode.subtitleDutch,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Updates & Keuzes-backup
        item(key = "settings_updates_backup") {
            Surface(
                shape = appCardShape(standard = 18.dp, nothing = 22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = nothingCardBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Updates & Keuzes-backup",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Werk bij zonder dataverlies of bewaar je thema, Vandaag-indeling, bustijd en studiewebsites als JSON-backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onCheckForUpdate,
                        enabled = !isCheckingUpdate,
                        shape = RoundedCornerShape(percent = 50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_check_updates_button")
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Controleren op updates...")
                        } else {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Controleer op updates", fontWeight = FontWeight.Bold)
                        }
                    }
                    manualUpdateMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("settings_update_status_text")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exportBackup() },
                            shape = RoundedCornerShape(percent = 50),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_export_backup_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Exporteer", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { importBackup() },
                            shape = RoundedCornerShape(percent = 50),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_import_backup_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Herstel", maxLines = 1)
                        }
                    }
                    backupMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("settings_backup_status_text")
                        )
                    }
                }
            }
        }

        // 5. Account, Console & Reset
        item(key = "settings_account_diagnostics") {
            Surface(
                shape = appCardShape(standard = 18.dp, nothing = 22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = nothingCardBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (session.isAuthenticated) {
                            "Account & Diagnose (${session.studentName.cleanSchoolText() ?: "Leerling"})"
                        } else {
                            "Account & Diagnose (Gastmodus)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (!session.isAuthenticated) {
                        Button(
                            onClick = {
                                haptics.confirm()
                                onLoginRequested()
                            },
                            shape = appButtonShape(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_login_magister_button")
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Inloggen met Magister", fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenRawConsole,
                        shape = RoundedCornerShape(percent = 50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Netwerk- & API-console openen")
                    }
                    OutlinedButton(
                        onClick = onOpenSetupWizard,
                        shape = RoundedCornerShape(percent = 50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Startscherm opnieuw openen")
                    }
                    Button(
                        onClick = onResetAndLogout,
                        shape = RoundedCornerShape(percent = 50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("App resetten & Uitloggen", fontWeight = FontWeight.Bold)
                    }
                    val settingsCtx = DesktopApp.context
                    val installedVersion = com.example.BuildConfig.VERSION_NAME
                    val installedCode = com.example.BuildConfig.VERSION_CODE.toLong()
                    val appLabel = "Agenda+"
                    Text(
                        text = "Geïnstalleerde build: $appLabel v$installedVersion ($installedCode) • ${settingsCtx.packageName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("settings_version_info")
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val haptics = rememberAgendaHaptics()
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.confirm()
                onCheckedChange(it)
            },
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun AfwezigheidView(
    absences: List<AbsenceRecord>,
    modifier: Modifier = Modifier
) {
    val oneUiInsets = LocalOneUiScreenInsets.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = appScreenHorizontalPadding())
            .testTag("afwezigheid_view"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = oneUiInsets.calculateBottomPadding() + 28.dp
        )
    ) {
        if (absences.isEmpty()) {
            item(key = "absences_empty") {
                Surface(
                    shape = appCardShape(standard = 20.dp, nothing = 24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = nothingCardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("afwezigheid_empty_card")
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventAvailable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Geen afwezigheid geregistreerd",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Eventuele ziekmeldingen, te-laatmeldingen en geoorloofd verzuim uit de afgelopen 60 dagen verschijnen hier.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(absences, key = { _, it -> it.id }) { idx, record ->
                val isAlert = record.type == AbsenceType.UNEXCUSED || !record.isApproved
                Card(
                    shape = appCardShape(standard = 20.dp, nothing = 24.dp),
                    border = nothingCardBorder(isAlert = isAlert),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(idx)
                        .testTag("absence_record_${record.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = appThumbnailShape(standard = 12.dp, nothing = 12.dp),
                            color = if (isAlert) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (record.type) {
                                        AbsenceType.SICK -> Icons.Default.LocalHospital
                                        AbsenceType.TARDY -> Icons.Default.Schedule
                                        AbsenceType.EXCUSED -> Icons.Default.Verified
                                        AbsenceType.UNEXCUSED -> Icons.Default.WarningAmber
                                    },
                                    contentDescription = record.type.labelDutch,
                                    tint = if (isAlert) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = record.type.labelDutch,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OneUiPillBadge(
                                    text = if (record.isApproved) "Geoorloofd" else "Ongeoorloofd",
                                    isError = !record.isApproved
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${record.date} • ${record.period}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (record.reason.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = record.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewCard(
    style: AppThemeStyle,
    selected: Boolean,
    currentMetroAccent: MetroAccent,
    axolaCustomTheme: AxolaCustomTheme = AxolaCustomTheme(),
    onClick: () -> Unit
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val cardShape = when (style) {
        AppThemeStyle.WINDOWS_PHONE -> androidx.compose.ui.graphics.RectangleShape
        AppThemeStyle.IOS_LIQUID_GLASS -> RoundedCornerShape(22.dp)
        AppThemeStyle.NOTHING_OS -> RoundedCornerShape(22.dp)
        AppThemeStyle.ONE_UI -> RoundedCornerShape(24.dp)
        AppThemeStyle.STANDARD -> RoundedCornerShape(18.dp)
        AppThemeStyle.AXOLA_CUSTOM -> if (axolaCustomTheme.cornerRadiusDp <= 0) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(axolaCustomTheme.cornerRadiusDp.dp)
    }
    val innerTileShape = when (style) {
        AppThemeStyle.WINDOWS_PHONE -> androidx.compose.ui.graphics.RectangleShape
        AppThemeStyle.IOS_LIQUID_GLASS -> RoundedCornerShape(14.dp)
        AppThemeStyle.NOTHING_OS -> RoundedCornerShape(14.dp)
        AppThemeStyle.ONE_UI -> RoundedCornerShape(16.dp)
        AppThemeStyle.STANDARD -> RoundedCornerShape(12.dp)
        AppThemeStyle.AXOLA_CUSTOM -> if (axolaCustomTheme.cornerRadiusDp <= 0) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape((axolaCustomTheme.cornerRadiusDp * 0.65f).roundToInt().coerceAtLeast(4).dp)
    }
    val canvasColor = when (style) {
        AppThemeStyle.WINDOWS_PHONE -> if (isDark) MetroBlack else Color(0xFFFFFFFF)
        AppThemeStyle.NOTHING_OS -> NothingBlack
        AppThemeStyle.IOS_LIQUID_GLASS -> if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7)
        AppThemeStyle.ONE_UI -> if (isDark) Color(0xFF0B0E14) else Color(0xFFF7F8FA)
        AppThemeStyle.STANDARD -> if (isDark) Color(0xFF111318) else Color(0xFFF4F6FB)
        AppThemeStyle.AXOLA_CUSTOM -> Color(axolaCustomTheme.backgroundStyle.canvasArgb)
    }
    val tileColor = when (style) {
        AppThemeStyle.WINDOWS_PHONE -> Color(currentMetroAccent.argb)
        AppThemeStyle.IOS_LIQUID_GLASS -> if (isDark) IosDarkCard.copy(alpha = 0.80f) else IosLightCard.copy(alpha = 0.85f)
        AppThemeStyle.NOTHING_OS -> Color(0xFF141414)
        AppThemeStyle.ONE_UI -> if (isDark) Color(0xFF191D26) else Color.White
        AppThemeStyle.STANDARD -> if (isDark) Color(0xFF1D222B) else Color.White
        AppThemeStyle.AXOLA_CUSTOM -> Color(axolaCustomTheme.backgroundStyle.cardArgb)
    }
    val accentColor = when (style) {
        AppThemeStyle.WINDOWS_PHONE -> Color(currentMetroAccent.argb)
        AppThemeStyle.IOS_LIQUID_GLASS -> IosBlue
        AppThemeStyle.NOTHING_OS -> NothingRed
        AppThemeStyle.ONE_UI -> if (isDark) OneUiBlueDark else OneUiBlueLight
        AppThemeStyle.STANDARD -> Color(0xFF3B6FD8)
        AppThemeStyle.AXOLA_CUSTOM -> Color(axolaCustomTheme.primaryColorArgb)
    }
    val titleColor = when (style) {
        AppThemeStyle.WINDOWS_PHONE -> Color.White
        AppThemeStyle.NOTHING_OS -> Color.White
        AppThemeStyle.IOS_LIQUID_GLASS -> if (isDark) Color.White else Color(0xFF111114)
        AppThemeStyle.AXOLA_CUSTOM -> if (axolaCustomTheme.backgroundStyle.isDark) Color.White else Color(0xFF101318)
        else -> if (isDark) Color(0xFFF1F3F6) else Color(0xFF141821)
    }
    val headerLabel = when (style) {
        AppThemeStyle.WINDOWS_PHONE -> "vandaag"
        AppThemeStyle.NOTHING_OS -> "VANDAAG"
        AppThemeStyle.AXOLA_CUSTOM -> when (axolaCustomTheme.typographyStyle) {
            AxolaTypographyStyle.WINDOWS_LIGHT_LOWERCASE -> "vandaag"
            AxolaTypographyStyle.NOTHING_DOT_MATRIX -> "VANDAAG"
            else -> "Vandaag"
        }
        else -> "Vandaag"
    }
    val isCardLight = when (style) {
        AppThemeStyle.WINDOWS_PHONE -> !isDark
        AppThemeStyle.IOS_LIQUID_GLASS -> !isDark
        AppThemeStyle.AXOLA_CUSTOM -> !axolaCustomTheme.backgroundStyle.isDark
        else -> false
    }

    val outerBorder = when {
        selected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        style == AppThemeStyle.IOS_LIQUID_GLASS -> BorderStroke(1.dp, Color.White.copy(alpha = if (isDark) 0.18f else 0.7f))
        style == AppThemeStyle.NOTHING_OS -> BorderStroke(1.dp, Color(0xFF2D2D2D))
        style == AppThemeStyle.WINDOWS_PHONE -> BorderStroke(1.dp, Color(0xFF333333))
        style == AppThemeStyle.AXOLA_CUSTOM && axolaCustomTheme.borderStyle == AxolaBorderStyle.NEON_GLOW -> BorderStroke(1.5.dp, accentColor)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        shape = cardShape,
        color = canvasColor,
        border = outerBorder,
        modifier = Modifier
            .width(156.dp)
            .clip(cardShape)
            .clickable(onClick = onClick)
            .testTag("settings_theme_${style.name}")
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerLabel,
                    fontSize = 15.sp,
                    fontWeight = if (style == AppThemeStyle.WINDOWS_PHONE) FontWeight.Light else FontWeight.Bold,
                    color = if (isCardLight) Color.Black else Color.White,
                    maxLines = 1
                )
                if (selected) {
                    Surface(
                        shape = if (style == AppThemeStyle.WINDOWS_PHONE) androidx.compose.ui.graphics.RectangleShape else CircleShape,
                        color = accentColor,
                        modifier = Modifier.size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Actief",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            // Mini live lesson preview card
            Surface(
                shape = innerTileShape,
                color = tileColor,
                border = when {
                    style == AppThemeStyle.IOS_LIQUID_GLASS -> BorderStroke(0.75.dp, Color.White.copy(alpha = if (isDark) 0.18f else 0.72f))
                    style == AppThemeStyle.AXOLA_CUSTOM && axolaCustomTheme.borderStyle == AxolaBorderStyle.NEON_GLOW -> BorderStroke(1.dp, accentColor)
                    else -> null
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(9.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (style == AppThemeStyle.NOTHING_OS) "WISKUNDE" else "Wiskunde",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (style != AppThemeStyle.WINDOWS_PHONE) {
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = accentColor.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "1e",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "08:30",
                            fontSize = 10.sp,
                            color = if (style == AppThemeStyle.WINDOWS_PHONE) Color.White.copy(alpha = 0.85f) else Color.Gray
                        )
                        Text(
                            text = "G0411",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (style == AppThemeStyle.WINDOWS_PHONE) Color.White else accentColor
                        )
                    }
                }
            }

            Column {
                Text(
                    text = style.labelDutch,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCardLight) Color.Black else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = style.subtitleDutch,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    color = Color(0xFF9CA3AF),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
